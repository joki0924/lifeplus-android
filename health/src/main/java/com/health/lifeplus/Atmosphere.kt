package com.health.lifeplus

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.LifePlus
import com.health.lifeplus.core.designsystem.LpPreset
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

@Immutable
internal data class Atmosphere(val page: Page, val accent: Color, val haze: HazeState) {
    val moonlit get() = page == Page.Sleep
    val botanical get() = page == Page.Insights
    val scene get() = when (page) {
        Page.Today, Page.Statistics -> Scenic.Sunset
        Page.Insights -> Scenic.Insights
        Page.Sleep -> Scenic.Sleep
        else -> null
    }
}

internal val LocalAtmosphere = staticCompositionLocalOf<Atmosphere?> { null }

@Composable
internal fun SunsetBackground(modifier: Modifier = Modifier) {
    val atmosphere = LocalAtmosphere.current
    if (atmosphere == null) {
        Box(modifier.background(LifePlus.colors.palette.canvas))
        return
    }
    val scene = atmosphere.scene
    val colors = when (atmosphere.page) {
        Page.Sleep -> listOf(Color(0xFF101830), Color(0xFF222955), Color(0xFF282044), Color(0xFF121425))
        Page.Insights -> listOf(Color(0xFF4E4230), Color(0xFF4B3928), Color(0xFF292C25), Color(0xFF161D1A))
        Page.Today -> listOf(Color(0xFF59413F), Color(0xFF4D293E), Color(0xFF432B2E), Color(0xFF20171F))
        Page.Statistics -> listOf(Color(0xFF54423E), Color(0xFF462D48), Color(0xFF3D2934), Color(0xFF211820))
        else -> listOf(Color(0xFF322C43), Color(0xFF3B2B40), Color(0xFF362630), Color(0xFF201924))
    }
    val glow = when (atmosphere.page) {
        Page.Sleep -> Color(0xFF7C83E2)
        Page.Insights -> Color(0xFFC48C46)
        else -> atmosphere.accent
    }
    val lowerGlow = when (atmosphere.page) {
        Page.Sleep -> Color(0xFF8A59CF)
        Page.Insights -> Color(0xFF86954C)
        else -> Color(0xFF9E513E)
    }
    Box(modifier.drawWithCache {
        val base = Brush.verticalGradient(0f to colors[0], .30f to colors[1], .68f to colors[2], 1f to colors[3])
        val upper = Brush.radialGradient(
            listOf(glow.copy(alpha = if (scene == null) .36f else .42f), glow.copy(alpha = .14f), Color.Transparent),
            Offset(size.width * if (atmosphere.page == Page.Today) .78f else .64f, size.height * .20f),
            size.height * .39f,
        )
        val lower = Brush.radialGradient(
            listOf(lowerGlow.copy(alpha = .30f), lowerGlow.copy(alpha = .09f), Color.Transparent),
            Offset(size.width * .12f, size.height * .65f), size.height * .49f,
        )
        onDrawBehind {
            drawRect(base)
            drawRect(lower)
            drawRect(upper)
        }
    }) {
        if (scene != null) {
            val height = when (atmosphere.page) {
                Page.Today -> 269.dp
                Page.Statistics -> 226.dp
                Page.Insights -> 260.dp
                else -> 296.dp
            }
            Image(
                painterResource(scene.drawable), null,
                Modifier.fillMaxWidth().height(height)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(0f to Color.White.copy(alpha = .64f), .26f to Color.White,
                                .51f to Color.White.copy(alpha = .88f), 1f to Color.Transparent),
                            blendMode = BlendMode.DstIn,
                        )
                    }.graphicsLayer { if (atmosphere.moonlit) scaleX = -1f },
                contentScale = ContentScale.Crop,
            )
            Box(Modifier.fillMaxWidth().height(106.dp).background(Brush.verticalGradient(
                listOf(Color(0xB018152A), Color(0x441A1524), Color.Transparent),
            )))
        }
    }
}

@Composable
internal fun Modifier.frostedGlass(shape: Shape, bright: Boolean = false): Modifier {
    val colors = LifePlus.colors
    val atmosphere = LocalAtmosphere.current
    if (atmosphere == null) {
        return clip(shape).background(colors.palette.raised).border(if (colors.high) 2.dp else 1.dp, colors.outline, shape)
    }
    val base = when {
        atmosphere.moonlit -> Color(0xFF302B55)
        atmosphere.botanical -> Color(0xFF3E3E32)
        else -> Color(0xFF49303E)
    }
    val reflection = when {
        atmosphere.moonlit -> Color(0xFF9689D1)
        atmosphere.botanical -> Color(0xFFC3A76B)
        else -> atmosphere.accent
    }
    val sheen = when {
        atmosphere.moonlit -> Color(0xFF8375B2)
        atmosphere.botanical -> Color(0xFF9A8055)
        else -> Color(0xFF8C6479)
    }
    val fill = Brush.verticalGradient(
        0f to sheen.copy(alpha = if (bright) .39f else .28f),
        .25f to base.copy(alpha = .50f),
        1f to base.copy(alpha = .69f),
    )
    val rim = Brush.verticalGradient(
        0f to Color.White.copy(alpha = .54f),
        .20f to reflection.copy(alpha = .48f),
        .60f to reflection.copy(alpha = .24f),
        1f to reflection.copy(alpha = .39f),
    )
    return clip(shape)
        .hazeChild(atmosphere.haze, HazeStyle(
            backgroundColor = base,
            tint = HazeTint(Color.Transparent),
            fallbackTint = HazeTint(base.copy(alpha = .14f)),
            blurRadius = 15.dp,
            noiseFactor = .03f,
        ))
        .background(fill)
        .border(1.dp, rim, shape)
}

@Composable
internal fun atmosphereEnabled(): Boolean =
    LifePlus.colors.dark && !LifePlus.colors.high && LifePlus.appearance.presetId == LpPreset.Sunset
