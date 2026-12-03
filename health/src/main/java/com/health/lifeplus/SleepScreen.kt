package com.health.lifeplus

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Composable
internal fun SleepScreen(
    entries: List<HealthEntry>, day: LocalDate, today: LocalDate, counter: Counter,
    loading: Boolean, busy: Boolean, focusedId: Long, onBack: () -> Unit, onSave: (HealthEntry, () -> Unit) -> Unit,
) {
    var period by rememberSaveable { mutableIntStateOf(1) }
    var showingEditor by rememberSaveable { mutableStateOf(false) }
    val intervals = entries.filter { it.habit == Habit.Sleep && it.date == day }
    val latest = intervals.firstOrNull { it.id == focusedId } ?: intervals.firstOrNull()
    val duration = latest?.amount
    val end = latest?.let { it.date.atTime(it.time) }
    val start = latest?.start
    val chartStart = day.minusDays(periodDays[period] - 1)

    ScreenHeader("Sleep", back = onBack)
    Spacer(Modifier.height(58.dp))
    GlassSurface(Modifier.fillMaxWidth(), bright = true) {
        Column(Modifier.fillMaxWidth().heightIn(min = 96.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
            Text(duration?.let(::durationLabel) ?: "—", color = scenicText(), style = LifePlus.type.heroValue)
            Text(if (loading && latest == null) "Loading sleep…" else if (duration == null) "No sleep logged"
                else if (day == today) "Last night" else day.displayDate(), color = scenicMuted(), style = LifePlus.type.meta)
            if (duration != null) {
                val enoughSleep = duration >= 7 * 60
                val status = LifePlus.colors.status(if (enoughSleep) LpTone.Success else LpTone.Neutral)
                Row(Modifier.clip(RoundedCornerShape(50)).background(status.container)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (enoughSleep) LpIcon(LpGlyph.Check, Modifier.size(15.dp), tint = status.ink)
                    Text(if (enoughSleep) "Good Sleep" else "Below 7 hours",
                        color = status.ink, style = LifePlus.type.meta, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SectionLabel("Sleep Period", LpGlyph.Bed, Modifier.weight(1f))
        GlassIcon(if (latest == null) LpGlyph.Add else LpGlyph.Pencil, if (latest == null) "Log sleep period" else "Edit sleep period",
            { showingEditor = true }, plain = true, enabled = !loading && !busy)
    }
    GlassSurface(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 10.dp, vertical = 3.dp)) {
        SleepRow(LpGlyph.Bed, "Bedtime", start?.toLocalTime()?.displayTime() ?: "—")
        HorizontalDivider(color = LifePlus.colors.palette.outlineSoft)
        SleepRow(LpGlyph.Time, "Wake time", end?.takeIf { start != null }?.toLocalTime()?.displayTime() ?: "—")
        HorizontalDivider(color = LifePlus.colors.palette.outlineSoft)
        SleepRow(LpGlyph.Calendar, "Duration", duration?.let(::durationLabel) ?: "—")
    }
    SectionLabel("Sleep Trend", LpGlyph.Analytics)
    ChartPeriodTabs(period) { period = it }
    ChartCard("Sleep duration", counter, entries.dailyTotals(Habit.Sleep, chartStart, day), chartStart, day,
        loading = loading, height = 102)

    if (showingEditor) SleepEditor(latest, day, today, entries, busy, { showingEditor = false }) {
        onSave(it) { showingEditor = false }
    }
}

@Composable
private fun SleepRow(icon: LpGlyph, label: String, value: String) {
    Row(Modifier.fillMaxWidth().heightIn(min = 35.dp), horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically) {
        LpIcon(icon, Modifier.size(17.dp), tint = scenicText())
        Text(label, Modifier.weight(1f), color = scenicText(), style = LifePlus.type.meta)
        Text(value, color = scenicText(), style = LifePlus.type.control)
    }
}

@Composable
private fun SleepEditor(
    existing: HealthEntry?, day: LocalDate, today: LocalDate, entries: List<HealthEntry>,
    busy: Boolean, dismiss: () -> Unit, save: (HealthEntry) -> Unit,
) {
    val context = LocalContext.current
    val defaultEnd = day.atTime(6, 0)
    var startText by rememberSaveable { mutableStateOf((existing?.start ?: defaultEnd.minusHours(8)).toString()) }
    var endText by rememberSaveable { mutableStateOf((existing?.date?.atTime(existing.time) ?: defaultEnd).toString()) }
    var picker by rememberSaveable { mutableStateOf("") }
    val start = LocalDateTime.parse(startText)
    val end = LocalDateTime.parse(endText)
    val minutes = sleepMinutes(start, end)
    val overlap = entries.any {
        val begin = it.start
        it.habit == Habit.Sleep && it.id != existing?.id && begin != null && begin < end && it.date.atTime(it.time) > start
    }
    val future = end > LocalDateTime.now()
    val valid = minutes != null && !future && !overlap
    LpSheet(
        if (existing == null) "Log sleep period" else "Edit sleep period", dismiss,
        actions = listOf(LpAction("Save", {
            save(HealthEntry(existing?.id ?: 0, Habit.Sleep, end.toLocalDate(), end.toLocalTime(), requireNotNull(minutes), existing?.note.orEmpty(), start))
        }, valid && !busy)), blockDismiss = busy,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Bedtime" to start, "Wake time" to end).forEachIndexed { index, (title, value) ->
                Text(title, style = LifePlus.type.control)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LpButton(value.toLocalDate().displayDate(), { picker = "$index-date" }, variant = LpButtonVariant.Tonal, icon = LpGlyph.Calendar)
                    LpButton(value.toLocalTime().displayTime(), { picker = "$index-time" }, variant = LpButtonVariant.Tonal, icon = LpGlyph.Time)
                }
            }
            Text(when {
                overlap -> "This period overlaps another recorded sleep session."
                future -> "Wake time must be in the past."
                !valid -> "Choose an interval of up to 24 hours that ends after bedtime."
                else -> "Duration · ${durationLabel(requireNotNull(minutes))}. Recorded on the wake date."
            })
        }
    }
    if (picker.isNotEmpty()) {
        val isStart = picker.startsWith("0")
        val current = if (isStart) start else end
        fun update(value: LocalDateTime) {
            if (isStart) startText = value.toString() else endText = value.toString()
            picker = ""
        }
        if (picker.endsWith("date")) {
            LpDatePicker(current.toLocalDate(), { update(it.atTime(current.toLocalTime())) }, { picker = "" },
                bounds = LocalDate.of(1900, 1, 1)..today)
        } else {
            LpTimePicker(current.toLocalTime(), DateFormat.is24HourFormat(context), {
                update(current.toLocalDate().atTime(it))
            }, { picker = "" })
        }
    }
}
