package com.health.lifeplus.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class LpPreset { Sunset, Twilight, Forest, Ocean, Aurora }
enum class LpMode { System, Light, Dark }
enum class LpContrast { Standard, High }
enum class LpTextSize(val multiplier: Float) { System(1f), Large(1.1f), ExtraLarge(1.2f) }
enum class LpSize { Compact, Standard, Large }
enum class LpTone { Neutral, Danger, Success, Warning, Info }
enum class LpMetric { Hydration, Meals, Movement, Sleep, Phone, PersonalCare, Smoking, Generic }

@Immutable
data class AppearancePreferences(
    val presetId: LpPreset = LpPreset.Sunset,
    val mode: LpMode = LpMode.System,
    val accentId: LpPreset? = null,
    val contrast: LpContrast = LpContrast.Standard,
    val textSize: LpTextSize = LpTextSize.System,
    val reduceMotion: Boolean = false,
    val hapticsEnabled: Boolean = false,
    val milestoneEffectsEnabled: Boolean = false,
)

@Immutable
data class LpPalette(
    val canvas: Color, val raised: Color, val input: Color, val tint: Color,
    val outlineSoft: Color, val action: Color, val actionPressed: Color,
    val arcStart: Color, val arcMid: Color, val arcEnd: Color,
)

private fun palette(preset: LpPreset, dark: Boolean) = when (preset) {
    LpPreset.Sunset -> if (dark) {
        LpPalette(Color(0xFF171318), Color(0xFF282027), Color(0xFF302731), Color(0xFF413039), Color(0xFF594650), Color(0xFFFFC487), Color(0xFFF2AE69), Color(0xFFFFC487), Color(0xFFEE946E), Color(0xFFDA92B8))
    } else {
        LpPalette(Color(0xFFFBF3EA), Color(0xFFFFF9F3), Color(0xFFFFFDF9), Color(0xFFF7E5D8), Color(0xFFDCC9BC), Color(0xFF8E401C), Color(0xFF6F2E12), Color(0xFFCF741F), Color(0xFFB94E39), Color(0xFF87486A))
    }
    LpPreset.Twilight -> if (dark) {
        LpPalette(Color(0xFF171422), Color(0xFF262036), Color(0xFF2E2840), Color(0xFF3B3050), Color(0xFF514464), Color(0xFFD3B8FF), Color(0xFFC2A0F0), Color(0xFFECBEF3), Color(0xFFD3B8FF), Color(0xFFA697F4))
    } else {
        LpPalette(Color(0xFFF7F2FB), Color(0xFFFFFAFF), Color(0xFFFFFCFF), Color(0xFFEEE1F7), Color(0xFFD9C9E4), Color(0xFF68448D), Color(0xFF523373), Color(0xFF8960B3), Color(0xFF7752A6), Color(0xFF5A3B82))
    }
    LpPreset.Forest -> if (dark) {
        LpPalette(Color(0xFF101B17), Color(0xFF1D2C25), Color(0xFF24352D), Color(0xFF2D4035), Color(0xFF42564A), Color(0xFF9BDBB2), Color(0xFF83C99C), Color(0xFFD2DC8F), Color(0xFF9BDBB2), Color(0xFF70CDB1))
    } else {
        LpPalette(Color(0xFFF0F5ED), Color(0xFFFAFDF8), Color(0xFFFDFFFC), Color(0xFFE1EDE1), Color(0xFFC5D6C8), Color(0xFF346146), Color(0xFF254C34), Color(0xFF66803B), Color(0xFF4F7647), Color(0xFF2E664D))
    }
    LpPreset.Ocean -> if (dark) {
        LpPalette(Color(0xFF101A25), Color(0xFF1B2A39), Color(0xFF233244), Color(0xFF2A4051), Color(0xFF3E5364), Color(0xFF8BDBF4), Color(0xFF70C7E4), Color(0xFFA8D2FF), Color(0xFF8BDBF4), Color(0xFF8ED8CF))
    } else {
        LpPalette(Color(0xFFEDF6F8), Color(0xFFF8FCFF), Color(0xFFFCFEFF), Color(0xFFDDEEF4), Color(0xFFC0D4DC), Color(0xFF215E74), Color(0xFF164A5D), Color(0xFF347A97), Color(0xFF24768A), Color(0xFF39548A))
    }
    LpPreset.Aurora -> if (dark) {
        LpPalette(Color(0xFF111A20), Color(0xFF202933), Color(0xFF29333D), Color(0xFF2D423E), Color(0xFF40554F), Color(0xFFA3E6C9), Color(0xFF86D4B4), Color(0xFFA3E6C9), Color(0xFF92CFE8), Color(0xFFCFABF5))
    } else {
        LpPalette(Color(0xFFF2F8F5), Color(0xFFFBFFFD), Color(0xFFFDFFFE), Color(0xFFE0EFE9), Color(0xFFC6D8D0), Color(0xFF326655), Color(0xFF245043), Color(0xFF36806B), Color(0xFF447A73), Color(0xFF785795))
    }
}

@Immutable
data class LpColorPair(val ink: Color, val container: Color)

@Immutable
class LpColors internal constructor(val palette: LpPalette, val dark: Boolean, val high: Boolean) {
    val text = if (high) modeColor(0x101014, 0xFFFFFF) else modeColor(0x241C23, 0xF8F1F4)
    val muted = if (high) modeColor(0x35313A, 0xE5DBE8) else modeColor(0x5D4F59, 0xCDBFCB)
    val outline = if (high) modeColor(0x504957, 0xDFD3E1) else modeColor(0x81727D, 0xA694A3)
    val focus = if (high) modeColor(0x3A2164, 0xFFE080) else modeColor(0x554075, 0xF0D3FF)
    val onAction = modeColor(0xFFFFFF, 0x23191E)
    val onStatusFill = onAction
    val disabledBg = modeColor(0xE8E0E5, 0x3A303B)
    val disabledFg = modeColor(0x5D4F59, 0xCDBFCB)
    val scrim = modeColor(0x100C12, 0x09070B).copy(alpha = if (dark) .64f else .48f)
    val shadow = modeColor(0x251724, 0x000000)
    val track = palette.outlineSoft
    val axis = outline
    val skeletonBase = palette.tint
    val skeletonInset = palette.outlineSoft
    val dangerPressed = modeColor(0x822839, 0xF49CA9)
    val borderWidth = if (high) 2.dp else 1.dp
    val focusWidth = if (high) 3.dp else 2.dp
    val pressAlpha = if (dark) .12f else .08f
    val moonlitStart = modeColor(0xF1EEFF, 0x22213B)
    val moonlitEnd = modeColor(0xE4E6FB, 0x292943)
    val moonlitOutline = modeColor(0xC3BCE4, 0x655C86)

    private fun modeColor(light: Long, darkValue: Long) = Color(0xFF000000 or if (dark) darkValue else light)
    private fun pair(li: Long, lc: Long, di: Long, dc: Long) =
        LpColorPair(modeColor(li, di), if (high) palette.raised else modeColor(lc, dc))

    fun status(tone: LpTone): LpColorPair = when (tone) {
        LpTone.Neutral -> LpColorPair(muted, if (high) palette.raised else disabledBg)
        LpTone.Danger -> pair(0x9D3445, 0xFCE6E8, 0xFFB4BE, 0x4D2832)
        LpTone.Success -> pair(0x296245, 0xE3F3E9, 0x9CE0B0, 0x254638)
        LpTone.Warning -> pair(0x76500F, 0xFBEED4, 0xF3CF86, 0x493B23)
        LpTone.Info -> pair(0x215E74, 0xE2F1F7, 0xA4DEF5, 0x253E4E)
    }

    fun metric(family: LpMetric): LpColorPair = when (family) {
        LpMetric.Hydration -> pair(0x17645C, 0xDDF1EC, 0x8BE0D0, 0x243F3D)
        LpMetric.Meals -> pair(0x984A34, 0xF9E7E0, 0xF4AA91, 0x482F2D)
        LpMetric.Movement -> pair(0x326244, 0xE3F0E4, 0xA4D6A9, 0x293F31)
        LpMetric.Sleep -> pair(0x4D54A2, 0xEAEAFF, 0xC0C6FF, 0x333550)
        LpMetric.Phone -> pair(0x245F81, 0xE1EFF8, 0xA4D8F8, 0x293D52)
        LpMetric.PersonalCare -> pair(0x784A74, 0xF4E8F3, 0xE6BAE2, 0x443149)
        LpMetric.Smoking -> pair(0x884F38, 0xF6E8DF, 0xE6AD90, 0x47342E)
        LpMetric.Generic -> pair(0x5D4F59, 0xEFE8ED, 0xCDBFCB, 0x3D333F)
    }
}

fun resolveLifePlusColors(appearance: AppearancePreferences, systemDark: Boolean): LpColors {
    val dark = when (appearance.mode) {
        LpMode.System -> systemDark
        LpMode.Light -> false
        LpMode.Dark -> true
    }
    val base = palette(appearance.presetId, dark)
    val accent = appearance.accentId?.let { palette(it, dark) } ?: base
    var colors = base.copy(action = accent.action, actionPressed = accent.actionPressed)
    val high = appearance.contrast == LpContrast.High
    if (high) {
        val utility = if (dark) Color(0xFF101014) else Color.White
        colors = colors.copy(
            canvas = utility, raised = utility, input = utility,
            tint = if (dark) Color(0xFF27232D) else Color(0xFFF1EDF3),
            outlineSoft = if (dark) Color(0xFFDFD3E1) else Color(0xFF504957),
        )
    }
    return LpColors(colors, dark, high)
}

@Immutable
class LpType(private val factor: Float) {
    private fun style(size: Int, line: Int, weight: FontWeight, numeric: Boolean = false, tracking: Float = 0f) =
        TextStyle(fontFamily = FontFamily.SansSerif, fontSize = (size * factor).sp,
            lineHeight = (line * factor).sp, fontWeight = weight, letterSpacing = (tracking * factor).sp,
            fontFeatureSettings = if (numeric) "tnum" else null)

    val heroValue = style(44, 50, FontWeight.SemiBold, true)
    val screenTitle = style(28, 34, FontWeight.SemiBold)
    val sectionTitle = style(21, 27, FontWeight.SemiBold)
    val metricValue = style(24, 30, FontWeight.SemiBold, true)
    val body = style(16, 24, FontWeight.Normal)
    val control = style(14, 20, FontWeight.Medium)
    val axis = style(14, 20, FontWeight.Medium, true)
    val meta = style(12, 17, FontWeight.Normal, tracking = .15f)

    internal fun material() = Typography(
        displayLarge = heroValue, displayMedium = heroValue, displaySmall = heroValue,
        headlineLarge = screenTitle, headlineMedium = screenTitle, headlineSmall = screenTitle,
        titleLarge = sectionTitle, titleMedium = sectionTitle, titleSmall = sectionTitle,
        bodyLarge = body, bodyMedium = body, bodySmall = body,
        labelLarge = control, labelMedium = control, labelSmall = control,
    )
}

object LpSpace {
    val zero = 0.dp
    val tiny = 4.dp
    val small = 8.dp
    val compact = 12.dp
    val regular = 16.dp
    val roomy = 20.dp
    val section = 24.dp
    val group = 32.dp
    val large = 40.dp
    val target = 48.dp
    val readable = 720.dp
}

object LpShapes {
    val badge = RoundedCornerShape(8.dp)
    val control = RoundedCornerShape(12.dp)
    val tile = RoundedCornerShape(18.dp)
    val card = RoundedCornerShape(24.dp)
    val hero = RoundedCornerShape(30.dp)
    val sheet = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    val pill = RoundedCornerShape(50)
}

@Immutable
class LpElevation internal constructor(private val colors: LpColors) {
    fun depth(overlay: Boolean) = when {
        colors.high -> 0.dp
        overlay -> 8.dp
        else -> 2.dp
    }
    fun ambient(overlay: Boolean) = colors.shadow.copy(alpha = when {
        colors.dark && overlay -> .20f
        colors.dark -> .16f
        overlay -> .12f
        else -> .08f
    })
    fun spot(overlay: Boolean) = colors.shadow.copy(alpha = when {
        colors.dark && overlay -> .40f
        colors.dark -> .32f
        overlay -> .20f
        else -> .14f
    })
}

@Immutable
class LpMotion(val reduced: Boolean) {
    val standard = CubicBezierEasing(.2f, 0f, 0f, 1f)
    val enter = CubicBezierEasing(0f, 0f, .2f, 1f)
    val exit = CubicBezierEasing(.4f, 0f, 1f, 1f)
    val release = 120
    val press = 90
    val selection = 140
    val value = 160
    val arc = 280
    val expand = 160
    val preview = 200
    val sheetEnter = 260
    val sheetExit = 220
    val dialogEnter = 200
    val dialogExit = 160
    val routeEnter = 240
    val routeExit = 200
    val highlight = 300
    val milestone = 480
    val pending = 900
    val chart = 440
    val count = 420
    val stagger = 34
    val breathe = 2800

    fun <T> transition(duration: Int, delay: Int = 0) =
        if (reduced) snap<T>() else tween(duration, delayMillis = delay, easing = standard)

    fun <T> settle(stiffness: Float = Spring.StiffnessLow) =
        if (reduced) snap<T>() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness)
}

private val LocalColors = staticCompositionLocalOf { resolveLifePlusColors(AppearancePreferences(), false) }
private val LocalType = staticCompositionLocalOf { LpType(1f) }
private val LocalAppearance = staticCompositionLocalOf { AppearancePreferences() }
private val LocalMotion = staticCompositionLocalOf { LpMotion(false) }
private val LocalElevation = staticCompositionLocalOf { LpElevation(resolveLifePlusColors(AppearancePreferences(), false)) }
internal val LocalLpSurface = staticCompositionLocalOf { Color.Unspecified }

object LifePlus {
    val colors @Composable get() = LocalColors.current
    val type @Composable get() = LocalType.current
    val motion @Composable get() = LocalMotion.current
    val elevation @Composable get() = LocalElevation.current
    val appearance @Composable get() = LocalAppearance.current
    val space get() = LpSpace
    val shapes get() = LpShapes
}

@Composable
fun LifePlusTheme(
    appearance: AppearancePreferences,
    modifier: Modifier = Modifier,
    glossyControls: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val colors = remember(appearance.presetId, appearance.mode, appearance.accentId, appearance.contrast, systemDark) {
        resolveLifePlusColors(appearance, systemDark)
    }
    val p = colors.palette
    val danger = colors.status(LpTone.Danger)
    val type = remember(appearance.textSize) { LpType(appearance.textSize.multiplier) }
    val scheme = lightColorScheme(
        primary = p.action, onPrimary = colors.onAction, primaryContainer = p.tint, onPrimaryContainer = colors.text,
        secondary = p.action, onSecondary = colors.onAction, secondaryContainer = p.tint, onSecondaryContainer = colors.text,
        tertiary = p.action, onTertiary = colors.onAction, tertiaryContainer = p.tint, onTertiaryContainer = colors.text,
        background = p.canvas, onBackground = colors.text, surface = p.raised, onSurface = colors.text,
        surfaceVariant = p.raised, onSurfaceVariant = colors.muted, outline = colors.outline, outlineVariant = p.outlineSoft,
        inverseSurface = colors.text, inverseOnSurface = p.raised, inversePrimary = p.tint, surfaceTint = p.action,
        error = danger.ink, onError = colors.onStatusFill, errorContainer = danger.container, onErrorContainer = danger.ink,
        scrim = colors.scrim.copy(alpha = 1f), surfaceDim = p.canvas, surfaceBright = p.raised,
        surfaceContainerLowest = p.canvas, surfaceContainerLow = p.raised, surfaceContainer = p.raised,
        surfaceContainerHigh = p.input, surfaceContainerHighest = p.tint,
    )
    CompositionLocalProvider(
        LocalLpGloss provides glossyControls,
        LocalColors provides colors, LocalType provides type, LocalAppearance provides appearance,
        LocalMotion provides remember(appearance.reduceMotion) { LpMotion(appearance.reduceMotion) },
        LocalElevation provides remember(colors) { LpElevation(colors) },
        LocalLpSurface provides p.canvas,
    ) {
        MaterialTheme(
            colorScheme = scheme, typography = type.material(),
            shapes = Shapes(extraSmall = LpShapes.badge, small = LpShapes.badge,
                medium = LpShapes.control, large = LpShapes.card, extraLarge = LpShapes.hero),
        ) {
            androidx.compose.material3.Surface(modifier, color = p.canvas, contentColor = colors.text, content = content)
        }
    }
}
