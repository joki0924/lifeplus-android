package com.health.lifeplus.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

sealed interface LpValue {
    data class Known(val text: String) : LpValue
    data class Partial(val text: String, val coverage: String) : LpValue
    data class Missing(val label: String) : LpValue
    data class Unavailable(val label: String) : LpValue
    data class Redacted(val label: String) : LpValue
}

sealed interface LpLoad {
    data object Ready : LpLoad
    data class Initial(val label: String) : LpLoad
    data class Refreshing(val label: String) : LpLoad
    data class Failed(val message: String, val retryLabel: String? = null) : LpLoad
}

sealed interface LpWrite {
    data object Idle : LpWrite
    data class Pending(val label: String, val count: Int = 1, val canQueue: Boolean = false) : LpWrite
    data class Confirmed(val label: String) : LpWrite
    data class Rejected(val message: String, val retryLabel: String? = null) : LpWrite
}

data class LpAction(val label: String, val onClick: () -> Unit, val enabled: Boolean = true)

enum class LpButtonVariant { Filled, Tonal, Outlined, Text, Destructive }
enum class LpIconVariant { Plain, Tonal, Outlined, Toggle }

enum class LpGlyph(private val data: String, private val mirror: Boolean = false) {
    Add("M12 5v14M5 12h14"), Remove("M5 12h14"),
    Calendar("M4 6h16v15H4zM4 10h16M8 4v4M16 4v4"),
    Time("M12 3a9 9 0 1 1 0 18a9 9 0 1 1 0-18M12 7v5l3 2"),
    ChevronStart("M15 5l-7 7l7 7", true), ChevronEnd("M9 5l7 7l-7 7", true),
    ChevronDown("M5 9l7 7l7-7"), Pencil("M4 16L16 4l4 4L8 20H4zM13 7l4 4"),
    Check("M5 12l4 4L19 6"), Warning("M12 3l10 18H2zM12 9v4M12 17h.01"),
    Info("M12 3a9 9 0 1 1 0 18a9 9 0 1 1 0-18M12 11v6M12 7h.01"),
    Lock("M6 10h12v11H6zM8 10V7a4 4 0 0 1 8 0v3"),
    Undo("M9 6l-5 5l5 5M4 11h10a5 5 0 0 1 5 5v2", true),
    Today("M3 17h18M6 14a6 6 0 0 1 12 0M12 3v2M4 6l2 2M20 6l-2 2"),
    Items("M9 6h11M9 12h11M9 18h11M3 6l1 1l2-2M3 12l1 1l2-2M3 18l1 1l2-2"),
    Analytics("M4 20h16M7 16v-5M12 16V5M17 16V8"),
    Reminders("M5 17h14l-2-3V9a5 5 0 0 0-10 0v5zM10 20h4"),
    Widgets("M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z"),
    Hydration("M12 3C9 8 6 11 6 15a6 6 0 0 0 12 0c0-4-3-7-6-12z"),
    Cup("M4 8h13v6a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5zM17 9h2a2 2 0 0 1 0 4h-2M8 5V3M13 5V3"),
    Milk("M7 4h9v4l3 3v9H5v-9l2-3zM7 8h9M5 12h14"),
    Bubbles("M8 11a4 4 0 1 1 0 8a4 4 0 0 1 0-8M16 4a3 3 0 1 1 0 6a3 3 0 0 1 0-6"),
    Juice("M6 5h12l-2 15H8zM7 11h10"),
    Meals("M10 5a7 7 0 1 0 7 7M19 4v16M16 4v5h6V4"),
    Movement("M7 12a2 3 0 1 1 0 6a2 3 0 1 1 0-6M16 7a2 3 0 1 1 0 6a2 3 0 1 1 0-6M7 9h.01M16 4h.01"),
    Sleep("M20 15A8 8 0 0 1 9 4a9 9 0 1 0 11 11z"),
    Phone("M7 4H4c0 9 7 16 16 16v-3l-5-3l-2 2a13 13 0 0 1-5-5l2-2z"),
    Screen("M3 4h18v13H3zM8 21h8M12 17v4"),
    Message("M4 5h16v12H9l-5 4zM8 9h8M8 13h6"),
    PersonalCare("M3 14h4l4-3l3 1l-1 2h3l4-2l1 2l-5 5H7l-4-2z"),
    Smoking("M3 13h15v4H3zM14 13v4M21 13v4M17 9c0-2 3-2 3-5"),
    Weather("M6 18h12a3 3 0 0 0 0-6h-1a5 5 0 0 0-10-1a4 4 0 0 0-1 7"),
    Sun("M12 7a5 5 0 1 1 0 10a5 5 0 0 1 0-10M12 2v2M12 20v2M2 12h2M20 12h2M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2"),
    Rain("M6 14H18a3 3 0 0 0 0-6h-2a5 5 0 0 0-9-1a4 4 0 0 0-1 7M9 17l-2 3M15 17l-2 3"),
    Diary("M6 4h13v16H6zM4 8h4M4 12h4M4 16h4M11 9h5"),
    Generic("M12 5a7 7 0 1 1 0 14a7 7 0 0 1 0-14"),
    Home("M3 11l9-8l9 8M5 10v10h14V10M10 20v-6h4v6"),
    Person("M12 3a4 4 0 1 1 0 8a4 4 0 1 1 0-8M4 21v-2a4 4 0 0 1 4-4h8a4 4 0 0 1 4 4v2z"),
    Sparkle("M12 2l2.6 7.4L22 12l-7.4 2.6L12 22l-2.6-7.4L2 12l7.4-2.6z"),
    Bulb("M9 18h6M10 22h4M9 16v-2c-4-2-5-7-2-10a7 7 0 0 1 10 0c3 3 2 8-2 10v2"),
    Sprout("M12 22v-8M12 16C4 16 2 11 2 6c7 0 11 3 10 10zM12 13c-1-7 3-11 10-11c0 7-4 11-10 11z"),
    Bed("M3 18v3M21 18v3M3 12h18v6H3zM5 12V5h14v7M6 9h5v3M13 9h5v3"),
    Dumbbell("M2 12h20M5 7v10M8 6v12M16 6v12M19 7v10"),
    Gamepad("M8 7h8c3 0 4 3 5 7s-1 5-3 4l-3-3H9l-3 3c-2 1-4 0-3-4s2-7 5-7zM6 11h5M8.5 8.5v5M16 11h.01M18 13h.01"),
    Star("M12 2l3 6.5l7 1l-5 5l1.2 7L12 18l-6.2 3.5l1.2-7l-5-5l7-1z"),
    More("M5 12h.01M12 12h.01M19 12h.01"),
    HeartPulse("M12 21S2 15 2 8a5 5 0 0 1 10-1a5 5 0 0 1 10 1c0 7-10 13-10 13zM3 12h5l2-4l3 8l2-4h6"),
    Settings("M12 8a4 4 0 1 1 0 8a4 4 0 1 1 0-8M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6L7 7M17 17l1.4 1.4M5.6 18.4L7 17M17 7l1.4-1.4"),
    Close("M6 6l12 12M18 6L6 18"), Reorder("M5 8h14M5 12h14M5 16h14");

    val vector: ImageVector by lazy {
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = mirror)
            .addPath(pathData = PathParser().parsePathString(data).toNodes(), stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            .build()
    }
}

internal fun LpMetric.glyph() = when (this) {
    LpMetric.Hydration -> LpGlyph.Hydration
    LpMetric.Meals -> LpGlyph.Meals
    LpMetric.Movement -> LpGlyph.Movement
    LpMetric.Sleep -> LpGlyph.Sleep
    LpMetric.Phone -> LpGlyph.Phone
    LpMetric.PersonalCare -> LpGlyph.PersonalCare
    LpMetric.Smoking -> LpGlyph.Smoking
    LpMetric.Generic -> LpGlyph.Generic
}

@Composable
fun LpIcon(icon: LpGlyph, modifier: Modifier = Modifier, description: String? = null, tint: Color = LocalContentColor.current) {
    Icon(icon.vector, description, modifier, tint)
}

@Composable
internal fun LpHeading(text: String, modifier: Modifier = Modifier, screen: Boolean = false) {
    Text(text, modifier.semantics { heading() }, style = if (screen) LifePlus.type.screenTitle else LifePlus.type.sectionTitle)
}

@Composable
internal fun LpSurface(
    modifier: Modifier = Modifier,
    shape: Shape = LpShapes.card,
    fill: Color = LifePlus.colors.palette.raised,
    border: BorderStroke? = null,
    elevated: Boolean = false,
    overlay: Boolean = false,
    sheen: Color? = null,
    content: @Composable () -> Unit,
) {
    val elevation = LifePlus.elevation
    val colors = LifePlus.colors
    val boundary = border ?: if (elevated) BorderStroke(
        colors.borderWidth, if (colors.high) colors.outline else colors.palette.outlineSoft,
    ) else null
    val decorated = modifier
        .then(if (elevated) Modifier.shadow(elevation.depth(overlay), shape, clip = false,
            ambientColor = elevation.ambient(overlay), spotColor = elevation.spot(overlay)) else Modifier)
        .clip(shape)
        .background(fill)
        .then(if (sheen != null) Modifier.lpSurfaceSheen(colors, sheen, strength = .65f) else Modifier)
        .then(if (boundary != null) Modifier.border(boundary, shape) else Modifier)
    CompositionLocalProvider(LocalLpSurface provides fill, LocalContentColor provides colors.text) {
        Box(decorated) { content() }
    }
}

@Composable
internal fun Modifier.lpFocus(interactions: MutableInteractionSource, shape: Shape = LpShapes.control): Modifier {
    val focused by interactions.collectIsFocusedAsState()
    val colors = LifePlus.colors
    val gap = 2.dp
    val width = colors.focusWidth
    val parent = LocalLpSurface.current.takeOrElseColor(colors.palette.canvas)
    val clearance = width + gap
    return this.then(
        Modifier
            .then(
                if (focused) Modifier
                    .border(width, colors.focus, shape)
                    .padding(width)
                    .border(gap, parent, shape)
                    .padding(gap)
                else Modifier.padding(clearance),
            ),
    )
}

private fun Color.takeOrElseColor(fallback: Color) = if (this == Color.Unspecified || alpha == 0f) fallback else this

@Composable
internal fun LpPending(label: String, modifier: Modifier = Modifier, showLabel: Boolean = true) {
    val motion = LifePlus.motion
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (motion.reduced) {
            LpIcon(LpGlyph.Time, Modifier.size(16.dp))
        } else {
            CircularProgressIndicator(Modifier.size(16.dp).clearAndSetSemantics { }, strokeWidth = 2.dp,
                color = LocalContentColor.current)
        }
        if (showLabel) Text(label, style = LifePlus.type.control)
    }
}

@Composable
fun LpButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: LpButtonVariant = LpButtonVariant.Filled,
    size: LpSize = LpSize.Standard,
    icon: LpGlyph? = null,
    enabled: Boolean = true,
    busyLabel: String? = null,
    actionLabel: String? = null,
    quickPreset: Boolean = false,
) {
    val c = LifePlus.colors
    val motion = LifePlus.motion
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val active = enabled && busyLabel == null
    val danger = c.status(LpTone.Danger).ink
    val base = when {
        !enabled -> c.disabledBg
        variant == LpButtonVariant.Filled -> c.palette.action
        variant == LpButtonVariant.Destructive -> danger
        variant == LpButtonVariant.Tonal -> c.palette.tint
        variant == LpButtonVariant.Outlined -> c.palette.raised
        else -> Color.Transparent
    }
    val ink = when {
        !enabled -> c.disabledFg
        variant == LpButtonVariant.Filled -> c.onAction
        variant == LpButtonVariant.Destructive -> c.onStatusFill
        variant == LpButtonVariant.Tonal -> c.text
        else -> c.palette.action
    }
    val target = when {
        !pressed || !active -> base
        variant == LpButtonVariant.Filled -> c.palette.actionPressed
        variant == LpButtonVariant.Destructive -> c.dangerPressed
        else -> base
    }
    val fill by animateColorAsState(target, motion.transition(if (pressed) 0 else motion.release), label = "Button fill")
    val layer by animateFloatAsState(
        if (active && pressed && target == base && variant !in listOf(LpButtonVariant.Filled, LpButtonVariant.Destructive)) c.pressAlpha else 0f,
        motion.transition(if (pressed) 0 else motion.release), label = "Press layer",
    )
    val scale by animateFloatAsState(
        if (quickPreset && pressed && active && !motion.reduced) .98f else 1f,
        motion.transition(if (pressed) motion.press else motion.release), label = "Quick preset",
    )
    val glossy = LocalLpGloss.current && c.dark && !c.high
    val finish = when (variant) {
        LpButtonVariant.Filled -> LpGlassFinish.Honey
        LpButtonVariant.Destructive -> LpGlassFinish.Amber
        else -> LpGlassFinish.Smoke
    }
    val surfaceInk = if (glossy && enabled && finish == LpGlassFinish.Honey) Color(0xFF342016) else ink
    val glassSurface = if (glossy) {
        Modifier.padding(horizontal = 2.dp, vertical = if (variant == LpButtonVariant.Text) 6.dp else 3.dp)
            .lpGloss(LpShapes.control, finish, accent = if (variant == LpButtonVariant.Destructive) danger else Color(0xFFFFAD59),
                glow = if (finish == LpGlassFinish.Honey) .48f else 0f, enabled = enabled, pressed = pressed)
    } else null
    val index = size.ordinal
    Box(
        modifier.lpFocus(interactions)
            .sizeIn(minWidth = 48.dp, minHeight = listOf(48, 52, 56)[index].dp)
            .clickable(interactions, indication = null, enabled = active, role = Role.Button, onClick = onClick)
            .semantics {
                actionLabel?.let { contentDescription = it }
                busyLabel?.let { stateDescription = it }
            },
        contentAlignment = Alignment.Center,
    ) {
        val originalSurface = Modifier.clip(LpShapes.control).background(fill)
            .then(if (active && variant != LpButtonVariant.Text && variant != LpButtonVariant.Destructive)
                Modifier.lpSurfaceSheen(c, c.palette.arcStart, strength = if (variant == LpButtonVariant.Filled) .38f else .72f)
            else Modifier)
            .drawBehind { drawRect(c.text.copy(alpha = layer)) }
            .then(if (variant == LpButtonVariant.Outlined || c.high && variant == LpButtonVariant.Tonal)
                Modifier.border(c.borderWidth, if (enabled || c.high) c.outline else c.palette.outlineSoft, LpShapes.control)
            else Modifier)
        Box(Modifier.matchParentSize().graphicsLayer { scaleX = scale; scaleY = scale }
            .then(glassSurface ?: originalSurface))
        CompositionLocalProvider(LocalContentColor provides surfaceInk) {
            Row(
                Modifier.padding(horizontal = listOf(12, 16, 20)[index].dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (busyLabel != null || icon != null) {
                    Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                        if (busyLabel != null) LpPending(busyLabel, showLabel = false)
                        else if (icon != null) LpIcon(icon, Modifier.size(20.dp))
                    }
                }
                Text(label, if (actionLabel != null) Modifier.clearAndSetSemantics { } else Modifier,
                    style = LifePlus.type.control)
            }
        }
    }
}

@Composable
fun LpIconButton(
    icon: LpGlyph,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: LpIconVariant = LpIconVariant.Plain,
    size: LpSize = LpSize.Standard,
    selected: Boolean? = null,
    enabled: Boolean = true,
    busyLabel: String? = null,
) {
    val c = LifePlus.colors
    val motion = LifePlus.motion
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val active = enabled && busyLabel == null
    val activation = if (selected != null) {
        Modifier.toggleable(selected, interactions, null, active, Role.Button) { onClick() }
    } else {
        Modifier.clickable(interactions, null, active, onClickLabel = actionLabel, role = Role.Button, onClick = onClick)
    }
    val fill by animateColorAsState(when {
        !enabled -> c.disabledBg
        variant == LpIconVariant.Tonal || selected == true -> c.palette.tint
        variant == LpIconVariant.Outlined -> c.palette.raised
        else -> Color.Transparent
    }, motion.transition(motion.selection), label = "Icon selection")
    val glossy = LocalLpGloss.current && c.dark && !c.high
    val pressAlpha by animateFloatAsState(if (active && pressed) c.pressAlpha else 0f,
        motion.transition(if (pressed) 0 else motion.release), label = "Icon press")
    Box(
        modifier.lpFocus(interactions, LpShapes.pill)
            .size(if (size == LpSize.Large) 56.dp else 48.dp)
            .semantics { contentDescription = actionLabel; busyLabel?.let { stateDescription = it } }
            .then(activation),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(listOf(32, 40, 48)[size.ordinal].dp).then(
                if (glossy) Modifier.lpGloss(LpShapes.pill, if (selected == true) LpGlassFinish.Amber else LpGlassFinish.Smoke,
                    glow = if (selected == true) .40f else 0f, enabled = enabled, pressed = pressed)
                else Modifier.clip(LpShapes.pill).background(fill)
                .then(if (active && (variant != LpIconVariant.Plain || selected == true))
                    Modifier.lpSurfaceSheen(c, c.palette.arcStart, strength = .62f) else Modifier)
                .drawBehind { drawRect(c.text.copy(alpha = pressAlpha)) }
                .then(if (variant == LpIconVariant.Outlined || c.high && selected == true)
                    Modifier.border(c.borderWidth, c.outline, LpShapes.pill) else Modifier)),
            contentAlignment = Alignment.Center,
        ) {
            val color = if (enabled) c.palette.action else c.disabledFg
            CompositionLocalProvider(LocalContentColor provides color) {
                if (busyLabel != null) LpPending(busyLabel, showLabel = false)
                else LpIcon(if (selected == true) LpGlyph.Check else icon, Modifier.size(if (size == LpSize.Compact) 20.dp else 24.dp))
            }
        }
    }
}
