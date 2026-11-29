@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.health.lifeplus.catalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import com.health.lifeplus.core.designsystem.*

class CatalogActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LifePlusCatalog(lifePlusSeparatingFold(), Modifier.fillMaxSize())
        }
    }
}

private val sections = listOf(
    LpTab("foundation", "Foundation"), LpTab("tracking", "Tracking"), LpTab("forms", "Forms"),
    LpTab("data", "Data"), LpTab("feedback", "Feedback"), LpTab("previews", "Previews"),
)

@Composable
internal fun LifePlusCatalog(hinge: FoldingFeature?, modifier: Modifier = Modifier) {
    var preset by rememberSaveable { mutableStateOf(LpPreset.Sunset) }
    var mode by rememberSaveable { mutableStateOf(LpMode.System) }
    var contrast by rememberSaveable { mutableStateOf(LpContrast.Standard) }
    var textSize by rememberSaveable { mutableStateOf(LpTextSize.System) }
    var accent by rememberSaveable { mutableStateOf<LpPreset?>(null) }
    var reducedMotion by rememberSaveable { mutableStateOf(false) }
    var active by rememberSaveable { mutableStateOf("foundation") }
    val appearance = AppearancePreferences(preset, mode, accent, contrast, textSize, reducedMotion)
    val changeAppearance: (AppearancePreferences) -> Unit = {
        preset = it.presetId
        mode = it.mode
        contrast = it.contrast
        textSize = it.textSize
        accent = it.accentId
        reducedMotion = it.reduceMotion
    }
    val stateHolder = rememberSaveableStateHolder()
    LifePlusTheme(appearance, modifier) {
        LpDecoration(LpDecor.CanvasGlow, Modifier.fillMaxSize()) {
            CatalogContent(appearance, changeAppearance, active, { active = it }, stateHolder, hinge)
        }
    }
}

@Composable
private fun CatalogContent(
    appearance: AppearancePreferences,
    changeAppearance: (AppearancePreferences) -> Unit,
    active: String,
    onSectionChange: (String) -> Unit,
    stateHolder: SaveableStateHolder,
    hinge: FoldingFeature?,
) {
    LpAdaptivePanes(hinge, Modifier.fillMaxSize().safeDrawingPadding().imePadding(), details = {
        if (active != "foundation") {
            LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { CatalogTitle("Appearance") }
                item {
                    AppearanceControls(appearance, changeAppearance)
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    CatalogTitle("Theme samples")
                    ThemeDemo(appearance, changeAppearance)
                }
            }
        }
    }) {
        Column(Modifier.fillMaxSize()) {
            LpAppBar("LifePlus UI Kit")
            LpTabs(sections, active, onSectionChange, Modifier.fillMaxWidth())
            HorizontalDivider(color = LifePlus.colors.palette.outlineSoft)
            stateHolder.SaveableStateProvider(active) {
                LazyColumn(Modifier.fillMaxWidth().weight(1f).testTag("catalog-components"), state = rememberLazyListState(),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    when (active) {
                        "foundation" -> {
                            item { CatalogGroup("Today preview") { HeroDemo(showNoGoals = false) } }
                            item { CatalogGroup("Appearance") { AppearanceControls(appearance, changeAppearance) } }
                            item { CatalogGroup("Buttons and icon buttons") { ButtonDemo() } }
                            item { CatalogGroup("Navigation, tabs and app bars") { NavigationDemo() } }
                            item { CatalogGroup("Type, surfaces and illustration") { TypeDemo() } }
                        }
                        "tracking" -> {
                            item { CatalogGroup("Dashboard cards and tiles") { CardDemo() } }
                            item { CatalogGroup("Daily progress hero") { HeroDemo() } }
                            item { CatalogGroup("Quick counter and event log") { QuickDemo() } }
                            item { CatalogGroup("Linear progress and coverage") { ProgressDemo() } }
                            item { CatalogGroup("Progress rings and goal context") { RingDemo() } }
                        }
                        "forms" -> {
                            item { CatalogGroup("Quantity selector and replacement") { QuantityDemo() } }
                            item { CatalogGroup("Date strip, date range and time zone") { DateDemo() } }
                            item { CatalogGroup("Text, numeric fields and form shell") { FieldDemo() } }
                            item { CatalogGroup("Menus, choices and switches") { ChoiceDemo() } }
                            item { CatalogGroup("Meal, session and typed-record composers") { ComposerDemo() } }
                        }
                        "data" -> {
                            item { CatalogGroup("Charts and accessible data table") { ChartDemo() } }
                            item { CatalogGroup("Timeline, date headings and event rows") { TimelineDemo() } }
                        }
                        "feedback" -> {
                            item { CatalogGroup("Bottom sheets and full-height editors") { SheetDemo() } }
                            item { CatalogGroup("Dialogs and confirmations") { DialogDemo() } }
                            item { CatalogGroup("Badges and notification previews") { StatusDemo() } }
                            item { CatalogGroup("Snackbars, banners and inline feedback") { FeedbackDemo() } }
                            item { CatalogGroup("Empty, loading and restricted content") { ContentDemo() } }
                        }
                        else -> {
                            item { CatalogGroup("Reminder and streak cards") { ReminderDemo() } }
                            item { CatalogGroup("Widget and reorder previews") { WidgetDemo() } }
                            item { CatalogGroup("Theme previews in light and dark") { ThemeDemo(appearance, changeAppearance) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CatalogTitle(title: String) {
    Text(title, Modifier.semantics { heading() }, style = LifePlus.type.sectionTitle)
}

@Composable
internal fun CatalogGroup(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CatalogTitle(title)
        content()
    }
}

@Composable
private fun AppearanceControls(appearance: AppearancePreferences, change: (AppearancePreferences) -> Unit) {
    var accents by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LpTabs(LpPreset.entries.map { LpTab(it.name, it.name) }, appearance.presetId.name,
            { change(appearance.copy(presetId = LpPreset.valueOf(it))) }, variant = LpTabVariant.Segmented)
        LpTabs(LpMode.entries.map { LpTab(it.name, it.name) }, appearance.mode.name,
            { change(appearance.copy(mode = LpMode.valueOf(it))) })
        LpSwitchRow("High contrast", appearance.contrast == LpContrast.High,
            { change(appearance.copy(contrast = if (it) LpContrast.High else LpContrast.Standard)) })
        LpSwitchRow("Reduce motion", appearance.reduceMotion, { change(appearance.copy(reduceMotion = it)) })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LpTextSize.entries.forEach { size ->
                LpChoiceChip(when (size) {
                    LpTextSize.System -> "System text size"
                    LpTextSize.Large -> "Large text"
                    LpTextSize.ExtraLarge -> "Extra large text"
                }, appearance.textSize == size, { change(appearance.copy(textSize = size)) })
            }
        }
        LpSelect("Accent", listOf(LpOption("default", "Preset default")) + LpPreset.entries.map { LpOption(it.name, it.name) },
            setOf(appearance.accentId?.name ?: "default"), accents, { accents = it },
            { change(appearance.copy(accentId = LpPreset.entries.firstOrNull { entry -> entry.name == it })) })
    }
}

@Composable
private fun TypeDemo() {
    LpDecoration(LpDecor.CanvasGlow, Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("75%", style = LifePlus.type.heroValue)
            Text("Today", style = LifePlus.type.screenTitle)
            Text("Daily progress", style = LifePlus.type.sectionTitle)
            Text("750 mL", style = LifePlus.type.metricValue)
            Text("Water consumed today", style = LifePlus.type.body)
            Text("Open goal", style = LifePlus.type.control)
            Text("Manual · 9:24 AM", style = LifePlus.type.meta)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LpGlyph.entries.forEach { LpIcon(it, Modifier.size(24.dp)) }
            }
        }
    }
}

@Composable
private fun NavigationDemo() {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val navigation = when {
            maxWidth >= 600.dp && density.fontScale <= 1.3f -> LpNavigationLayout.Rail
            maxWidth >= 370.dp && density.fontScale <= 1.15f -> LpNavigationLayout.Bottom
            else -> LpNavigationLayout.Overflow
        }
        var selected by rememberSaveable { mutableStateOf("today") }
        val destinations = listOf(
            LpDestination("today", "Today", LpGlyph.Today),
            LpDestination("items", "Items", LpGlyph.Items, "Manage Items"),
            LpDestination("data", "Analytics", LpGlyph.Analytics),
            LpDestination("remind", "Reminders", LpGlyph.Reminders, "Smart Reminders"),
            LpDestination("widgets", "Widgets", LpGlyph.Widgets, "Widget Designer"),
        )
        LpAppBar(destinations.first { it.id == selected }.spokenLabel, compactTitle = true)
        Column(Modifier.padding(top = 64.dp), horizontalAlignment = Alignment.Start) {
            LpPrimaryNavigation(destinations, selected, navigation, { selected = it })
        }
    }
}

@Preview(name = "All five palettes in light and dark", widthDp = 380)
@Composable
private fun AllThemesPreview() {
    // A width-bounded comparison includes all ten resolved combinations.
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LpPreset.entries.forEach { preset ->
            Row {
                listOf(LpMode.Light, LpMode.Dark).forEach { mode ->
                    LifePlusTheme(AppearancePreferences(preset, mode), Modifier.weight(1f)) {
                        Text("${preset.name} · ${mode.name}", Modifier.padding(8.dp), style = LifePlus.type.control)
                    }
                }
            }
        }
    }
}

@Preview(name = "Compact", widthDp = 360, heightDp = 780)
@Preview(name = "Expanded", widthDp = 900, heightDp = 680)
@Preview(name = "RTL large text", locale = "ar", fontScale = 1.8f, widthDp = 380, heightDp = 780)
@Composable
private fun CatalogPreview() {
    LifePlusCatalog(null, Modifier.fillMaxSize())
}

@Preview(name = "High contrast and reduced motion", widthDp = 400)
@Composable
private fun ContrastPreview() {
    LifePlusTheme(AppearancePreferences(mode = LpMode.Dark, contrast = LpContrast.High,
        textSize = LpTextSize.ExtraLarge, reduceMotion = true)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroDemo()
            ButtonDemo()
        }
    }
}
