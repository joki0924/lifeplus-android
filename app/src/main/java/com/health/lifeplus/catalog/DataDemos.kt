@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.health.lifeplus.catalog

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*
import kotlin.math.roundToInt

@Composable
internal fun ChartDemo() {
    var kind by rememberSaveable { mutableStateOf(LpPlotKind.Totals) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var table by rememberSaveable { mutableStateOf(false) }
    val days = listOf("Nov 23", "Nov 24", "Nov 25", "Nov 26", "Nov 27", "Nov 28", "Nov 29")
    val hours = listOf("6 AM", "7 AM", "8 AM", "9 AM", "10 AM", "11 AM", "Noon")
    val interval = kind == LpPlotKind.Interval
    val hourly = kind == LpPlotKind.Hourly
    val measurement = kind == LpPlotKind.Measurement || kind == LpPlotKind.Scatter
    val rating = kind == LpPlotKind.Rating
    val proportion = kind == LpPlotKind.Proportion
    val bars = kind in listOf(LpPlotKind.Totals, LpPlotKind.Hourly, LpPlotKind.Comparison, LpPlotKind.Proportion)
    val labels = if (hourly) hours else days
    val series = when (kind) {
        LpPlotKind.Comparison -> listOf(LpSeries("water", "Water", LpMetric.Hydration), LpSeries("tea", "Tea"))
        LpPlotKind.Interval -> listOf(LpSeries("sleep", "Sleep", LpMetric.Sleep))
        LpPlotKind.Measurement, LpPlotKind.Scatter -> listOf(LpSeries("weight", "Weight", LpMetric.Generic))
        LpPlotKind.Rating -> listOf(LpSeries("recovery", "Recovery", LpMetric.PersonalCare))
        LpPlotKind.Proportion -> listOf(LpSeries("goal", "Days meeting the movement goal", LpMetric.Movement))
        else -> listOf(LpSeries("water", "Water", LpMetric.Hydration))
    }
    val context = when {
        interval -> "November 23–29 · Local time · Manual"
        hourly -> "November 29 · Hourly totals · mL"
        measurement -> "November 23–29 · Weight in kg · Manual"
        rating -> "November 23–29 · Rating from 1 to 5 · Manual"
        proportion -> "Rolling weeks · Share of observed days"
        else -> "November 23–29 · mL · Manual and import"
    }
    val values = when {
        interval -> listOf(.70f, .78f, .75f, null, .80f, .82f, .71f)
        measurement -> listOf(.56f, .57f, .55f, null, .58f, .57f, .57f)
        rating -> listOf(.6f, .8f, .4f, null, .8f, 1f, .6f)
        else -> listOf(.45f, .7f, 0f, null, .55f, .85f, .75f)
    }
    val points = labels.flatMapIndexed { index, label ->
        series.mapIndexed { seriesIndex, entry ->
            val value = values[index]?.let { if (seriesIndex == 0) it else it * .6f }
            val partial = index == 4 && bars
            val x = when {
                bars -> (index + .5f) / labels.size
                interval -> .08f + (index % 3) * .035f
                else -> index / 6f
            }
            val display = when {
                value == null -> "No observation"
                interval -> "${(value * 10f * 60).roundToInt() / 60} h ${(value * 10f * 60).roundToInt() % 60} min"
                measurement -> "${(600 + (value * 200).roundToInt()) / 10.0}"
                rating -> "${(value * 5).roundToInt()} of 5"
                proportion -> "${(value * 100).roundToInt()}%"
                else -> (value * 1_000).roundToInt().toString()
            }
            val unit = when {
                value == null || interval || rating || proportion -> ""
                measurement -> "kg"
                else -> "mL"
            }
            LpObservation(
                id = "${entry.id}-$index", seriesId = entry.id, x = x, y = if (interval) null else value,
                date = label, value = display, unit = unit, source = if (partial) "Import" else "Manual",
                coverage = when {
                    partial -> "Partial · Some observations unavailable"
                    value == null -> "Missing"
                    else -> "Complete"
                },
                partial = partial, endX = if (interval && value != null) x + value else null, lane = index,
            )
        }
    }
    var sort by rememberSaveable { mutableStateOf("date") }
    val dataset = LpDataset(series, points, context, "Seven sample observations with one missing value")
    val yTicks = if (interval) {
        days.mapIndexed { index, label -> LpTick(1f - (index + .5f) / days.size, label) }
    } else when {
        measurement -> listOf("60", "70", "80")
        rating -> listOf("0", "2.5", "5")
        proportion -> listOf("0%", "50%", "100%")
        else -> listOf("0", "500", "1,000")
    }.mapIndexed { index, label -> LpTick(index * .5f, label) }
    val xTicks = when {
        interval -> listOf(LpTick(0f, "10 PM"), LpTick(.5f, "3 AM"), LpTick(1f, "8 AM"))
        bars -> listOf(0, 3, 6).map { LpTick((it + .5f) / labels.size, labels[it]) }
        else -> listOf(LpTick(0f, labels[0]), LpTick(.5f, labels[3]), LpTick(1f, labels[6]))
    }
    val chart = LpChartScale(xTicks, yTicks, goal = if (kind == LpPlotKind.Totals) .75f else null)
    LpTabs(LpPlotKind.entries.map { LpTab(it.name, it.name) }, kind.name, {
        kind = LpPlotKind.valueOf(it)
        selected = null
    })
    LpChart("Weekly observations", dataset, kind, chart, selected, { selected = it }, { table = true }, Modifier.fillMaxWidth())
    if (table) {
        LpSheet("Sample data table", { table = false }, listOf(LpAction("Done", { table = false }))) {
            val rows = points.map {
                LpTableRow(it.id, mapOf("date" to it.date, "series" to series.first { entry -> entry.id == it.seriesId }.label,
                    "value" to it.value, "unit" to it.unit, "source" to it.source, "coverage" to it.coverage))
            }.let { if (sort == "date") it else it.sortedBy { row -> row.cells[sort] } }
            LpDataTable(listOf(LpTableColumn("date", "Date"), LpTableColumn("series", "Series"),
                LpTableColumn("value", "Value"), LpTableColumn("unit", "Unit"),
                LpTableColumn("source", "Source"), LpTableColumn("coverage", "Coverage")), rows,
                Modifier.fillMaxWidth().height(300.dp), sortId = sort, onSort = { sort = it })
        }
    }
}

@Composable
internal fun TimelineDemo() {
    var expanded by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    val entries = listOf(
        LpTimelineEntry("water", "Water · 250 mL", "8:24 AM", LpMetric.Hydration, "Manual", detail = "Logged after breakfast."),
        LpTimelineEntry("phone", "Phone use · 38 min", "9:20 AM", LpMetric.Phone, "Import", "Partial",
            preview = "Observed until noon", detail = "Background access was unavailable after noon."),
    )
    val dayOnly = LpTimelineEntry("walk", "Walk · 15 min", "Time not recorded", LpMetric.Movement, "Manual")
    LpTimeline(
        listOf(LpTimelineGroup("timed", "November 29", entries, "Two timed entries"),
            LpTimelineGroup("dateOnly", "Date-only entries", listOf(dayOnly))),
        expanded.toSet(), { id ->
            expanded = if (id in expanded) expanded - id else expanded + id
        },
        Modifier.fillMaxWidth().height(440.dp), selectionId = opened, onOpen = { opened = it },
    )
    opened?.let { id ->
        LpDialog("Entry details", "Done", { opened = null }, { opened = null }, cancelLabel = null) {
            Text((entries + dayOnly).first { it.id == id }.title)
        }
    }
}
