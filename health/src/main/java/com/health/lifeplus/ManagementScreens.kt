@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.health.lifeplus

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*
import java.time.LocalDate
import java.time.LocalTime

@Composable
internal fun ItemsScreen(store: HealthStore, revision: Int, refresh: () -> Unit, editCounter: (Counter) -> Unit) {
    val tracked = remember(revision) { Habit.entries.associateWith(store::tracked) }
    SectionLabel("Daily habits", LpGlyph.Items)
    for (habit in dashboardOrder) {
        val counter = store.counter(habit)
        GlassSurface(Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                CounterBadge(counter, size = 36)
                Box(Modifier.weight(1f)) {
                    LpSwitchRow(counter.title, tracked.getValue(habit), { store.track(habit, it); refresh() })
                }
            }
            if (tracked.getValue(habit)) Row(verticalAlignment = Alignment.CenterVertically) {
                Text(counter.amount(counter.goal), Modifier.weight(1f), style = LifePlus.type.control, color = LifePlus.colors.muted)
                LpButton("Edit counter", { editCounter(counter) }, variant = LpButtonVariant.Text)
            }
        }
    }
}

@Composable
internal fun EntryEditor(
    habit: Habit, day: LocalDate, today: LocalDate, entry: HealthEntry?, busy: Boolean,
    dismiss: () -> Unit, save: (HealthEntry) -> Unit, delete: (Long) -> Unit,
) {
    val context = LocalContext.current
    val editorKey = entry?.id ?: 0L
    var amountText by rememberSaveable(habit, editorKey) { mutableStateOf((entry?.amount ?: habit.quick).toString()) }
    var note by rememberSaveable(habit, editorKey) { mutableStateOf(entry?.note.orEmpty()) }
    var dateText by rememberSaveable(habit, editorKey) { mutableStateOf((entry?.date ?: day).toString()) }
    var timeText by rememberSaveable(habit, editorKey) { mutableStateOf((entry?.time ?: LocalTime.now().withSecond(0).withNano(0)).toString()) }
    var picker by rememberSaveable { mutableStateOf("") }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val amount = amountText.toIntOrNull()?.takeIf { it in (if (habit.upperLimit) 0 else 1)..100_000 }
    val date = LocalDate.parse(dateText)
    val time = LocalTime.parse(timeText)
    AlertDialog(
        onDismissRequest = { if (!busy) dismiss() },
        title = { Text(if (entry == null) "Log ${habit.title.lowercase()}" else "Edit ${habit.title.lowercase()} entry") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AmountField(amountText, { amountText = it }, habit.unit, amountText.isNotEmpty() && amount == null)
                OutlinedTextField(
                    note, { note = it.take(500) }, label = { Text("Note (optional)") },
                    modifier = Modifier.fillMaxWidth(), maxLines = 3,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LpButton(date.displayDate(), { picker = "date" }, icon = LpGlyph.Calendar,
                        variant = LpButtonVariant.Tonal, actionLabel = "Change entry date")
                    LpButton(time.displayTime(), { picker = "time" }, icon = LpGlyph.Time,
                        variant = LpButtonVariant.Tonal, actionLabel = "Change entry time")
                }
                if (entry != null) LpButton("Delete entry", { confirmDelete = true }, variant = LpButtonVariant.Text, enabled = !busy)
            }
        },
        confirmButton = {
            GlassTextButton(enabled = !busy && amount != null && date <= today, onClick = {
                save(HealthEntry(editorKey, habit, date, time, requireNotNull(amount), note.trim()))
            }) { Text("Save") }
        },
        dismissButton = { GlassTextButton(enabled = !busy, onClick = dismiss) { Text("Cancel") } },
    )
    when (picker) {
        "date" -> LpDatePicker(date, { dateText = it.toString(); picker = "" }, { picker = "" },
            bounds = LocalDate.of(1900, 1, 1)..today)
        "time" -> LpTimePicker(time, DateFormat.is24HourFormat(context), { timeText = it.toString(); picker = "" }, { picker = "" })
    }
    if (confirmDelete && entry != null) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this entry?") },
        text = { Text("This entry will be removed from your daily log and analytics.") },
        confirmButton = {
            GlassTextButton(enabled = !busy, onClick = { confirmDelete = false; delete(entry.id) }) { Text("Delete") }
        },
        dismissButton = { GlassTextButton(onClick = { confirmDelete = false }) { Text("Keep entry") } },
    )
}

@Composable
private fun AmountField(input: String, onChange: (String) -> Unit, unit: String, invalid: Boolean) {
    OutlinedTextField(
        input, { value -> if (value.length <= 6 && value.all(Char::isDigit)) onChange(value) },
        modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Amount ($unit)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = invalid,
        supportingText = if (invalid) ({ Text("Enter a valid amount up to 100,000.") }) else null,
    )
}

@Composable
internal fun RemindersScreen(store: HealthStore, revision: Int, refresh: () -> Unit) {
    val context = LocalContext.current
    val prefs = store.preferences
    val enabled = remember(revision) { prefs.getBoolean("reminder_enabled", false) }
    val time = remember(revision) { store.reminderTime() }
    var picker by rememberSaveable { mutableStateOf(false) }
    var notificationsAllowed by remember { mutableStateOf(context.canNotify()) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) notificationsAllowed = context.canNotify()
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAllowed = context.canNotify()
    }
    fun update(enabled: Boolean, time: LocalTime) {
        prefs.edit().putBoolean("reminder_enabled", enabled).putLong("reminder_seconds", time.toSecondOfDay().toLong()).apply()
        scheduleReminder(context, store)
        refresh()
    }
    fun enableNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.fromParts("package", context.packageName, null)))
        }
    }

    GlassSurface(Modifier.fillMaxWidth(), bright = true) {
        val ink = scenicText()
        LpIcon(LpGlyph.Sleep, Modifier.size(28.dp), tint = ink)
        Text("Daily check-in", style = LifePlus.type.screenTitle, color = ink)
        Text(if (enabled && notificationsAllowed) "Around ${time.displayTime()} each day" else "Make time to reflect on your day.",
            style = LifePlus.type.control, color = ink)
    }
    GlassSurface(Modifier.fillMaxWidth()) {
        LpSwitchRow("Daily reminder", enabled, { checked ->
            update(checked, time)
            if (checked && !notificationsAllowed) enableNotifications()
        })
        if (enabled) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Reminder time", Modifier.weight(1f), style = LifePlus.type.control)
                LpButton(time.displayTime(), { picker = true }, icon = LpGlyph.Time, variant = LpButtonVariant.Tonal)
            }
            if (!notificationsAllowed) {
                Text("Allow notifications to receive your check-in.", style = LifePlus.type.control)
                LpButton("Notification settings", {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", context.packageName, null)))
                }, variant = LpButtonVariant.Text)
            }
        }
    }
    if (picker) LpTimePicker(time, DateFormat.is24HourFormat(context), { update(enabled, it); picker = false }, { picker = false })
}

@Composable
internal fun SettingsScreen(store: HealthStore, appearance: AppearancePreferences, refresh: () -> Unit) {
    val prefs = store.preferences
    fun select(key: String, value: String) { prefs.edit().putString(key, value).apply(); refresh() }
    fun toggle(key: String, value: Boolean) { prefs.edit().putBoolean(key, value).apply(); refresh() }
    SectionLabel("Appearance", LpGlyph.Sparkle)
    GlassSurface(Modifier.fillMaxWidth()) {
        ChoiceRow("Theme", LpPreset.entries, appearance.presetId, { it.name }, { select("preset", it.name) })
        ChoiceRow("Display mode", LpMode.entries, appearance.mode, { it.name }, { select("mode", it.name) })
    }
    SectionLabel("Accessibility", LpGlyph.Settings)
    GlassSurface(Modifier.fillMaxWidth()) {
        ChoiceRow("Text size", LpTextSize.entries, appearance.textSize,
            { if (it == LpTextSize.ExtraLarge) "Extra large" else it.name }, { select("text_size", it.name) })
        LpSwitchRow("High contrast", appearance.contrast == LpContrast.High, { toggle("high_contrast", it) })
        LpSwitchRow("Reduce motion", appearance.reduceMotion, { toggle("reduce_motion", it) })
    }
    SectionLabel("Privacy", LpGlyph.Lock)
    GlassSurface(Modifier.fillMaxWidth()) {
        LpIcon(LpGlyph.Lock, Modifier.size(22.dp), tint = LifePlus.colors.palette.action)
        Text("Your logs stay on this device.", style = LifePlus.type.control)
    }
}

@Composable
internal fun <T> ChoiceRow(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Text(title, style = LifePlus.type.control)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            LpChoiceChip(label(option), selected == option, { onSelect(option) })
        }
    }
}
