package com.health.lifeplus.core.designsystem

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Switch
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

val LocalLpGloss = staticCompositionLocalOf { false }

enum class LpGlassFinish { Smoke, Amber, Honey, Color, Pearl }

private val sunset = Color(0xFFFFAD59)
private val shadow = Color(0xFF271B2B)
private val cream = Color(0xFFFFF3D8)

/** Draws outside the outline for the bloom and inside it for the glass and reflections. */
@Composable
fun Modifier.lpGloss(
    shape: Shape,
    finish: LpGlassFinish = LpGlassFinish.Smoke,
    accent: Color = sunset,
    glow: Float = 0f,
    enabled: Boolean = true,
    pressed: Boolean = false,
): Modifier {
    val colors = LifePlus.colors
    return drawWithCache {
        if (size.minDimension <= 0f) return@drawWithCache onDrawBehind { }
        val outline = shape.createOutline(size, layoutDirection, this)
        val w = size.width
        val h = size.height
        if (colors.high || !colors.dark) {
            val selected = finish != LpGlassFinish.Smoke
            val fill = when {
                !enabled -> colors.disabledBg
                pressed -> colors.palette.tint
                selected && finish == LpGlassFinish.Color && !colors.high -> accent
                selected -> colors.palette.tint
                else -> colors.palette.raised
            }
            return@drawWithCache onDrawBehind {
                drawOutline(outline, fill)
                drawOutline(outline, if (selected) colors.palette.action else colors.outline,
                    style = Stroke((if (colors.high) 2.dp else 1.dp).toPx()))
            }
        }

        val path = when (outline) {
            is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
            is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
            is Outline.Generic -> outline.path
        }
        val smoke = finish == LpGlassFinish.Smoke
        val tint = when (finish) {
            LpGlassFinish.Smoke -> Color(0xFF8F798A)
            LpGlassFinish.Honey -> Color(0xFFF7A950)
            LpGlassFinish.Pearl -> cream
            else -> accent
        }
        val top = lerp(tint, cream, if (smoke) .51f else .64f)
        val middle = when (finish) {
            LpGlassFinish.Honey, LpGlassFinish.Pearl -> lerp(tint, cream, .27f)
            else -> lerp(tint, shadow, if (smoke) .49f else .31f)
        }
        val bottom = if (finish == LpGlassFinish.Honey) lerp(tint, Color(0xFFBB652C), .14f)
            else lerp(tint, shadow, if (smoke) .75f else .57f)
        val face = Brush.verticalGradient(
            0f to top.copy(alpha = if (smoke) .63f else .95f),
            .29f to middle.copy(alpha = if (smoke) .66f else .96f),
            .68f to bottom.copy(alpha = if (smoke) .69f else .92f),
            1f to tint.copy(alpha = if (smoke) .47f else .91f),
        )
        val bottomLight = Brush.radialGradient(
            listOf(lerp(tint, cream, .47f).copy(alpha = if (smoke) .30f else .86f), Color.Transparent),
            center = Offset(w * .55f, h * .99f), radius = h * .49f,
        )
        val dome = Path().apply {
            moveTo(w * .14f, h * .35f)
            cubicTo(w * .30f, h * .028f, w * .70f, h * .028f, w * .86f, h * .35f)
            cubicTo(w * .68f, h * .20f, w * .32f, h * .20f, w * .14f, h * .35f)
            close()
        }
        val specular = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (smoke) .66f else .88f),
            .32f to Color.White.copy(alpha = .36f),
            1f to Color.Transparent,
            startY = h * .078f, endY = h * .37f,
        )
        val rim = Brush.verticalGradient(
            0f to cream.copy(alpha = .98f), .20f to top.copy(alpha = .91f),
            .53f to tint.copy(alpha = if (smoke) .58f else .74f),
            1f to lerp(tint, cream, .46f).copy(alpha = if (smoke) .76f else .96f),
        )
        val bounceArc = Path().apply {
            moveTo(w * .26f, h * .84f)
            quadraticTo(w * .50f, h * 1.015f, w * .74f, h * .84f)
        }
        val bloomCenter = Offset(w * .50f, h * .60f)
        val radius = maxOf(h, w * .57f)
        val power = if (enabled) glow.coerceIn(0f, 1f) else 0f
        val bloom = Brush.radialGradient(
            0f to accent.copy(alpha = power * .62f),
            .52f to accent.copy(alpha = power * .27f),
            1f to Color.Transparent,
            center = bloomCenter, radius = radius,
        )
        val dim = if (enabled) 1f else .51f
        onDrawBehind {
            if (power > 0f) drawCircle(bloom, radius, bloomCenter)
            drawOutline(outline, face, alpha = dim)
            clipPath(path) {
                drawRect(bottomLight, alpha = dim)
                drawPath(dome, specular, alpha = dim * if (pressed) .52f else 1f)
                drawPath(bounceArc, lerp(tint, cream, .59f),
                    alpha = dim * if (smoke) .28f else .68f,
                    style = Stroke(1.dp.toPx(), cap = StrokeCap.Round))
                if (pressed) drawRect(shadow.copy(alpha = .18f))
            }
            drawOutline(outline, rim, alpha = dim, style = Stroke(1.25.dp.toPx()))
        }
    }
}

@Composable
fun LpGlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (!LocalLpGloss.current || LifePlus.colors.high || !LifePlus.colors.dark) {
        Switch(checked, onCheckedChange, modifier, enabled = enabled)
        return
    }
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val click = if (onCheckedChange != null) {
        Modifier.toggleable(checked, interactions, ripple(bounded = false), enabled, Role.Switch, onCheckedChange)
    } else Modifier
    val motion = LifePlus.motion
    val thumb = animateDpAsState(if (checked) 10.dp else (-10).dp, motion.settle(), label = "Switch thumb")
    Box(modifier.size(52.dp, 48.dp).then(click), contentAlignment = Alignment.Center) {
        Crossfade(checked, Modifier.size(48.dp, 26.dp),
            animationSpec = motion.transition(motion.selection), label = "Switch glass") { on ->
            Box(Modifier.size(48.dp, 26.dp)
                .lpGloss(CircleShape, if (on) LpGlassFinish.Amber else LpGlassFinish.Smoke,
                    glow = if (on) .66f else 0f, enabled = enabled, pressed = pressed))
        }
        Box(Modifier.offset { IntOffset(thumb.value.roundToPx(), 0) }.size(20.dp)
            .lpGloss(CircleShape, LpGlassFinish.Pearl, enabled = enabled, pressed = pressed))
    }
}
