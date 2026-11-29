@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.health.lifeplus.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class LpProgressVariant { Goal, Task, Coverage }
enum class LpRingVariant { Standard, Hero }

sealed interface LpProgress {
    data class Fraction(val fraction: Float, val exactLabel: String, val description: String = exactLabel) : LpProgress
    data class Partial(val fraction: Float, val exactLabel: String, val coverage: String) : LpProgress
    data class Coverage(val segments: List<LpCoverageSegment>, val exactLabel: String) : LpProgress
    data class Pending(val label: String) : LpProgress
    data class Missing(val label: String) : LpProgress
    data class Unavailable(val label: String) : LpProgress
}

data class LpCoverageSegment(val start: Float, val end: Float, val label: String, val partial: Boolean = false)

internal fun LpProgress.fraction() = when (this) {
    is LpProgress.Fraction -> fraction
    is LpProgress.Partial -> fraction
    else -> null
}?.takeIf(Float::isFinite)?.coerceIn(0f, 1f)

internal fun LpProgress.label() = when (this) {
    is LpProgress.Fraction -> exactLabel
    is LpProgress.Partial -> exactLabel
    is LpProgress.Coverage -> exactLabel
    is LpProgress.Pending -> label
    is LpProgress.Missing -> label
    is LpProgress.Unavailable -> label
}

private fun SemanticsPropertyReceiver.describeProgress(progress: LpProgress) {
    progress.fraction()?.let { progressBarRangeInfo = ProgressBarRangeInfo(it, 0f..1f) }
    if (progress is LpProgress.Pending) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
    stateDescription = when (progress) {
        is LpProgress.Fraction -> progress.description
        is LpProgress.Partial -> "${progress.exactLabel} · ${progress.coverage}"
        else -> progress.label()
    }
}

internal fun DrawScope.partialHatch(rect: androidx.compose.ui.geometry.Rect, color: Color) {
    clipRect(rect.left, rect.top, rect.right, rect.bottom) {
        val step = 6.dp.toPx()
        var x = rect.left - rect.height
        while (x < rect.right) {
            drawLine(color, Offset(x, rect.top), Offset(x + rect.height, rect.bottom), 2.dp.toPx())
            x += step
        }
    }
}

@Composable
fun LpLinearProgress(
    label: String, progress: LpProgress, modifier: Modifier = Modifier,
    variant: LpProgressVariant = LpProgressVariant.Goal, size: LpSize = LpSize.Standard,
    metricFamily: LpMetric? = null, supportingText: String? = null,
) {
    val c = LifePlus.colors
    val motion = LifePlus.motion
    val ink = metricFamily?.let(c::metric)?.ink ?: c.palette.action
    val direct = progress.fraction() ?: 0f
    val animated by animateFloatAsState(direct, motion.transition(motion.arc), label = "Progress")
    val height = listOf(4, 8, 12)[size.ordinal].dp
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(label, style = LifePlus.type.control)
            Text(progress.label(), style = LifePlus.type.axis, modifier = Modifier.clearAndSetSemantics { })
        }
        if (progress is LpProgress.Pending && !motion.reduced) {
            LinearProgressIndicator(Modifier.fillMaxWidth().height(height).clearAndSetSemantics { describeProgress(progress) },
                color = ink, trackColor = c.track)
        } else {
            Canvas(Modifier.fillMaxWidth().height(height).clip(LpShapes.pill).semantics { describeProgress(progress) }) {
                val radius = CornerRadius(this.size.height / 2)
                val boundary = c.borderWidth.toPx()
                drawRoundRect(c.outline, cornerRadius = radius)
                val inset = sizeForTrack(this.size, boundary)
                if (inset.width > 0 && inset.height > 0) {
                    drawRoundRect(if (c.high) c.palette.raised else c.track, Offset(boundary, boundary),
                        inset, cornerRadius = CornerRadius(inset.height / 2))
                }
                if (progress is LpProgress.Coverage) {
                    progress.segments.forEach { segment ->
                        val left = segment.start.coerceIn(0f, 1f) * this.size.width
                        val right = segment.end.coerceIn(0f, 1f) * this.size.width
                        if (right > left) {
                            val width = (right - left - if (right - left > 4.dp.toPx()) 2.dp.toPx() else 0f)
                            drawRect(ink, Offset(left, 0f), Size(width, this.size.height))
                            if (segment.partial) {
                                val rect = androidx.compose.ui.geometry.Rect(left, 0f, left + width, this.size.height)
                                drawRect(c.palette.raised, rect.topLeft, rect.size)
                                partialHatch(rect, c.outline)
                            }
                        }
                    }
                } else {
                    val fraction = if (variant == LpProgressVariant.Task) direct else animated
                    if (progress.fraction() != null && fraction > 0) {
                        val width = this.size.width * fraction
                        drawRoundRect(ink, size = Size(width, this.size.height), cornerRadius = radius)
                        if (progress is LpProgress.Partial) {
                            partialHatch(androidx.compose.ui.geometry.Rect(0f, 0f, width, this.size.height), c.palette.raised)
                        }
                    }
                }
            }
        }
        if (progress is LpProgress.Partial) Text(progress.coverage, style = LifePlus.type.meta)
        if (progress is LpProgress.Coverage) progress.segments.forEach { Text(it.label, style = LifePlus.type.meta) }
        supportingText?.let { Text(it, style = LifePlus.type.meta, color = c.muted) }
    }
}

private fun sizeForTrack(outer: Size, inset: Float) =
    Size((outer.width - inset * 2).coerceAtLeast(0f), (outer.height - inset * 2).coerceAtLeast(0f))

@Composable
fun LpProgressRing(
    progress: LpProgress, modifier: Modifier = Modifier, variant: LpRingVariant = LpRingVariant.Standard,
    size: LpSize = LpSize.Standard, metricFamily: LpMetric? = null, stateLabel: String? = null,
) {
    val c = LifePlus.colors
    val motion = LifePlus.motion
    val hero = variant == LpRingVariant.Hero
    val diameter = (if (hero) listOf(112, 144, 176) else listOf(56, 96, 144))[size.ordinal].dp
    val thickness = (if (hero) listOf(8, 10, 12) else listOf(5, 7, 10))[size.ordinal].dp
    val animated by animateFloatAsState(progress.fraction() ?: 0f, motion.transition(motion.arc), label = "Progress arc")
    val ink = metricFamily?.let(c::metric)?.ink ?: c.palette.action
    val largeText = androidx.compose.ui.platform.LocalDensity.current.fontScale * LifePlus.appearance.textSize.multiplier > 1.35f
    Column(modifier.semantics(mergeDescendants = true) {
        describeProgress(progress)
        stateLabel?.let { contentDescription = it }
    }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(diameter).background(c.palette.raised, LpShapes.pill).drawWithCache {
            val brush = Brush.sweepGradient(
                0f to c.palette.arcStart, .375f to c.palette.arcMid,
                .75f to c.palette.arcEnd, 1f to c.palette.arcEnd,
            )
            val width = thickness.toPx()
            val inset = width / 2 + c.borderWidth.toPx()
            val arcSize = sizeForTrack(this.size, inset)
            val origin = Offset(inset, inset)
            val start = if (hero) 135f else -90f
            val fullSweep = if (hero) 270f else 360f
            onDrawBehind {
                drawArc(c.outline, start, fullSweep, false, origin, arcSize,
                    style = Stroke(if (c.high) width else width + 2.dp.toPx(), cap = StrokeCap.Round))
                if (!c.high) {
                    drawArc(c.track, start, fullSweep, false, origin, arcSize,
                        style = Stroke(width, cap = StrokeCap.Round))
                }
                val sweep = fullSweep * animated
                if (progress.fraction() != null && sweep > 0f) {
                    val stroke = Stroke(width, cap = StrokeCap.Round)
                    if (hero && !c.high) rotate(start) { drawArc(brush, 0f, sweep, false, origin, arcSize, style = stroke) }
                    else drawArc(ink, start, sweep, false, origin, arcSize, style = stroke)
                }
            }
        }, contentAlignment = Alignment.Center) {
            if (progress is LpProgress.Pending) LpPending(progress.label, showLabel = false)
            else if (!largeText && progress.fraction() != null && progress.label().length <= 7) {
                Text(progress.label(), Modifier.clearAndSetSemantics { }.padding(horizontal = 12.dp),
                    style = when {
                        hero && size != LpSize.Compact -> LifePlus.type.heroValue
                        size == LpSize.Compact -> LifePlus.type.control
                        else -> LifePlus.type.metricValue
                    })
            }
        }
        if (largeText || progress.fraction() == null || progress.label().length > 7) {
            Text(progress.label(), Modifier.clearAndSetSemantics { }, style = LifePlus.type.control)
        }
        if (progress is LpProgress.Partial) {
            Row(Modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(12.dp)) {
                    partialHatch(androidx.compose.ui.geometry.Rect(Offset.Zero, this.size), c.outline)
                }
                Text(progress.coverage, style = LifePlus.type.meta)
            }
        }
    }
}

enum class LpDecor { CanvasGlow, HeroGlass, Moonlit }

@Composable
fun LpDecoration(
    decor: LpDecor, modifier: Modifier = Modifier, privatePreview: Boolean = false,
    highlightProgress: (() -> Float)? = null, content: @Composable BoxScope.() -> Unit,
) {
    val c = LifePlus.colors
    val p = c.palette
    Box(modifier.drawWithCache {
        val rtl = layoutDirection == LayoutDirection.Rtl
        val start = Offset(if (rtl) size.width else 0f, 0f)
        val end = Offset(if (rtl) 0f else size.width, size.height)
        val base = if (decor == LpDecor.CanvasGlow) p.canvas else p.raised
        val brush = when (decor) {
            LpDecor.CanvasGlow -> Brush.radialGradient(
                0f to p.arcStart.copy(alpha = if (c.dark) .14f else .18f),
                .55f to p.arcMid.copy(alpha = if (c.dark) .05f else .07f),
                1f to Color.Transparent, center = Offset(size.width * if (rtl) .78f else .22f, 320.dp.toPx() * .06f),
                radius = 300.dp.toPx(),
            )
            LpDecor.HeroGlass -> Brush.linearGradient(
                0f to p.arcStart.copy(alpha = if (c.dark) .20f else .18f),
                .55f to p.arcMid.copy(alpha = if (c.dark) .12f else .08f),
                1f to p.arcEnd.copy(alpha = if (c.dark) .14f else .10f), start = start, end = end,
            )
            LpDecor.Moonlit -> Brush.linearGradient(listOf(c.moonlitStart, c.moonlitEnd), start, end)
        }
        val highlight = Brush.linearGradient(
            listOf(if (c.dark) p.arcStart.copy(alpha = .24f) else Color.White.copy(alpha = .45f), Color.Transparent),
            start, Offset(end.x, 0f),
        )
        onDrawBehind {
            drawRect(if (privatePreview || c.high) p.raised else base)
            if (!privatePreview && !c.high) when (decor) {
                LpDecor.CanvasGlow -> drawRect(brush, size = Size(size.width, minOf(size.height, 320.dp.toPx())))
                LpDecor.HeroGlass -> {
                    drawRect(brush)
                    drawRect(highlight, size = Size(size.width, 1.dp.toPx()))
                    val progress = highlightProgress?.invoke()
                    if (progress != null && progress > 0f && progress < 1f) {
                        val stripe = 24.dp.toPx()
                        val x = (size.width + stripe) * (if (rtl) 1f - progress else progress) - stripe
                        val ink = if (c.dark) p.arcStart else Color.White
                        val alpha = .16f * (1f - kotlin.math.abs(progress * 2f - 1f))
                        clipRect {
                            drawRect(Brush.horizontalGradient(
                                listOf(Color.Transparent, ink.copy(alpha = alpha), Color.Transparent),
                                startX = x, endX = x + stripe,
                            ), topLeft = Offset(x, 0f), size = Size(stripe, size.height))
                        }
                    }
                }
                LpDecor.Moonlit -> {
                    drawRect(brush)
                    drawRect(c.moonlitOutline, style = Stroke(2.dp.toPx()))
                }
            }
        }
    }, content = content)
}

data class LpGoalRow(val id: String, val name: String, val criterion: String, val status: String, val tone: LpTone = LpTone.Neutral)

@Composable
fun LpDailyHero(
    dateLabel: String, greeting: String, met: Int, evaluable: Int, unknown: Int, goals: List<LpGoalRow>,
    expanded: Boolean, onExpandChange: (Boolean) -> Unit, modifier: Modifier = Modifier,
    size: LpSize = LpSize.Standard, loadState: LpLoad = LpLoad.Ready, onSetup: LpAction? = null,
    onRetry: (() -> Unit)? = null, goalSummary: String = "$met of $evaluable goals met",
    unknownLabel: String = "$unknown unknown", showLabel: String = "Show goals",
    hideLabel: String = "Hide goals", noGoalsLabel: String = "No goals to evaluate",
    confirmedGoalChangeId: String? = null,
) {
    val c = LifePlus.colors
    val motion = LifePlus.motion
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.run {
        if (android.os.Build.VERSION.SDK_INT >= 24) locales[0] else {
            @Suppress("DEPRECATION")
            locale
        }
    }
    val ratio = if (evaluable > 0) met / evaluable.toFloat() else null
    val highlight = remember { Animatable(1f) }
    var lastHighlight by rememberSaveable { mutableStateOf(confirmedGoalChangeId) }
    LaunchedEffect(confirmedGoalChangeId, motion.reduced, c.high, expanded) {
        val eligible = confirmedGoalChangeId != null && confirmedGoalChangeId != lastHighlight &&
            loadState is LpLoad.Ready && !motion.reduced && !c.high
        lastHighlight = confirmedGoalChangeId
        if (eligible) {
            highlight.snapTo(0f)
            highlight.animateTo(1f, motion.transition(motion.highlight))
        } else highlight.snapTo(1f)
    }
    val supporting: @Composable (Modifier) -> Unit = { placement ->
        Column(placement.background(c.palette.raised, LpShapes.control).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(dateLabel, style = LifePlus.type.control, color = c.muted)
            LpHeading(greeting, screen = true)
            if (ratio != null) Text(goalSummary) else Text(noGoalsLabel)
            if (unknown > 0) Text(unknownLabel, style = LifePlus.type.control)
            if (evaluable > 0 || goals.isNotEmpty()) {
                LpButton(if (expanded) hideLabel else showLabel, { onExpandChange(!expanded) },
                    Modifier.semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" },
                    variant = if (expanded) LpButtonVariant.Tonal else LpButtonVariant.Text)
            } else onSetup?.let { LpButton(it.label, it.onClick, enabled = it.enabled) }
        }
    }
    LpSurface(modifier, LpShapes.hero, elevated = true) {
        LpDecoration(LpDecor.HeroGlass, Modifier.fillMaxWidth(), highlightProgress = { highlight.value }) {
            Column(Modifier.padding(listOf(16, 20, 24)[size.ordinal].dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (loadState is LpLoad.Initial) {
                    LpSkeleton(LpSkeletonLayout.Tile, loadState.label)
                } else {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val ring: @Composable () -> Unit = {
                            if (ratio != null) {
                                val label = java.text.NumberFormat.getPercentInstance(locale).format(ratio.toDouble())
                                LpProgressRing(LpProgress.Fraction(ratio, label, goalSummary), variant = LpRingVariant.Hero, size = size)
                            }
                        }
                        if (maxWidth >= 400.dp && androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.3f) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                supporting(Modifier.weight(1f))
                                ring()
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                supporting(Modifier.fillMaxWidth())
                                ring()
                            }
                        }
                    }
                    LpLoadMessage(loadState, onRetry)
                    AnimatedVisibility(expanded, enter = expandVertically(motion.transition(motion.expand)) +
                        fadeIn(motion.transition(motion.expand)), exit = shrinkVertically(motion.transition(motion.expand)) +
                        fadeOut(motion.transition(motion.expand))) {
                        Column(Modifier.fillMaxWidth().background(c.palette.raised, LpShapes.control).padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(color = c.palette.outlineSoft)
                            goals.forEach { goal ->
                                key(goal.id) {
                                    Column {
                                        Text(goal.name, style = LifePlus.type.control)
                                        Text(goal.criterion, style = LifePlus.type.meta)
                                        LpStatusBadge(goal.status, tone = goal.tone, size = LpSize.Compact)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
