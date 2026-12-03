package com.health.lifeplus

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

private const val REMIND = "com.health.lifeplus.DAILY_REMINDER"
private const val CHANNEL = "daily_check_in"

internal fun Context.openHealth() = PendingIntent.getActivity(
    this, 0, Intent(this, HealthActivity::class.java),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

internal fun HealthStore.reminderTime(): LocalTime =
    LocalTime.ofSecondOfDay(preferences.getLong("reminder_seconds", 19 * 3600L))

internal fun Context.canNotify(): Boolean =
    (Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        (Build.VERSION.SDK_INT < 24 || getSystemService(NotificationManager::class.java).areNotificationsEnabled())

internal fun scheduleReminder(context: Context, store: HealthStore) {
    val manager = context.getSystemService(AlarmManager::class.java)
    val intent = PendingIntent.getBroadcast(
        context, 1, Intent(context, ReminderReceiver::class.java).setAction(REMIND),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    manager.cancel(intent)
    if (!store.preferences.getBoolean("reminder_enabled", false)) return

    val now = ZonedDateTime.now()
    val time = store.reminderTime()
    val today = now.toLocalDate().atTime(time).atZone(now.zone)
    val next = if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
    manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), intent)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        HealthStore(context).use { store ->
            scheduleReminder(context, store)
            if (intent.action != REMIND || !store.preferences.getBoolean("reminder_enabled", false) || !context.canNotify()) return
            val manager = context.getSystemService(NotificationManager::class.java)
            val builder = if (Build.VERSION.SDK_INT >= 26) {
                manager.createNotificationChannel(NotificationChannel(CHANNEL, "Daily check-in", NotificationManager.IMPORTANCE_DEFAULT))
                Notification.Builder(context, CHANNEL)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(context)
            }
            manager.notify(1, builder
                .setSmallIcon(R.drawable.ic_lifeplus)
                .setContentTitle("Time for your daily check-in")
                .setContentText("Open My Health to log your day.")
                .setContentIntent(context.openHealth())
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .build())
        }
    }
}

class HealthWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        refresh(context, manager, ids)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: android.os.Bundle) {
        refresh(context, manager, intArrayOf(id))
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_COUNTER) {
            super.onReceive(context, intent)
            return
        }
        val habit = Habit.entries.firstOrNull { it.name == intent.getStringExtra("habit") } ?: return
        val direction = intent.getIntExtra("direction", 0)
        if (direction !in listOf(-1, 1) || habit == Habit.Sleep) return
        HealthStore(context).use { store ->
            val settings = store.widgetConfig()
            if (settings.private || !settings.showActions || !store.tracked(habit) || !store.counter(habit).inWidget) return
            store.changeCounter(habit, LocalDate.now(), direction * habit.quick)
        }
        refresh(context)
    }

    companion object {
        private const val ACTION_COUNTER = "com.health.lifeplus.WIDGET_COUNTER"

        internal fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            refresh(context, manager, manager.getAppWidgetIds(ComponentName(context, HealthWidget::class.java)))
        }

        private fun refresh(context: Context, manager: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            val date = LocalDate.now()
            HealthStore(context).use { store ->
                val config = store.widgetConfig()
                val eligible = if (config.private) emptyList() else dashboardOrder
                    .filter(store::tracked).map(store::counter).filter(Counter::inWidget)
                val entries = if (eligible.isEmpty()) emptyList() else store.entries(date)
                ids.forEach { id ->
                    val options = manager.getAppWidgetOptions(id)
                    val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
                    val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
                    val header = config.showDate && height >= 102
                    val capacity = ((height - if (header) 46 else 10) / 48).coerceIn(1, 3)
                    val widget = RemoteViews(context.packageName, R.layout.health_widget).apply {
                        setInt(R.id.widgetRoot, "setBackgroundResource", config.style.drawable)
                        setOnClickPendingIntent(R.id.widgetRoot, context.openHealth())
                        setTextViewText(R.id.widgetDate, date.displayDate())
                        setViewVisibility(R.id.widgetHeader, if (header || eligible.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE)
                        setViewVisibility(R.id.widgetDate, if (header) android.view.View.VISIBLE else android.view.View.GONE)
                        setViewVisibility(R.id.widgetClock, if (header && width >= 200) android.view.View.VISIBLE else android.view.View.GONE)
                        setViewVisibility(R.id.widgetSummary, if (eligible.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE)
                        setTextViewText(R.id.widgetSummary, if (config.private) "Open your daily dashboard" else "Choose counters in My Health")
                        removeAllViews(R.id.widgetRows)
                        for (counter in eligible.take(capacity)) {
                            val hasValue = entries.any { it.habit == counter.habit }
                            val total = entries.total(counter.habit)
                            val row = RemoteViews(context.packageName, R.layout.health_widget_row).apply {
                                setTextViewText(R.id.widgetCounterName, counter.title)
                                setTextViewText(R.id.widgetCounterValue, if (hasValue) "${counter.format(total)} / ${counter.amount(counter.goal)}" else "No entry")
                                setOnClickPendingIntent(R.id.widgetCounterDetails, context.openHealth())
                                val allow = config.showActions && counter.habit != Habit.Sleep
                                val plus = allow && width >= 156
                                val minus = allow && width >= 225 && total > 0
                                setViewVisibility(R.id.widgetCounterPlus, if (plus) android.view.View.VISIBLE else android.view.View.GONE)
                                setViewVisibility(R.id.widgetCounterMinus, if (minus) android.view.View.VISIBLE else android.view.View.GONE)
                                if (plus) {
                                    setContentDescription(R.id.widgetCounterPlus, "Add ${counter.title}")
                                    setOnClickPendingIntent(R.id.widgetCounterPlus, context.counterAction(counter.habit, 1))
                                }
                                if (minus) {
                                    setContentDescription(R.id.widgetCounterMinus, "Subtract ${counter.title}")
                                    setOnClickPendingIntent(R.id.widgetCounterMinus, context.counterAction(counter.habit, -1))
                                }
                            }
                            addView(R.id.widgetRows, row)
                        }
                    }
                    manager.updateAppWidget(id, widget)
                }
            }
        }

        private fun Context.counterAction(habit: Habit, direction: Int) = PendingIntent.getBroadcast(
            this, 100 + habit.ordinal * 2 + if (direction > 0) 1 else 0,
            Intent(this, HealthWidget::class.java).setAction(ACTION_COUNTER)
                .putExtra("habit", habit.name).putExtra("direction", direction),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
