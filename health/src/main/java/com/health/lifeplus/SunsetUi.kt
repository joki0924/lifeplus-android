package com.health.lifeplus

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*

internal val Gold = Color(0xFFFFC078)
internal val Orange = Color(0xFFF9A04F)
internal val Lime = Color(0xFFD4ED9C)
internal val Aqua = Color(0xFFACF0D9)
internal val DarkInk = Color(0xFF39241E)

internal enum class Scenic(@DrawableRes val drawable: Int) {
    Sunset(R.drawable.bg_sunset_header), Sleep(R.drawable.bg_sleep_moonlit), Insights(R.drawable.bg_insights_sprout),
}

@Composable
internal fun scenicText() = if (LifePlus.colors.dark && !LifePlus.colors.high) Color(0xFFFFF7F2) else LifePlus.colors.text

@Composable
internal fun accentInk(color: Color = Gold) = if (LifePlus.colors.dark && !LifePlus.colors.high) color else LifePlus.colors.palette.action

@Composable
internal fun scenicMuted() = if (LifePlus.colors.dark && !LifePlus.colors.high) Color(0xFFEEDCD5) else LifePlus.colors.muted

@Composable
internal fun GlassSurface(
    modifier: Modifier = Modifier,
    bright: Boolean = false,
    padding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.then(if (LifePlus.colors.high) Modifier else Modifier.shadow(3.dp, shape))
            .frostedGlass(shape, bright).padding(padding),
        content = content,
    )
}

@Composable
internal fun ScreenHeader(
    title: String, subtitle: String? = null, icon: LpGlyph? = null,
    tint: Color = accentInk(), back: (() -> Unit)? = null,
    actionIcon: LpGlyph? = null, actionLabel: String = "",
    enabled: Boolean = true, onAction: () -> Unit = {},
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically) {
        if (back != null) {
            GlassIcon(LpGlyph.ChevronStart, "Back", back, plain = true)
        } else if (icon != null) {
            ArtworkIcon(icon, Modifier.size(if (icon == LpGlyph.Sprout) 48.dp else 38.dp), tint)
            Spacer(Modifier.width(11.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.semantics { heading() }, color = scenicText(),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            subtitle?.let { Text(it, style = LifePlus.type.meta, color = scenicMuted()) }
        }
        if (actionIcon != null) GlassIcon(actionIcon, actionLabel, onAction, hot = actionIcon == LpGlyph.Check, enabled = enabled)
    }
}

@Composable
internal fun GlassIcon(
    icon: LpGlyph, label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    hot: Boolean = false, plain: Boolean = false, enabled: Boolean = true, size: Int = 33,
) {
    val colors = LifePlus.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val finish = if (hot) LpGlassFinish.Amber else LpGlassFinish.Smoke
    val motion = LifePlus.motion
    val restingGlow = when { size >= 46 -> .89f; hot -> .57f; plain -> 0f; else -> .16f }
    val glow by animateFloatAsState(
        if (pressed && !motion.reduced) (restingGlow + .21f).coerceAtMost(1f) else restingGlow,
        motion.transition(if (pressed) motion.press else motion.highlight), label = "Press bloom",
    )
    val faceSize = if (plain) minOf(size, 28) else size
    Box(
        modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(source, ripple(bounded = false), enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(faceSize.dp).pressScale(pressed, .94f).lpGloss(CircleShape, finish, accent = Orange,
                glow = glow,
                enabled = enabled, pressed = pressed),
            contentAlignment = Alignment.Center,
        ) {
            LpIcon(icon, Modifier.size(if (size >= 46) 27.dp else 19.dp),
                tint = if (enabled) scenicText() else colors.disabledFg)
        }
    }
}

@Composable
internal fun CounterBadge(counter: Counter, modifier: Modifier = Modifier, size: Int = 42) {
    val colors = LifePlus.colors
    val image = counter.icon.artwork()
    if (!colors.high && image != null) {
        Image(painterResource(image), null, modifier.size(size.dp))
        return
    }
    val color = if (colors.high) colors.palette.action else counterColors[counter.color]
    val high = colors.high
    val warmText = Color(0xFFFFF6EF)
    val shade = lerp(color, Color(0xFF241F29), .63f)
    Box(
        modifier.size(size.dp).then(if (high) Modifier else Modifier.shadow(4.dp, CircleShape, spotColor = color))
            .clip(CircleShape)
            .background(if (high) Brush.linearGradient(listOf(colors.palette.raised, colors.palette.raised)) else
                Brush.linearGradient(listOf(lerp(color, Color.White, .23f), lerp(color, shade, .45f), shade)))
            .border(1.dp, color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        LpIcon(counter.icon, Modifier.size((size * .56f).toInt().dp), tint = if (high) colors.text else warmText)
    }
}

@Composable
internal fun SunsetTabs(values: List<String>, index: Int, select: (Int) -> Unit) {
    val c = LifePlus.colors
    val shape = RoundedCornerShape(50)
    BoxWithConstraints(
        Modifier.fillMaxWidth().frostedGlass(shape)
            .background(if (c.dark && !c.high) Color(0x55201724) else Color.Transparent, shape)
            .padding(horizontal = 3.dp).selectableGroup(),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.movingIndicator(maxWidth, index, values.size).align(Alignment.CenterStart).height(42.dp).padding(horizontal = 1.dp)
            .lpGloss(shape, LpGlassFinish.Honey, glow = .67f))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            values.forEachIndexed { position, label ->
                val active = index == position
                val source = remember { MutableInteractionSource() }
                val pressed by source.collectIsPressedAsState()
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp)
                        .selectable(active, source, ripple(bounded = false), role = Role.Tab) { select(position) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, Modifier.pressScale(pressed).padding(horizontal = 4.dp, vertical = 6.dp),
                        style = LifePlus.type.meta, color = if (active && c.dark && !c.high) DarkInk else scenicText(),
                        textAlign = TextAlign.Center, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
internal fun GlassTextButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val c = LifePlus.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val ink = if (enabled) c.palette.action else c.disabledFg
    Row(
        Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp)
            .clickable(source, ripple(bounded = false), enabled, role = Role.Button, onClick = onClick).pressScale(pressed)
            .padding(vertical = 5.dp, horizontal = 2.dp)
            .lpGloss(RoundedCornerShape(50), pressed = pressed, enabled = enabled)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides ink) {
            content()
        }
    }
}

@Composable
internal fun SectionLabel(title: String, icon: LpGlyph, modifier: Modifier = Modifier) {
    Row(modifier.semantics { heading() }, horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        ArtworkIcon(icon, Modifier.size(if (icon == LpGlyph.Sparkle) 22.dp else 17.dp), accentInk())
        Text(title, color = scenicText(), style = LifePlus.type.control, fontWeight = FontWeight.SemiBold)
    }
}

@DrawableRes
private fun LpGlyph.artwork(): Int? = when (this) {
    LpGlyph.Hydration -> R.drawable.ic_habit_water
    LpGlyph.Cup -> R.drawable.ic_habit_coffee
    LpGlyph.Smoking -> R.drawable.ic_habit_cigarettes
    LpGlyph.Movement -> R.drawable.ic_habit_steps
    LpGlyph.Sleep -> R.drawable.ic_habit_sleep
    LpGlyph.Diary -> R.drawable.ic_habit_reading
    LpGlyph.HeartPulse -> R.drawable.ic_health_score_heart
    LpGlyph.Sprout -> R.drawable.ic_brand_sprout
    LpGlyph.Sparkle -> R.drawable.ic_insights_sparkle
    else -> null
}

@Composable
internal fun ArtworkIcon(icon: LpGlyph, modifier: Modifier, tint: Color = accentInk()) {
    val image = icon.artwork()
    if (image != null && !LifePlus.colors.high) {
        Image(painterResource(image), null, modifier)
    } else {
        LpIcon(icon, modifier, tint = tint)
    }
}
