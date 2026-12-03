package com.health.lifeplus

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.ceil

private val periods = listOf("Daily", "Weekly", "Monthly")
internal val periodDays = listOf(1L, 7L, 30L)
private val shortDate = DateTimeFormatter.ofPattern("MMM d")
private val weekday = DateTimeFormatter.ofPattern("EEE")

@Composable
internal fun Statistics(entries: List<HealthEntry>, today: LocalDate, counters: List<Counter>, loading: Boolean) {
    var period by rememberSaveable { mutableIntStateOf(1) }
    var offset by rememberSaveable { mutableLongStateOf(0L) }
    val days = periodDays[period]
    val end = today.minusDays(offset * days)
    val start = end.minusDays(days - 1)
    val chartHabits = listOf(Habit.Water, Habit.Steps)
    ScreenHeader("Statistics", "Track your progress over time", LpGlyph.Analytics)
    SunsetTabs(periods, period) { period = it; offset = 0L }
    DateNavigator(periodLabel(start, end), { if (offset < 365 / days) offset++ }, { offset-- }, offset > 0, order = end.toEpochDay())

    chartHabits.forEachIndexed { index, habit ->
        val counter = counters.first { it.habit == habit }
        val totals = remember(entries, start, end, habit) { entries.dailyTotals(habit, start, end) }
        ChartCard(
            if (habit == Habit.Water) "Water Intake" else counter.title, counter, totals, start, end,
            trendLine = index == 1, loading = loading,
        )
    }

    SectionLabel("Habit Summary (${listOf("Daily", "This Week", "30 Days")[period]})", LpGlyph.HeartPulse)
    val summary = counters.filter { it.habit in listOf(Habit.Water, Habit.Coffee, Habit.Steps, Habit.Sleep, Habit.Reading, Habit.Smoking) }
    GlassSurface(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 11.dp, vertical = 3.dp)) {
        summary.forEach { counter ->
            val totals = entries.dailyTotals(counter.habit, start, end)
            val average = totals.values.takeIf { it.isNotEmpty() }?.average()
            val ratio = if (average == null || counter.goal == 0) null else (average * 100 / counter.goal).toInt()
            Row(Modifier.fillMaxWidth().heightIn(min = 37.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                CounterBadge(counter, size = 25)
                Text(counter.title, Modifier.weight(1f), color = scenicText(), style = LifePlus.type.meta)
                Text(average?.let { "${averageLabel(counter, it)} / ${counter.amount(counter.goal)}" } ?: "No entry",
                    color = scenicMuted(), style = LifePlus.type.meta)
                Text(ratio?.let { "$it%" } ?: "—", Modifier.widthIn(min = 37.dp),
                    color = accentInk(if (counter.habit.upperLimit) Gold else Lime), textAlign = TextAlign.End,
                    style = LifePlus.type.meta, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

internal fun periodLabel(from: LocalDate, to: LocalDate): String =
    if (from == to) to.displayDate() else "${from.format(shortDate)} – ${to.displayDate()}"

internal fun averageLabel(counter: Counter, average: Double): String = when {
    counter.habit == Habit.Water && counter.unit == "cups" -> decimal(average / 250)
    counter.unit == "h" -> durationLabel(average.toInt())
    counter.unit == "steps" -> integer(average.toInt())
    else -> decimal(average)
}

private data class ChartPlot(val start: LocalDate, val end: LocalDate, val totals: Map<LocalDate, Int>)

@Composable
internal fun ChartCard(
    title: String, counter: Counter, totals: Map<LocalDate, Int>, start: LocalDate, end: LocalDate,
    trendLine: Boolean = false, loading: Boolean = false, height: Int = 102,
) {
    var table by rememberSaveable { mutableStateOf(false) }
    var selection by rememberSaveable(start, end) { mutableIntStateOf(-1) }
    val count = end.toEpochDay().minus(start.toEpochDay()).toInt() + 1
    val days = List(count) { start.plusDays(it.toLong()) }
    val average = totals.values.takeIf { it.isNotEmpty() }?.average()
    val divisor = when {
        counter.habit == Habit.Water && counter.unit == "cups" -> 250
        counter.unit == "h" -> 60
        else -> 1
    }
    val scaleUnit = when (counter.habit) {
        Habit.Steps -> 2000.0
        Habit.Sleep -> 120.0
        Habit.Water -> 500.0
        else -> 4.0
    }
    val color = if (LifePlus.colors.high) LifePlus.colors.palette.action else counterColors[counter.color]
    val motion = LifePlus.motion
    val grid = LifePlus.colors.palette.outlineSoft
    val dataLine = if (LifePlus.colors.dark) color else LifePlus.colors.palette.action

    GlassSurface(Modifier.fillMaxWidth(), padding = PaddingValues(start = 11.dp, end = 11.dp, top = 9.dp, bottom = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            CounterBadge(counter, size = 25)
            Text(title, Modifier.weight(1f), color = scenicText(), style = LifePlus.type.control, fontWeight = FontWeight.SemiBold)
            Text(
                if (average == null) "—" else "Avg. ${averageLabel(counter, average)}${if (counter.unit != "h") " ${counter.unit}" else ""}",
                color = scenicMuted(), style = LifePlus.type.meta,
            )
        }
        val target = ChartPlot(start, end, totals)
        Crossfade(target, animationSpec = motion.transition(motion.routeEnter), label = "Chart range") { plot ->
            val count = (plot.end.toEpochDay() - plot.start.toEpochDay()).toInt() + 1
            val days = List(count) { plot.start.plusDays(it.toLong()) }
            val max = maxOf(plot.totals.values.maxOrNull() ?: 0, counter.goal, 1)
            val ceiling = ceil(max * 1.15 / scaleUnit).coerceAtLeast(4.0) * scaleUnit
            val reveal = remember(plot) { Animatable(if (motion.reduced) 1f else 0f) }
            LaunchedEffect(motion.reduced, reveal) { reveal.animateTo(1f, motion.transition(motion.chart)) }
            if (plot.totals.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(height.dp), contentAlignment = Alignment.Center) {
                    Text(if (loading) "Loading entries…" else "No entries in this period", style = LifePlus.type.meta, color = scenicMuted())
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Column(Modifier.width(28.dp).height(height.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        for (mark in 5 downTo 0) {
                            val value = ceiling * mark / 5 / divisor
                            Text(if (value >= 1000) "${decimal(value / 1000)}k" else decimal(value),
                                Modifier.fillMaxWidth(), style = LifePlus.type.meta, color = scenicMuted(), textAlign = TextAlign.End)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        val chartInteraction = if (plot != target) Modifier.clearAndSetSemantics { }
                        else Modifier.pointerInput(count) {
                                detectTapGestures { position ->
                                    selection = ((position.x / size.width) * count).toInt().coerceIn(0, count - 1)
                                }
                            }.semantics {
                                val selectedDate = days.getOrNull(selection)
                                val overview = "$title, ${totals.size} of $count days logged, ${periodLabel(start, end)}"
                                contentDescription = if (selectedDate == null) overview else
                                    "$overview. ${selectedDate.displayDate()}, ${totals[selectedDate]?.let(counter::amount) ?: "No entry"}"
                                customActions = buildList {
                                    if (selection > 0) add(CustomAccessibilityAction("Previous day") { selection--; true })
                                    if (selection < count - 1) add(CustomAccessibilityAction("Next day") { selection++; true })
                                }
                            }
                        Canvas(Modifier.fillMaxWidth().height(height.dp).then(chartInteraction)) {
                            val inset = 5.dp.toPx()
                            val area = size.height - inset * 2
                            val slot = size.width / count
                            for (index in 0..5) {
                                val y = inset + area * index / 5
                                drawLine(grid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                            }
                            if (plot == target && selection >= 0) {
                                val x = (selection + .5f) * slot
                                drawLine(dataLine.copy(alpha = .5f), Offset(x, inset), Offset(x, inset + area), 1.dp.toPx())
                            }
                            val points = days.mapIndexed { index, day ->
                                plot.totals[day]?.let { Offset((index + .5f) * slot, inset + area * (1 - (it / ceiling).toFloat())) }
                            }
                            if (trendLine) clipRect(right = size.width * reveal.value) {
                                points.zipWithNext().forEach { (a, b) ->
                                    if (a != null && b != null) {
                                        val fill = Path().apply {
                                            moveTo(a.x, inset + area); lineTo(a.x, a.y); lineTo(b.x, b.y)
                                            lineTo(b.x, inset + area); close()
                                        }
                                        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = .32f), Color.Transparent)))
                                        drawLine(dataLine, a, b, 2.4.dp.toPx(), StrokeCap.Round)
                                    }
                                }
                                points.filterNotNull().forEach {
                                    drawCircle(dataLine.copy(alpha = .28f), 6.dp.toPx(), it)
                                    drawCircle(dataLine, 3.4.dp.toPx(), it)
                                }
                            } else {
                                points.filterNotNull().forEach { point ->
                                    val width = minOf(slot * .55f, 20.dp.toPx())
                                    val bottom = inset + area
                                    val h = ((bottom - point.y) * reveal.value).coerceAtLeast(0.5.dp.toPx())
                                    val top = bottom - h
                                    drawRoundRect(Brush.verticalGradient(
                                        listOf(color, color.copy(alpha = .54f)), startY = top, endY = bottom,
                                    ), Offset(point.x - width / 2, top), Size(width, h), CornerRadius(3.dp.toPx()))
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth()) {
                            val labelDays = if (count > 7) listOf(days.first(), days[count / 2], days.last()) else days
                            labelDays.forEach { date ->
                                Text(if (count > 7) date.format(shortDate) else date.format(weekday), Modifier.weight(1f),
                                    style = LifePlus.type.meta, color = scenicMuted(), textAlign = TextAlign.Center, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        if (totals.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val selectedDate = days.getOrNull(selection)
                val label = if (selectedDate == null) "${totals.size} of $count days logged" else
                    "${selectedDate.format(shortDate)} · ${totals[selectedDate]?.let(counter::amount) ?: "No entry"}"
                Text(label, Modifier.weight(1f), style = LifePlus.type.meta, color = scenicMuted())
                GlassTextButton(onClick = { table = true }) { Text("Data table", style = LifePlus.type.meta) }
            }
        }
    }
    if (table) AlertDialog(
        onDismissRequest = { table = false }, title = { Text("$title by day") },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                days.asReversed().forEach { date ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(date.displayDate(), Modifier.weight(1f))
                        Text(totals[date]?.let(counter::amount) ?: "No entry")
                    }
                }
            }
        },
        confirmButton = { GlassTextButton(onClick = { table = false }) { Text("Done") } },
    )
}

@Composable
internal fun ChartPeriodTabs(period: Int, select: (Int) -> Unit) = SunsetTabs(periods, period, select)
