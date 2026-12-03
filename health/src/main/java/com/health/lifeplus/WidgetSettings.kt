package com.health.lifeplus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.delay

internal enum class WidgetStyle(val label: String, val drawable: Int) {
    Glass("Glass", R.drawable.widget_background), Soft("Soft", R.drawable.widget_soft), Solid("Solid", R.drawable.widget_solid)
}

internal data class WidgetConfig(
    val style: WidgetStyle, val private: Boolean, val showDate: Boolean, val showActions: Boolean,
)

internal fun HealthStore.widgetConfig(): WidgetConfig = WidgetConfig(
    WidgetStyle.entries.firstOrNull { it.name == preferences.getString("widget_style", null) } ?: WidgetStyle.Glass,
    preferences.getBoolean("widget_private", true),
    preferences.getBoolean("widget_date", true),
    preferences.getBoolean("widget_actions", true),
)

@Composable
internal fun WidgetSettings(
    store: HealthStore, revision: Int, counters: List<Counter>, entries: List<HealthEntry>, day: LocalDate,
    previewTime: LocalTime?, appearance: AppearancePreferences, back: () -> Unit, refresh: () -> Unit, openItems: () -> Unit, openReminders: () -> Unit,
) {
    val prefs = store.preferences
    val context = LocalContext.current
    val manager = remember(context) { AppWidgetManager.getInstance(context) }
    val canPin = Build.VERSION.SDK_INT >= 26 && manager.isRequestPinAppWidgetSupported
    val config = remember(revision) { store.widgetConfig() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var moreInfo by rememberSaveable { mutableStateOf(false) }
    var pinState by rememberSaveable { mutableStateOf("") }
    val eligible = counters.filter { store.tracked(it.habit) && it.inWidget }
    val shown = eligible.take(3)
    fun currentClock() = android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date())
    var liveClock by remember { mutableStateOf(currentClock()) }
    LaunchedEffect(context, previewTime) {
        if (previewTime == null) {
            while (true) {
                liveClock = currentClock()
                delay(60_000 - System.currentTimeMillis() % 60_000)
            }
        }
    }
    val clockLabel = previewTime?.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) ?: liveClock

    fun set(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
        refresh()
    }

    ScreenHeader("Widgets & Settings", back = back)
    SunsetTabs(listOf("Widgets", "App Settings"), tab) { tab = it }
    val motion = LifePlus.motion
    val layoutSign = layoutMotionSign()
    AnimatedContent(tab, transitionSpec = { slideFade(motion, if (targetState > initialState) layoutSign else -layoutSign) },
        label = "Settings section") { shownTab ->
        Column(Modifier.fillMaxWidth().outgoingLayer(shownTab != tab), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (shownTab == 1) {
                SettingsScreen(store, appearance, refresh)
                GlassSurface(Modifier.fillMaxWidth()) {
                    LpButton("Manage items", openItems, icon = LpGlyph.Items, variant = LpButtonVariant.Text)
                    LpButton("Smart reminders", openReminders, icon = LpGlyph.Reminders, variant = LpButtonVariant.Text)
                }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Widget Preview", LpGlyph.Widgets, Modifier.weight(1f))
                    GlassIcon(LpGlyph.Info, "About widget preview", { moreInfo = true }, plain = true, size = 24)
                }
                WidgetPreview(config, shown, entries, day, clockLabel, Modifier.fillMaxWidth().padding(horizontal = 11.dp))
                Text("Large widget", Modifier.alignInPage(), color = scenicMuted(), style = LifePlus.type.meta)

                if (shown.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1.8f), horizontalAlignment = Alignment.CenterHorizontally) {
                            WidgetPreview(config.copy(showDate = false), shown.take(1), entries, day, clockLabel, Modifier.fillMaxWidth().heightIn(min = 64.dp))
                            Text("Medium widget", Modifier.padding(top = 4.dp), color = scenicMuted(), style = LifePlus.type.meta)
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            val counter = shown.first()
                            WidgetMaterial(config.style, Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                                Column(Modifier.fillMaxWidth().padding(5.dp).heightIn(min = 54.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
                                    CounterBadge(counter, size = 34)
                                    Text(if (config.private) "Open app" else entries.valueFor(counter),
                                        color = scenicText(), style = LifePlus.type.meta)
                                }
                            }
                            Text("Small widget", Modifier.padding(top = 4.dp), color = scenicMuted(), style = LifePlus.type.meta)
                        }
                    }
                }

                SectionLabel("Widget Style", LpGlyph.Star)
                Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    WidgetStyle.entries.forEach { style ->
                        val selected = config.style == style
                        val shape = RoundedCornerShape(14.dp)
                        val source = remember { MutableInteractionSource() }
                        val pressed by source.collectIsPressedAsState()
                        Column(
                            Modifier.weight(1f).heightIn(min = 60.dp).selectable(selected, source, ripple(), role = Role.RadioButton) {
                                prefs.edit().putString("widget_style", style.name).apply()
                                refresh()
                            }.padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val tint = when (style) {
                                WidgetStyle.Glass -> if (selected) Orange else Color(0xFFC1765F)
                                WidgetStyle.Soft -> Color(0xFFAD8279)
                                WidgetStyle.Solid -> Color(0xFF81788D)
                            }
                            val accent by animateColorAsState(tint, motion.transition(motion.highlight), label = "Widget swatch color")
                            val glow by animateFloatAsState(if (selected) .82f else .08f, motion.transition(motion.highlight),
                                label = "Widget style glow")
                            Box(Modifier.fillMaxWidth().height(36.dp).pressScale(pressed)
                                .lpGloss(shape, LpGlassFinish.Color, accent = accent, glow = glow, pressed = pressed))
                            Text(style.label, style = LifePlus.type.meta, color = scenicText())
                        }
                    }
                }

                SectionLabel("Widget Options", LpGlyph.Settings)
                GlassSurface(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 10.dp, vertical = 1.dp)) {
                    WidgetToggle("Show today’s date", config.showDate) { set("widget_date", it) }
                    HorizontalDivider(color = LifePlus.colors.palette.outlineSoft)
                    WidgetToggle("Show quick-add buttons", config.showActions) { set("widget_actions", it) }
                    HorizontalDivider(color = LifePlus.colors.palette.outlineSoft)
                    WidgetToggle("Hide counters on home screen", config.private) { set("widget_private", it) }
                }
                if (canPin && Build.VERSION.SDK_INT >= 26) {
                    LpButton("Add to home screen", {
                        pinState = if (manager.requestPinAppWidget(ComponentName(context, HealthWidget::class.java), null, null))
                            "Pin requested. Confirm it in your launcher." else "Add My Health from your launcher's widget picker."
                    }, icon = LpGlyph.Add)
                    if (pinState.isNotEmpty()) Text(pinState, color = scenicMuted(), style = LifePlus.type.meta)
                } else Text("Add My Health from your launcher’s widget picker.", color = scenicMuted(), style = LifePlus.type.meta)
            }
        }
    }
    if (moreInfo) AlertDialog(
        onDismissRequest = { moreInfo = false }, title = { Text("About widget preview") },
        text = { Text("Widget content depends on available launcher space. Hide counters to show only safe information. Change which counters appear from Edit Counter.") },
        confirmButton = { GlassTextButton(onClick = { moreInfo = false }) { Text("Done") } },
    )
}

private fun Modifier.alignInPage() = fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally)

@Composable
private fun WidgetToggle(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = scenicText(), style = LifePlus.type.control)
        LpGlassSwitch(checked, onChecked, Modifier.semantics { contentDescription = label })
    }
}

@Composable
private fun widgetBrush(style: WidgetStyle): Brush {
    val c = LifePlus.colors
    return if (!c.dark || c.high) Brush.verticalGradient(listOf(c.palette.raised, c.palette.raised))
    else Brush.verticalGradient(when (style) {
        WidgetStyle.Glass -> listOf(Color(0x7DB47761), Color(0x4E74494E), Color(0x66463646))
        WidgetStyle.Soft -> listOf(Color(0xFF7B615C), Color(0xFF5C4444))
        WidgetStyle.Solid -> listOf(Color(0xFF4C444C), Color(0xFF4C444C))
    })
}

@Composable
private fun WidgetMaterial(style: WidgetStyle, modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(17.dp)
    val c = LifePlus.colors
    val motion = LifePlus.motion
    Box(modifier.clip(shape), contentAlignment = Alignment.Center) {
        Crossfade(style, Modifier.matchParentSize(), animationSpec = motion.transition(motion.preview),
            label = "Widget material") { shownStyle ->
            val background = if (shownStyle == WidgetStyle.Glass) Modifier.frostedGlass(shape, bright = true)
                else Modifier.background(widgetBrush(shownStyle)).border(1.dp, c.outline, shape)
            Box(Modifier.fillMaxSize().then(background))
        }
        content()
    }
}

@Composable
private fun WidgetPreview(
    config: WidgetConfig, counters: List<Counter>, entries: List<HealthEntry>, day: LocalDate,
    clockLabel: String, modifier: Modifier = Modifier,
) {
    val c = LifePlus.colors
    val motion = LifePlus.motion
    WidgetMaterial(config.style, modifier) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.Center) {
            if (config.showDate) {
                Box(Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Crossfade(!c.high && c.dark && config.style == WidgetStyle.Glass, Modifier.matchParentSize(),
                        animationSpec = motion.transition(motion.preview), label = "Widget header artwork") { show ->
                        if (show) Box(Modifier.fillMaxSize()) {
                            androidx.compose.foundation.Image(
                                androidx.compose.ui.res.painterResource(Scenic.Sunset.drawable), null, Modifier.matchParentSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            )
                            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color(0xC04C3025), Color(0x6C422920)))))
                        }
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        ArtworkIcon(LpGlyph.Sprout, Modifier.size(30.dp), accentInk(Gold))
                        Column(Modifier.weight(1f)) {
                            Text("Today", color = scenicText(), style = LifePlus.type.control, fontWeight = FontWeight.SemiBold)
                            Text(day.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, EEE")), color = scenicText(), style = LifePlus.type.meta)
                        }
                        Text(clockLabel, color = scenicText(), style = LifePlus.type.control)
                    }
                }
            }
            if (config.private || counters.isEmpty()) {
                Text(if (config.private) "Open My Health to see your counters" else "Choose counters in Manage items",
                    Modifier.padding(12.dp), color = scenicText(), style = LifePlus.type.meta)
            } else counters.forEach { counter ->
                Row(Modifier.fillMaxWidth().heightIn(min = if (config.showActions) 40.dp else 37.dp).padding(horizontal = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                    CounterBadge(counter, size = 29)
                    Column(Modifier.weight(1f)) {
                        Text(counter.title, color = scenicText(), style = LifePlus.type.meta, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(entries.valueFor(counter), color = scenicMuted(), style = LifePlus.type.meta, maxLines = 1)
                    }
                    if (config.showActions && counter.habit != Habit.Sleep) {
                        PreviewAction(LpGlyph.Remove)
                        PreviewAction(LpGlyph.Add)
                    }
                }
            }
        }
    }
}

private fun List<HealthEntry>.valueFor(counter: Counter): String =
    if (any { it.habit == counter.habit }) "${counter.format(total(counter.habit))} / ${counter.amount(counter.goal)}" else "No entry"

@Composable
private fun PreviewAction(icon: LpGlyph) {
    val add = icon == LpGlyph.Add
    Box(
        Modifier.size(27.dp).lpGloss(RoundedCornerShape(50),
            if (add) LpGlassFinish.Amber else LpGlassFinish.Smoke, accent = Orange, glow = if (add) .65f else .10f),
        contentAlignment = Alignment.Center,
    ) {
        LpIcon(icon, Modifier.size(15.dp), tint = scenicText())
    }
}
