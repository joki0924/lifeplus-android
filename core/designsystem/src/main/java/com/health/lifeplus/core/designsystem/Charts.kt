@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.health.lifeplus.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

enum class LpPlotKind { Totals, Measurement, Interval, Rating, Proportion, Hourly, Comparison, Scatter, Sparkline }

data class LpSeries(val id: String, val label: String, val family: LpMetric = LpMetric.Generic)
data class LpTick(val fraction: Float, val label: String)
data class LpChartScale(
    val x: List<LpTick>, val y: List<LpTick>, val baseline: Float = 0f, val goal: Float? = null,
)
data class LpObservation(
    val id: String, val seriesId: String, val x: Float, val y: Float?,
    val date: String, val value: String, val unit: String, val source: String, val coverage: String,
    val partial: Boolean = false, val connectFromPrevious: Boolean = true,
    val endX: Float? = null, val lane: Int = 0,
)
/**
 * [seriesOrder] contains the complete comparable set of up to six IDs, including filtered series.
 * Leave it empty for a standalone chart whose styles can be derived from its visible set.
 */
data class LpDataset(
    val series: List<LpSeries>, val observations: List<LpObservation>, val context: String, val summary: String,
    val unavailableLabel: String? = null,
    val seriesOrder: List<String> = emptyList(),
)

private val defaultFamilies = listOf(LpMetric.Hydration, LpMetric.Meals, LpMetric.Movement,
    LpMetric.Sleep, LpMetric.Phone, LpMetric.PersonalCare)

private val seriesDashes = listOf(null, floatArrayOf(6f, 4f), floatArrayOf(2f, 4f),
    floatArrayOf(8f, 3f, 2f, 3f), floatArrayOf(10f, 4f), floatArrayOf(4f, 2f, 4f, 4f))

@Composable
fun LpChart(
    title: String, dataset: LpDataset, plotKind: LpPlotKind, scale: LpChartScale, selectedId: String?,
    onSelect: (String) -> Unit, onOpenTable: () -> Unit, modifier: Modifier = Modifier,
    size: LpSize = LpSize.Standard, loadState: LpLoad = LpLoad.Ready, onRetry: (() -> Unit)? = null,
    tableLabel: String = "View data table", previousLabel: String = "Previous point", nextLabel: String = "Next point",
) {
    val colors = LifePlus.colors
    val series = remember(dataset.series) { dataset.series.sortedBy { it.id }.take(6) }
    val points = remember(dataset.observations, series) {
        val visible = series.map { it.id }.toSet()
        dataset.observations.filter { it.seriesId in visible && it.x.isFinite() }
            .sortedWith(compareBy(LpObservation::x, LpObservation::seriesId, LpObservation::id))
    }
    val selectedIndex = points.indexOfFirst { it.id == selectedId }
    val selected = points.getOrNull(selectedIndex)
    val order = dataset.seriesOrder.ifEmpty { series.map { it.id } }
    val styles = series.mapIndexed { index, entry ->
        order.indexOf(entry.id).takeIf { it in defaultFamilies.indices } ?: index
    }
    val palette = series.mapIndexed { index, entry ->
        colors.metric(if (order.size == 1) entry.family else defaultFamilies[styles[index]])
    }
    val spark = plotKind == LpPlotKind.Sparkline
    val intervals = plotKind == LpPlotKind.Interval
    val measurer = rememberTextMeasurer()
    val axisStyle = LifePlus.type.axis
    val yTicks = scale.y.filter { it.fraction.isFinite() }
    val density = LocalDensity.current
    val axisWidth = if (spark) 0.dp else with(density) {
        ((yTicks.maxOfOrNull { measurer.measure(it.label, axisStyle).size.width } ?: 0).toDp() + 8.dp).coerceAtLeast(48.dp)
    }
    LpSurface(modifier, elevated = !spark) {
        Column(Modifier.fillMaxWidth().padding(if (spark || size == LpSize.Compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LpHeading(title)
            Text(dataset.context, style = LifePlus.type.control)
            if (loadState is LpLoad.Initial) {
                LpSkeleton(LpSkeletonLayout.Tile, loadState.label)
                return@Column
            }
            LpLoadMessage(loadState, onRetry)
            val unavailable = dataset.unavailableLabel
            if (unavailable != null || points.isEmpty()) {
                Text(unavailable ?: dataset.summary, style = LifePlus.type.control)
            } else {
                val graphHeight = if (spark) 48.dp else listOf(144, 200, 264)[size.ordinal].dp
                val select by rememberUpdatedState(onSelect)
                val comparisons = plotKind in setOf(LpPlotKind.Totals, LpPlotKind.Hourly, LpPlotKind.Comparison, LpPlotKind.Proportion)
                val line = plotKind in setOf(LpPlotKind.Measurement, LpPlotKind.Sparkline)
                val lanes = 1 + (points.maxOfOrNull { it.lane } ?: 0).coerceAtLeast(0)
                val positions = points.map { it.x }.distinct()
                val previousAction = CustomAccessibilityAction(previousLabel) {
                    points.getOrNull(selectedIndex - 1)?.let { select(it.id); true } ?: false
                }
                val nextAction = CustomAccessibilityAction(nextLabel) {
                    points.getOrNull(selectedIndex + 1)?.let { select(it.id); true } ?: false
                }
                CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    Row(Modifier.fillMaxWidth()) {
                        if (!spark) {
                            Layout(
                                content = {
                                    yTicks.forEach { tick ->
                                        Text(tick.label, style = axisStyle, color = colors.muted)
                                    }
                                },
                                modifier = Modifier.width(axisWidth).height(graphHeight).clearAndSetSemantics { },
                            ) { measurables, constraints ->
                                val gap = 8.dp.roundToPx()
                                val bounds = Constraints(maxWidth = (constraints.maxWidth - gap).coerceAtLeast(0),
                                    maxHeight = constraints.maxHeight)
                                val labels = measurables.map { it.measure(bounds) }
                                layout(constraints.maxWidth, constraints.maxHeight) {
                                    labels.forEachIndexed { index, label ->
                                        val maxTop = (constraints.maxHeight - label.height).coerceAtLeast(0)
                                        val desired = plotPosition(1f - yTicks[index].fraction,
                                            constraints.maxHeight.toFloat(), if (intervals) 0f else 4.dp.toPx()) - label.height / 2f
                                        label.place(constraints.maxWidth - gap - label.width,
                                            desired.roundToInt().coerceIn(0, maxTop))
                                    }
                                }
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Canvas(
                                Modifier.fillMaxWidth().height(graphHeight)
                                    .semantics {
                                        contentDescription = dataset.summary
                                        if (!spark) customActions = listOf(previousAction, nextAction)
                                    }
                                    .then(if (spark) Modifier else Modifier.pointerInput(points, plotKind) {
                                        awaitEachGesture {
                                            var inspectedId: String? = null
                                            fun inspect(position: Offset) {
                                                val viewport = this@pointerInput.size
                                                val inset = 4.dp.toPx()
                                                val fraction = plotFraction(position.x, viewport.width.toFloat(), inset)
                                                val value = 1f - plotFraction(position.y, viewport.height.toFloat(), inset)
                                                val candidate = if (intervals) {
                                                    val lane = (position.y / viewport.height.coerceAtLeast(1) * lanes)
                                                        .toInt().coerceIn(0, lanes - 1)
                                                    points.filter { it.lane.coerceAtLeast(0) == lane }
                                                        .minByOrNull { point ->
                                                            val end = point.endX?.takeIf(Float::isFinite) ?: point.x
                                                            abs(fraction - fraction.coerceIn(minOf(point.x, end), maxOf(point.x, end)))
                                                        }
                                                } else {
                                                    points.minWithOrNull(compareBy<LpObservation>(
                                                        { abs(it.x - fraction) },
                                                        { it.y?.takeIf(Float::isFinite)?.let { y -> abs(y - value) } ?: 2f },
                                                    ))
                                                }
                                                if (candidate != null && candidate.id != inspectedId) {
                                                    inspectedId = candidate.id
                                                    select(candidate.id)
                                                }
                                            }
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            inspect(down.position)
                                            do {
                                                val event = awaitPointerEvent()
                                                val active = event.changes.firstOrNull { it.id == down.id }
                                                if (active != null && active.pressed && !active.isConsumed) inspect(active.position)
                                            } while (event.changes.any { it.pressed })
                                        }
                                    }),
                            ) {
                                val w = this.size.width
                                val h = this.size.height
                                fun px(x: Float) = plotPosition(x, w, 4.dp.toPx())
                                fun py(y: Float) = plotPosition(1f - y, h, 4.dp.toPx())
                                clipRect {
                                    if (!spark) {
                                        yTicks.forEach { tick ->
                                            val y = if (intervals) (1f - tick.fraction) * h else py(tick.fraction)
                                            drawLine(colors.palette.outlineSoft, Offset(0f, y),
                                                Offset(w, y), 1.dp.toPx())
                                        }
                                        drawLine(colors.outline, Offset(0f, py(scale.baseline)), Offset(w, py(scale.baseline)), 1.dp.toPx())
                                        drawLine(colors.outline, Offset.Zero, Offset(0f, h), 1.dp.toPx())
                                    }
                                    scale.goal?.let { goal ->
                                        drawLine(colors.outline, Offset(0f, py(goal)), Offset(w, py(goal)), 2.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
                                    }
                                    series.forEachIndexed { index, spec ->
                                        val pair = palette[index]
                                        val style = styles[index]
                                        var prior: Offset? = null
                                        points.filter { it.seriesId == spec.id }.forEach { point ->
                                            val value = point.y?.takeIf(Float::isFinite)
                                            if (intervals && point.endX != null && point.endX.isFinite()) {
                                                val laneHeight = h / lanes
                                                val y = (point.lane.coerceAtLeast(0) + .5f) * laneHeight
                                                val rail = minOf(12.dp.toPx(), laneHeight)
                                                val left = px(minOf(point.x, point.endX))
                                                val right = px(maxOf(point.x, point.endX))
                                                drawRoundRect(pair.ink, Offset(left, y - rail / 2),
                                                    Size(right - left, rail), CornerRadius(4.dp.toPx()))
                                            } else if (value != null) {
                                                val mark = Offset(px(point.x), py(value))
                                                if (comparisons && value != scale.baseline) {
                                                    val group = w / positions.size.coerceAtLeast(1)
                                                    val width = ((group - 4.dp.toPx()) / series.size).coerceIn(4.dp.toPx(), 24.dp.toPx())
                                                    val left = mark.x + (index - series.size / 2f) * width
                                                    val baseline = py(scale.baseline)
                                                    val rect = Rect(left, minOf(mark.y, baseline), left + width, maxOf(mark.y, baseline))
                                                    drawSeriesBar(rect, pair, style, point.partial, colors)
                                                } else {
                                                    if (line && point.connectFromPrevious && !point.partial) prior?.let {
                                                        val dash = if (order.size > 1) seriesDashes[style]?.map { it.dp.toPx() }?.toFloatArray() else null
                                                        drawLine(pair.ink, it, mark, 2.dp.toPx(),
                                                            pathEffect = dash?.let { PathEffect.dashPathEffect(it) })
                                                    }
                                                    seriesMarker(pair.ink, mark, style, if (selected?.id == point.id) 8.dp.toPx() else 6.dp.toPx())
                                                }
                                                prior = if (point.partial) null else mark
                                            } else prior = null
                                        }
                                    }
                                    if (!spark) selected?.let {
                                        val x = px(it.x)
                                        drawLine(colors.focus, Offset(x, 0f), Offset(x, h), 1.dp.toPx())
                                        val y = if (intervals) (it.lane.coerceAtLeast(0) + .5f) * h / lanes
                                            else it.y?.takeIf(Float::isFinite)?.let(::py)
                                        y?.let { markerY ->
                                            drawCircle(colors.focus, 5.dp.toPx(), Offset(x, markerY), style = Stroke(2.dp.toPx()))
                                        }
                                    }
                                }
                            }
                            if (!spark) {
                                LpPeriodAxis(scale.x)
                            }
                        }
                    }
                }
                if (!spark) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        series.forEachIndexed { index, entry ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Canvas(Modifier.size(12.dp)) { seriesMarker(palette[index].ink, center, styles[index], 8.dp.toPx()) }
                                Text(entry.label, style = axisStyle)
                            }
                        }
                    }
                    selected?.let {
                        val seriesLabel = series.firstOrNull { entry -> entry.id == it.seriesId }?.label.orEmpty()
                        Text(listOf(it.date, seriesLabel, it.value, it.unit, it.source, it.coverage).filter(String::isNotBlank).joinToString(" · "),
                            style = LifePlus.type.control)
                    }
                    LpActionRow(listOf(
                        LpAction(previousLabel, { points.getOrNull(selectedIndex - 1)?.let { onSelect(it.id) } }, selectedIndex > 0),
                        LpAction(nextLabel, { points.getOrNull(selectedIndex + 1)?.let { onSelect(it.id) } }, selectedIndex < points.lastIndex),
                    ))
                }
            }
            LpButton(tableLabel, onOpenTable, variant = LpButtonVariant.Text)
        }
    }
}

internal fun plotPosition(fraction: Float, extent: Float, inset: Float): Float {
    val edge = inset.coerceAtMost(extent / 2f)
    return edge + fraction.coerceIn(0f, 1f) * (extent - 2 * edge)
}

internal fun plotFraction(position: Float, extent: Float, inset: Float): Float {
    val span = extent - 2 * inset
    if (span <= 0f) return .5f
    return ((position - inset) / span).coerceIn(0f, 1f)
}

@Composable
private fun LpPeriodAxis(ticks: List<LpTick>) {
    val sorted = ticks.filter { it.fraction.isFinite() }.sortedBy { it.fraction }
    val ink = LifePlus.colors.muted
    val style = LifePlus.type.axis
    Layout(
        content = { sorted.forEach { Text(it.label, color = ink, style = style) } },
        modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp).clearAndSetSemantics { },
    ) { measurables, constraints ->
        val gap = 8.dp.roundToPx()
        val labelWidth = if (sorted.size < 2) constraints.maxWidth else (constraints.maxWidth - gap).coerceAtLeast(0) / 2
        val labels = measurables.map { it.measure(Constraints(maxWidth = labelWidth, maxHeight = constraints.maxHeight)) }
        val starts = labels.mapIndexed { index, label ->
            val left = plotPosition(sorted[index].fraction, constraints.maxWidth.toFloat(), 4.dp.toPx()) - label.width / 2f
            left.roundToInt().coerceIn(0, constraints.maxWidth - label.width)
        }
        val height = constraints.constrainHeight(labels.maxOfOrNull { it.height } ?: 0)
        layout(constraints.maxWidth, height) {
            val last = labels.lastIndex
            var end = -gap
            labels.forEachIndexed { index, label ->
                val start = starts[index]
                val right = start + label.width
                if (index == 0 || index == last || (start >= end + gap && right + gap <= starts[last])) {
                    label.place(start, 0)
                    end = right
                }
            }
        }
    }
}

private fun DrawScope.seriesMarker(color: Color, center: Offset, index: Int, diameter: Float) {
    val r = diameter / 2
    when (index) {
        0 -> drawCircle(color, r, center)
        1 -> drawRect(color, center - Offset(r, r), Size(diameter, diameter))
        2, 3 -> {
            val marker = Path().apply {
                moveTo(center.x, center.y - r)
                lineTo(center.x + r, if (index == 2) center.y + r else center.y)
                if (index == 3) lineTo(center.x, center.y + r)
                lineTo(center.x - r, if (index == 2) center.y + r else center.y)
                close()
            }
            drawPath(marker, color)
        }
        else -> {
            val angled = index == 5
            val y = if (angled) r else 0f
            val x = if (angled) r else 0f
            drawLine(color, center + Offset(-r, -y), center + Offset(r, y), 1.5.dp.toPx())
            drawLine(color, center + Offset(x, -r), center + Offset(-x, r), 1.5.dp.toPx())
        }
    }
}

private fun DrawScope.drawSeriesBar(rect: Rect, pair: LpColorPair, index: Int, partial: Boolean, colors: LpColors) {
    val shape = Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(rect, topLeft = CornerRadius(4.dp.toPx()),
            topRight = CornerRadius(4.dp.toPx())))
    }
    clipPath(shape) {
        drawRect(if (partial) colors.palette.raised else if (index == 0) pair.ink else pair.container, rect.topLeft, rect.size)
        if (partial) partialHatch(rect, colors.outline)
        else {
            val step = 5.dp.toPx()
            val stroke = 1.dp.toPx()
            if (index == 1 || index == 4) {
                var x = rect.left
                while (x <= rect.right) {
                    drawLine(pair.ink, Offset(x, rect.top), Offset(x, rect.bottom), stroke)
                    x += step
                }
            }
            if (index == 2 || index == 4) {
                var y = rect.top
                while (y <= rect.bottom) {
                    drawLine(pair.ink, Offset(rect.left, y), Offset(rect.right, y), stroke)
                    y += step
                }
            }
            if (index == 3) {
                var x = rect.left
                while (x <= rect.right) {
                    var y = rect.top
                    while (y <= rect.bottom) {
                        drawCircle(pair.ink, stroke, Offset(x, y))
                        y += step
                    }
                    x += step
                }
            }
            if (index == 5) {
                var x = rect.left - rect.height
                while (x <= rect.right) {
                    drawLine(pair.ink, Offset(x, rect.bottom), Offset(x + rect.height, rect.top), stroke)
                    x += step
                }
            }
        }
    }
    if (partial) drawPath(shape, pair.ink, style = Stroke(1.dp.toPx()))
}

data class LpTableColumn(val id: String, val title: String)
data class LpTableRow(val id: String, val cells: Map<String, String>)

@Composable
fun LpDataTable(
    columns: List<LpTableColumn>, rows: List<LpTableRow>, modifier: Modifier = Modifier,
    sortId: String? = null, onSort: ((String) -> Unit)? = null,
    onOpenRecord: ((String) -> Unit)? = null, openLabel: String = "Open record",
) {
    BoxWithConstraints(modifier) {
        val limit = 560.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale
        val narrow = maxWidth < limit
        LazyColumn(Modifier.fillMaxWidth().semantics { collectionInfo = CollectionInfo(rows.size, columns.size) },
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!narrow || onSort != null) {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        columns.forEach { column ->
                            if (onSort != null) LpChoiceChip(column.title, sortId == column.id, { onSort(column.id) })
                            else Text(column.title, Modifier.padding(12.dp).semantics { heading() }, style = LifePlus.type.control)
                        }
                    }
                }
            }
            items(rows, key = { it.id }) { row ->
                LpSurface(Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (narrow) {
                            columns.forEach { column ->
                                Text("${column.title} · ${row.cells[column.id].orEmpty()}", style = LifePlus.type.control)
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                columns.forEach { column ->
                                    Text(row.cells[column.id].orEmpty(), Modifier.weight(1f), style = LifePlus.type.control)
                                }
                            }
                        }
                        onOpenRecord?.let { LpButton(openLabel, { it(row.id) }, variant = LpButtonVariant.Text) }
                    }
                }
            }
        }
    }
}
