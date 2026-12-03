package com.health.lifeplus

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun Dashboard(
    day: LocalDate, today: LocalDate, counters: List<Counter>, entries: List<HealthEntry>, loading: Boolean,
    editable: Boolean, showSettings: () -> Unit, chooseDate: () -> Unit, stepDate: (Long) -> Unit,
    onCounter: (Counter) -> Unit, change: (Counter, Int) -> Unit, editLog: (HealthEntry) -> Unit, manage: () -> Unit,
) {
    ScreenHeader("My Health", "Track · Analyze · Feel Better", LpGlyph.Sprout, accentInk(Lime),
        actionIcon = LpGlyph.Settings, actionLabel = "Widgets and settings", onAction = showSettings)
    Spacer(Modifier.height(52.dp))
    DateNavigator(
        if (day == today) "Today, ${day.format(DateTimeFormatter.ofPattern("MMM d (EEE)"))}" else day.displayDate(),
        order = day.toEpochDay(), previous = { stepDate(-1L) }, next = { stepDate(1L) }, canNext = day < today, select = chooseDate,
    )

    GlassSurface(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)) {
        if (counters.isEmpty()) {
            Text("Choose habits to track in Manage items.", Modifier.padding(12.dp), color = scenicText())
            LpButton("Manage items", manage, variant = LpButtonVariant.Tonal)
        }
        counters.forEachIndexed { index, counter ->
            val known = entries.any { it.habit == counter.habit }
            val total = entries.total(counter.habit)
            val adjustable = counter.habit != Habit.Sleep || entries.any { it.habit == Habit.Sleep && it.start == null && it.amount > 0 }
            key(counter.habit) {
                CounterRow(
                    counter, total.takeIf { known }, loading && !known, editable && !loading,
                    adjustable, modifier = Modifier.riseIn(index), onOpen = { onCounter(counter) },
                    onSubtract = { change(counter, -1) }, onAdd = { change(counter, 1) },
                )
            }
            if (index < counters.lastIndex) {
                HorizontalDivider(Modifier.padding(start = 56.dp, end = 4.dp), color = LifePlus.colors.palette.outlineSoft)
            }
        }
    }
    var showLog by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        LpButton(if (showLog) "Hide daily log" else "Daily log", { showLog = !showLog }, variant = LpButtonVariant.Text,
            size = LpSize.Compact, icon = LpGlyph.Diary)
        Spacer(Modifier.weight(1f))
        LpButton("Manage items", manage, variant = LpButtonVariant.Text, size = LpSize.Compact)
    }
    val motion = LifePlus.motion
    AnimatedVisibility(showLog,
        enter = fadeIn(motion.transition(motion.expand)) + expandVertically(motion.transition(motion.expand)),
        exit = fadeOut(motion.transition(motion.expand)) + shrinkVertically(motion.transition(motion.expand)),
    ) {
        GlassSurface(Modifier.fillMaxWidth()) {
            if (entries.isEmpty()) Text("No entries for this date.", color = scenicMuted())
            entries.forEach { entry ->
                val counter = counters.firstOrNull { it.habit == entry.habit }
                Row(Modifier.fillMaxWidth().heightIn(min = 49.dp).tactileClick { editLog(entry) },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (counter != null) CounterBadge(counter, size = 29)
                    Column(Modifier.weight(1f)) {
                        Text("${counter?.title ?: entry.habit.title} · ${counter?.amount(entry.amount) ?: entry.habit.amount(entry.amount)}",
                            color = scenicText(), style = LifePlus.type.control)
                        if (entry.note.isNotBlank()) Text(entry.note, color = scenicMuted(), style = LifePlus.type.meta)
                    }
                    Text(entry.time.displayTime(), color = scenicMuted(), style = LifePlus.type.meta)
                    LpIcon(LpGlyph.ChevronEnd, Modifier.size(15.dp), tint = scenicMuted())
                }
            }
        }
    }
}

@Composable
internal fun DateNavigator(label: String, previous: () -> Unit, next: () -> Unit, canNext: Boolean, select: (() -> Unit)? = null, order: Long = 0) {
    GlassSurface(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassIcon(LpGlyph.ChevronStart, "Previous date", previous, plain = true)
            val shape = RoundedCornerShape(50)
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(shape)
                    .then(if (select == null) Modifier else Modifier.clickable(role = Role.Button, onClickLabel = "Choose date", onClick = select)),
                contentAlignment = Alignment.Center,
            ) {
                if (select != null) Box(Modifier.matchParentSize().padding(horizontal = 4.dp, vertical = 4.dp).lpGloss(shape))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (select != null) LpIcon(LpGlyph.Calendar, Modifier.size(18.dp), tint = scenicText())
                    MotionValue(label, order, scenicText(), LifePlus.type.control.copy(fontWeight = FontWeight.SemiBold))
                }
            }
            GlassIcon(LpGlyph.ChevronEnd, "Next date", next, plain = true, enabled = canNext)
        }
    }
}

@Composable
internal fun CounterRow(
    counter: Counter, total: Int?, pending: Boolean, editable: Boolean,
    adjustable: Boolean, onOpen: () -> Unit, onSubtract: () -> Unit, onAdd: () -> Unit,
    modifier: Modifier = Modifier, compact: Boolean = false,
) {
    val badgeSize = if (compact) 31 else 44
    val motion = LifePlus.motion
    val target = if (total != null && counter.goal > 0) (total.toFloat() / counter.goal).coerceIn(0f, 1f) else 0f
    val progress by animateFloatAsState(target, motion.transition(motion.arc), label = "Habit progress")
    val accent = if (LifePlus.colors.high) LifePlus.colors.palette.action else counterColors[counter.color]
    val text = when {
        pending -> "Loading"
        total == null -> "No entry · ${counter.amount(counter.goal)} ${if (counter.habit.upperLimit) "limit" else "goal"}"
        counter.habit == Habit.Steps && counter.unit == "steps" -> "${counter.format(total)} / ${counter.format(counter.goal)}"
        else -> "${counter.format(total)} / ${counter.amount(counter.goal)}"
    }
    Row(modifier.fillMaxWidth().heightIn(min = if (compact) 49.dp else 64.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                .tactileClick(if (counter.habit == Habit.Sleep) "View sleep" else "Edit counter", onOpen)
                .padding(horizontal = 3.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            CounterBadge(counter, size = badgeSize)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 3.dp)) {
                Text(counter.title, color = scenicText(), style = LifePlus.type.control, fontWeight = FontWeight.SemiBold)
                MotionValue(text, total?.toLong() ?: -1L, scenicMuted(), LifePlus.type.meta)
                if (!compact) {
                    val track = if (LifePlus.colors.dark) androidx.compose.ui.graphics.Color(0xFF786768) else LifePlus.colors.palette.outlineSoft
                    Box(Modifier.fillMaxWidth().padding(end = 5.dp).height(5.dp).clip(RoundedCornerShape(50)).background(track)) {
                        if (progress > 0) Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(accent))
                    }
                }
            }
        }
        Spacer(Modifier.width(5.dp))
        GlassIcon(LpGlyph.Remove, "Subtract ${counter.title}", onSubtract, enabled = editable && adjustable && (total ?: 0) > 0,
            size = if (compact) 28 else 33)
        Spacer(Modifier.width(4.dp))
        GlassIcon(LpGlyph.Add, "Add ${counter.title}", onAdd, enabled = editable, hot = true, size = if (compact) 28 else 33)
    }
}
