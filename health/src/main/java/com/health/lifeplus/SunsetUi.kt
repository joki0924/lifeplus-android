package com.health.lifeplus

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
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
internal fun SunsetBackground(scene: Scenic?, modifier: Modifier = Modifier) {
    val c = LifePlus.colors
    if (c.high || !c.dark || LifePlus.appearance.presetId != LpPreset.Sunset) {
        Box(modifier.background(c.palette.canvas))
        return
    }
    val top = if (scene == Scenic.Sleep) Color(0xFF252943) else Color(0xFF353248)
    val body = Color(0xFF322527)
    val foot = Color(0xFF33251F)
    Box(modifier.background(Brush.verticalGradient(0f to top, .43f to body, .78f to Color(0xFF3A2C25), 1f to foot))) {
        if (scene != null) {
            val height = when (scene) {
                Scenic.Sunset -> 194.dp
                Scenic.Insights -> 184.dp
                Scenic.Sleep -> 212.dp
            }
            Box(Modifier.fillMaxWidth().height(height)) {
                Image(
                    painterResource(scene.drawable), null, Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = if (scene == Scenic.Sleep) Alignment.CenterStart else Alignment.Center,
                )
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    0f to top.copy(alpha = .89f),
                    .25f to top.copy(alpha = .42f),
                    .60f to Color(0x2023181D),
                    1f to body,
                )))
                if (scene == Scenic.Insights) {
                    Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                        listOf(Color(0x9A352A35), Color.Transparent),
                    )))
                }
            }
        }
    }
}

@Composable
internal fun GlassSurface(
    modifier: Modifier = Modifier,
    bright: Boolean = false,
    padding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LifePlus.colors
    val custom = c.dark && !c.high && LifePlus.appearance.presetId == LpPreset.Sunset
    val shape = RoundedCornerShape(20.dp)
    val fill = if (custom) Brush.linearGradient(
        if (bright) listOf(Color(0xFF6C4C42), Color(0xFF4B3C46), Color(0xFF4B3632))
        else listOf(Color(0xFF50434C), Color(0xFF44383A), Color(0xFF473831)),
    ) else Brush.verticalGradient(listOf(c.palette.raised, c.palette.raised))
    val border = if (custom) Brush.linearGradient(listOf(
        Color(0xFF997E79), Color(0xFF635354), Color(0xFF795F50),
    )) else Brush.verticalGradient(listOf(c.outline, c.outline))
    Column(
        modifier.then(if (c.high) Modifier else Modifier.shadow(3.dp, shape))
            .clip(shape).background(fill).border(if (c.high) 2.dp else 1.dp, border, shape)
            .padding(padding),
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
            LpIcon(icon, Modifier.size(if (icon == LpGlyph.Sprout) 42.dp else 34.dp), tint = tint)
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
    val styled = colors.dark && !colors.high
    val fill = when {
        !styled -> listOf(colors.palette.tint, colors.palette.raised)
        hot -> listOf(Color(0xFFFFBD82), Color(0xFFCA713E), Color(0xFF8F4D34))
        else -> listOf(Color(0xFF6A585C), Color(0xFF544146))
    }
    val rim = if (styled && hot) Color(0xFFFFC991) else if (styled) Color(0xFF9E7E75) else colors.outline
    Box(
        modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(size.dp).then(
                if (!plain) Modifier.then(if (hot && enabled && styled) Modifier.shadow(5.dp, CircleShape, spotColor = Orange) else Modifier)
                    .clip(CircleShape).background(Brush.linearGradient(fill)).border(1.dp, rim, CircleShape)
                else Modifier,
            ),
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
    Row(
        Modifier.fillMaxWidth().clip(shape).background(c.palette.raised)
            .border(1.dp, c.palette.outlineSoft, shape).selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        values.forEachIndexed { position, label ->
            val active = index == position
            val brush = if (active && c.dark && !c.high) Brush.verticalGradient(listOf(Color(0xFFFFD89E), Color(0xFFEFA35D)))
            else if (active) Brush.verticalGradient(listOf(c.palette.tint, c.palette.tint)) else null
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(shape)
                    .selectable(active, role = Role.Tab, onClick = { select(position) })
                    .then(if (brush != null) Modifier.background(brush) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    style = LifePlus.type.meta, color = if (active && c.dark && !c.high) DarkInk else scenicText(),
                    textAlign = TextAlign.Center, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

@Composable
internal fun SectionLabel(title: String, icon: LpGlyph, modifier: Modifier = Modifier) {
    Row(modifier.semantics { heading() }, horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        LpIcon(icon, Modifier.size(17.dp), tint = accentInk())
        Text(title, color = scenicText(), style = LifePlus.type.control, fontWeight = FontWeight.SemiBold)
    }
}
