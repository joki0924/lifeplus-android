package com.health.lifeplus.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

/**
 * Only the decorative artwork belongs to the capture layer. Labels, numbers and
 * actions are drawn separately, above the frost.
 */
@Composable
internal fun LpFrostedHero(
    modifier: Modifier,
    highlightProgress: (() -> Float)?,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LifePlus.colors
    val palette = colors.palette
    val state = remember { HazeState() }
    val style = remember(palette.raised, colors.dark) {
        HazeStyle(
            backgroundColor = palette.raised,
            tint = HazeTint(palette.raised.copy(alpha = if (colors.dark) .26f else .38f)),
            fallbackTint = HazeTint(palette.raised.copy(alpha = if (colors.dark) .24f else .32f)),
            blurRadius = 24.dp,
            noiseFactor = .12f,
        )
    }
    Box(modifier) {
        Box(Modifier.matchParentSize().haze(state).heroArtwork(colors))
        Box(Modifier.matchParentSize().hazeChild(state, style))
        Box(Modifier.matchParentSize().heroRim(colors, highlightProgress))
        content()
    }
}

private fun Modifier.heroArtwork(colors: LpColors) = drawWithCache {
    val palette = colors.palette
    val rtl = layoutDirection == LayoutDirection.Rtl
    fun x(fraction: Float) = size.width * if (rtl) 1f - fraction else fraction
    val radius = size.maxDimension.coerceAtLeast(1f)
    val amber = Brush.radialGradient(
        listOf(palette.arcStart.copy(alpha = if (colors.dark) .76f else .64f), Color.Transparent),
        center = Offset(x(.03f), size.height * .05f), radius = radius * .88f,
    )
    val violet = Brush.radialGradient(
        listOf(palette.arcEnd.copy(alpha = if (colors.dark) .72f else .55f), Color.Transparent),
        center = Offset(x(.94f), size.height * .9f), radius = radius * .76f,
    )
    val ribbon = Path().apply {
        moveTo(x(-.10f), size.height * .57f)
        cubicTo(x(.24f), size.height * .06f, x(.61f), size.height * .86f, x(1.12f), size.height * .22f)
    }
    val reflection = Brush.linearGradient(
        listOf(Color.Transparent, palette.arcMid.copy(alpha = .58f), Color.White.copy(alpha = .44f)),
        start = Offset(x(0f), size.height), end = Offset(x(1f), 0f),
    )
    onDrawBehind {
        drawRect(palette.raised)
        drawRect(amber)
        drawRect(violet)
        drawPath(ribbon, reflection, style = Stroke(24.dp.toPx()))
    }
}

private fun Modifier.heroRim(colors: LpColors, highlightProgress: (() -> Float)?) = drawWithCache {
    val rtl = layoutDirection == LayoutDirection.Rtl
    val start = if (rtl) size.width else 0f
    val end = if (rtl) 0f else size.width
    val edge = Brush.horizontalGradient(
        0f to Color.White.copy(alpha = if (colors.dark) .76f else .96f),
        .47f to colors.palette.arcStart.copy(alpha = .40f),
        1f to Color.Transparent,
        startX = start, endX = end,
    )
    val bloom = Brush.verticalGradient(
        listOf(colors.palette.arcStart.copy(alpha = .25f), Color.Transparent),
        endY = 20.dp.toPx(),
    )
    onDrawBehind {
        drawRect(bloom, size = Size(size.width, minOf(size.height, 20.dp.toPx())))
        drawRect(edge, size = Size(size.width, 2.dp.toPx()))
        val progress = highlightProgress?.invoke() ?: 1f
        if (progress > 0f && progress < 1f) {
            val stripe = 54.dp.toPx()
            val left = (size.width + stripe) * (if (rtl) 1f - progress else progress) - stripe
            val sheen = Brush.horizontalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = .25f), Color.Transparent),
                startX = left, endX = left + stripe,
            )
            drawRect(sheen, Offset(left, 0f), Size(stripe, size.height))
        }
    }
}

/** A bounded reflection for tactile controls and opaque utility cards. */
internal fun Modifier.lpSurfaceSheen(colors: LpColors, ink: Color, strength: Float = 1f): Modifier {
    if (colors.high) return this
    return drawWithCache {
        val reflection = Brush.verticalGradient(
            0f to Color.White.copy(alpha = (if (colors.dark) .28f else .63f) * strength),
            .08f to ink.copy(alpha = .22f * strength),
            .62f to Color.Transparent,
            1f to Color.Transparent,
            endY = minOf(size.height, 42.dp.toPx()).coerceAtLeast(1f),
        )
        onDrawBehind { drawRect(reflection) }
    }
}
