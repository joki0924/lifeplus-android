package com.health.lifeplus.catalog

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class CatalogTest {
    @get:Rule val compose = createAndroidComposeRule<CatalogActivity>()

    @Test
    fun catalogOpensTrackingAndAcceptsQuickLog() {
        compose.onNodeWithText("Tracking").performClick()
        compose.onNodeWithText("Dashboard cards and tiles").assertExists()
        compose.onNodeWithTag("catalog-components").performScrollToNode(
            hasContentDescription("Add 250 milliliters of water for today"),
        )
        compose.onNodeWithContentDescription("Add 250 milliliters of water for today").performClick()
        compose.onNodeWithText("Sample total updates in memory").assertExists()
    }
}

class DesignSystemSemanticsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rtlLargeTextKeepsTouchTargetsAndIndependentActions() {
        val selected = mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                LifePlusTheme(AppearancePreferences(mode = LpMode.Dark, textSize = LpTextSize.ExtraLarge, reduceMotion = true)) {
                    Column(Modifier.fillMaxSize()) {
                        LpIconButton(LpGlyph.Reminders, "Toggle reminder", { selected.value = !selected.value },
                            selected = selected.value)
                        LpButton("Save the current record", {}, enabled = false)
                        LpButton("Submit", {}, busyLabel = "Submitting record")
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Toggle reminder")
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).assertIsOff().performClick().assertIsOn()
        compose.onNodeWithText("Save the current record").assertIsNotEnabled()
        compose.onNodeWithText("Submit").assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Submitting record"))
    }

    @Test
    fun glassUsesColoredArtworkAndKeepsPrivateAndHighContrastPreviewsSolid() {
        assumeTrue(Build.VERSION.SDK_INT >= 26)
        compose.setContent {
            Column {
                LifePlusTheme(AppearancePreferences(mode = LpMode.Dark, reduceMotion = true)) {
                    Column {
                        LpDecoration(LpDecor.HeroGlass, Modifier.testTag("frost").size(128.dp, 80.dp)) { }
                        LpDecoration(LpDecor.HeroGlass, Modifier.testTag("private").size(128.dp, 80.dp),
                            privatePreview = true) { }
                    }
                }
                LifePlusTheme(AppearancePreferences(mode = LpMode.Dark, contrast = LpContrast.High)) {
                    LpDecoration(LpDecor.HeroGlass, Modifier.testTag("contrast").size(128.dp, 80.dp)) { }
                }
            }
        }
        fun pixel(tag: String): Color {
            val raster = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
            return raster[raster.width / 8, raster.height / 8]
        }
        val raised = resolveLifePlusColors(AppearancePreferences(mode = LpMode.Dark), true).palette.raised
        val highRaised = resolveLifePlusColors(
            AppearancePreferences(mode = LpMode.Dark, contrast = LpContrast.High), true,
        ).palette.raised
        assertNotEquals(raised, pixel("frost"))
        assertEquals(raised, pixel("private"))
        assertEquals(highRaised, pixel("contrast"))
    }

    @Test
    fun dirtyEditorCancelRequiresConfirmation() {
        val open = mutableStateOf(true)
        compose.setContent {
            LifePlusTheme(AppearancePreferences(reduceMotion = true)) {
                if (open.value) {
                    LpEditorScaffold("Edit example", "November 29", {}, { open.value = false }, dirty = true) { }
                }
            }
        }
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Discard changes?").assertExists()
        compose.onNodeWithText("Keep editing").performClick()
        compose.onNodeWithText("Edit example").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Discard changes", substring = false).performClick()
        compose.onNodeWithText("Edit example").assertDoesNotExist()
    }

    @Test
    fun redactionOmitsPrivateContentAndActions() {
        compose.setContent {
            LifePlusTheme(AppearancePreferences()) {
                Column {
                    LpMetricCard("Private metric name", LpValue.Redacted("Private entry"), LpMetric.Generic,
                        supportingText = "Private metric date", onOpen = LpAction("Open private metric", {}))
                    LpNotificationPreview(LpNotificationModel.Redacted("Private notification"))
                }
            }
        }
        compose.onNodeWithText("Private entry").assertExists()
        compose.onNodeWithText("Private notification").assertExists()
        compose.onNodeWithText("Private metric name").assertDoesNotExist()
        compose.onNodeWithText("Private metric date").assertDoesNotExist()
        compose.onNodeWithText("Open private metric").assertDoesNotExist()
    }
}
