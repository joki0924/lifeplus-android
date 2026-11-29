package com.health.lifeplus.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test

class LifePlusFoundationTest {
    @Test
    fun systemAndExplicitModesResolveIndependently() {
        val default = AppearancePreferences()
        assertEquals(Color(0xFFFBF3EA), resolveLifePlusColors(default, false).palette.canvas)
        assertEquals(Color(0xFF171318), resolveLifePlusColors(default, true).palette.canvas)
        assertFalse(resolveLifePlusColors(default.copy(mode = LpMode.Light), true).dark)
        assertTrue(resolveLifePlusColors(default.copy(mode = LpMode.Dark), false).dark)
    }

    @Test
    fun allPresetAndAccentPermutationsPreservePaletteAndPassContrast() {
        for (preset in LpPreset.entries) for (mode in listOf(LpMode.Light, LpMode.Dark)) {
            val appearance = AppearancePreferences(preset, mode)
            val base = resolveLifePlusColors(appearance, false)
            for (accent in listOf(null) + LpPreset.entries) {
                for (contrast in LpContrast.entries) {
                    val c = resolveLifePlusColors(appearance.copy(accentId = accent, contrast = contrast), false)
                    val reference = resolveLifePlusColors(appearance.copy(presetId = accent ?: preset), false)
                    assertEquals(reference.palette.action, c.palette.action)
                    assertEquals(reference.palette.actionPressed, c.palette.actionPressed)
                    assertEquals(base.palette.arcMid, c.palette.arcMid)
                    val minimum = if (contrast == LpContrast.High) 7f else 4.5f
                    for (surface in listOf(c.palette.raised, c.palette.canvas, c.palette.input, c.palette.tint)) {
                        assertContrast(c.text, surface, minimum)
                        assertContrast(c.muted, surface, minimum)
                        assertContrast(c.focus, surface, 3f)
                        assertContrast(c.outline, surface, 3f)
                    }
                    assertContrast(c.onAction, c.palette.action, 4.5f)
                    assertContrast(c.onAction, c.palette.actionPressed, 4.5f)
                    assertContrast(c.onStatusFill, c.status(LpTone.Danger).ink, 4.5f)
                    assertContrast(c.onStatusFill, c.dangerPressed, 4.5f)
                    LpTone.entries.forEach { tone ->
                        val status = c.status(tone)
                        assertContrast(status.ink, status.container, 4.5f)
                    }
                    LpMetric.entries.forEach { family ->
                        val metric = c.metric(family)
                        assertContrast(metric.ink, metric.container, 4.5f)
                        assertContrast(metric.ink, c.palette.raised, 3f)
                    }
                }
            }
        }
    }

    @Test
    fun compactMediumExpandedAndSeparatingPosturesUseSafeRegions() {
        assertEquals(LpPaneArrangement.Single, lifePlusPanePlan(360f, 800f, null, true).arrangement)
        assertEquals(LpPaneArrangement.Single, lifePlusPanePlan(700f, 800f, null, true).arrangement)
        assertEquals(LpPanePlan(LpPaneArrangement.SideBySide, 408f, 24f, 408f),
            lifePlusPanePlan(840f, 800f, null, true))
        assertEquals(LpPanePlan(LpPaneArrangement.SideBySide, 338f, 44f, 338f),
            lifePlusPanePlan(720f, 800f, LpHinge(350f, 370f, true), true))
        assertEquals(LpPanePlan(LpPaneArrangement.Stacked, 268f, 44f, 288f),
            lifePlusPanePlan(700f, 600f, LpHinge(280f, 300f, false), true))
        assertEquals(LpPanePlan(LpPaneArrangement.SecondRegion, 238f, 44f, 438f),
            lifePlusPanePlan(720f, 800f, LpHinge(250f, 270f, true), true))
        assertEquals(LpPaneArrangement.FirstRegion,
            lifePlusPanePlan(700f, 410f, LpHinge(245f, 255f, false), true).arrangement)
    }

    @Test
    fun progressDistinguishesZeroMissingAndInvalidAndClampsOnlyPlot() {
        assertEquals(0f, LpProgress.Fraction(0f, "0 recorded").fraction())
        assertNull(LpProgress.Missing("Unknown").fraction())
        assertNull(LpProgress.Fraction(Float.NaN, "Unknown").fraction())
        val over = LpProgress.Fraction(1.25f, "125%")
        assertEquals(1f, over.fraction())
        assertEquals("125%", over.label())
    }

    @Test
    fun chartPlotAndPointerShareTheSameInsetCoordinates() {
        assertEquals(4f, plotPosition(0f, 108f, 4f))
        assertEquals(29f, plotPosition(.25f, 108f, 4f))
        assertEquals(104f, plotPosition(1f, 108f, 4f))
        assertEquals(.25f, plotFraction(29f, 108f, 4f))
        assertEquals(0f, plotFraction(-1f, 108f, 4f))
        assertEquals(1f, plotFraction(108f, 108f, 4f))
        assertEquals(3f, plotPosition(1f, 6f, 4f))
        assertEquals(.5f, plotFraction(6f, 6f, 4f))
    }

    @Test
    fun widgetsUseLargestFittingGeometryOrSafeFallback() {
        assertEquals(LpWidgetSize.Large, lifePlusWidgetPlan(220f, 220f, LpWidgetSize.Large))
        assertEquals(LpWidgetSize.Medium, lifePlusWidgetPlan(219f, 220f, LpWidgetSize.Large))
        assertEquals(LpWidgetSize.Compact, lifePlusWidgetPlan(110f, 110f, LpWidgetSize.Medium))
        assertEquals(LpWidgetSize.Wide, lifePlusWidgetPlan(200f, 65f, LpWidgetSize.Large))
        assertNull(lifePlusWidgetPlan(95f, 95f, LpWidgetSize.Compact))
    }

    private fun assertContrast(first: Color, second: Color, minimum: Float) {
        val l1 = first.luminance()
        val l2 = second.luminance()
        val ratio = (maxOf(l1, l2) + .05f) / (minOf(l1, l2) + .05f)
        assertTrue("$first / $second is $ratio, expected at least $minimum", ratio >= minimum)
    }
}
