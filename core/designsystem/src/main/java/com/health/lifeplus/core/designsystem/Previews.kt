@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.health.lifeplus.core.designsystem

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

@Composable
fun LpThemePreview(
    draft: AppearancePreferences, applied: AppearancePreferences, onChange: (AppearancePreferences) -> Unit,
    onApply: () -> Unit, onCancel: () -> Unit, onReset: () -> Unit, modifier: Modifier = Modifier,
    availablePresets: List<LpPreset> = LpPreset.entries,
    presetLabel: (LpPreset) -> String = { it.name }, modeLabel: (LpMode) -> String = { it.name },
    applyLabel: String = "Apply", cancelLabel: String = "Cancel", resetLabel: String = "Reset",
    appliedLabel: String = "Applied", selectedLabel: String = "Selected",
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LpMode.entries.forEach { mode ->
                LpChoiceChip(modeLabel(mode), mode == draft.mode, { onChange(draft.copy(mode = mode)) })
            }
        }
        availablePresets.forEach { preset ->
            key(preset) {
                LpSurface(Modifier.fillMaxWidth(), elevated = true) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LpChoiceChip(presetLabel(preset), preset == draft.presetId, { onChange(draft.copy(presetId = preset)) })
                            if (preset == applied.presetId) LpStatusBadge(appliedLabel)
                            if (preset == draft.presetId) LpStatusBadge(selectedLabel, icon = LpGlyph.Check)
                        }
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val dual = maxWidth >= 320.dp && LocalDensity.current.fontScale <= 1.4f
                            val previewTheme = draft.copy(presetId = preset)
                            var mode by rememberSaveable { mutableStateOf(LpMode.Light) }
                            if (dual) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LpThemeSample(previewTheme.copy(mode = LpMode.Light), modeLabel(LpMode.Light), Modifier.weight(1f))
                                    LpThemeSample(previewTheme.copy(mode = LpMode.Dark), modeLabel(LpMode.Dark), Modifier.weight(1f))
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LpTabs(listOf(LpTab("light", modeLabel(LpMode.Light)), LpTab("dark", modeLabel(LpMode.Dark))),
                                        if (mode == LpMode.Light) "light" else "dark",
                                        { mode = if (it == "light") LpMode.Light else LpMode.Dark })
                                    LpThemeSample(previewTheme.copy(mode = mode), modeLabel(mode), Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LpButton(cancelLabel, onCancel, variant = LpButtonVariant.Text)
            LpButton(resetLabel, onReset, variant = LpButtonVariant.Outlined)
            LpButton(applyLabel, onApply)
        }
    }
}

@Composable
private fun LpThemeSample(appearance: AppearancePreferences, label: String, modifier: Modifier) {
    val motion = LifePlus.motion
    Crossfade(appearance, modifier, animationSpec = motion.transition(motion.preview), label = "Palette preview") { sample ->
        LifePlusTheme(sample) {
            val p = LifePlus.colors.palette
            Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(label, Modifier.semantics { heading() }, style = LifePlus.type.control)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(p.canvas, p.raised, p.input, p.tint, p.action).forEach { color ->
                        Box(Modifier.size(24.dp).background(color, LpShapes.badge))
                    }
                }
                Text("750 mL", style = LifePlus.type.metricValue)
                LpLinearProgress("Water", LpProgress.Fraction(.75f, "75%"), size = LpSize.Compact)
                LpStatusBadge("Manual", size = LpSize.Compact)
            }
        }
    }
}

enum class LpWidgetSize(val width: Int, val height: Int) {
    Compact(96, 96), Wide(192, 64), Medium(200, 128), Large(220, 220),
}

data class LpWidgetItem(val id: String, val label: String, val actionLabel: String? = null)
sealed interface LpWidgetModel {
    data class Visible(val items: List<LpWidgetItem>, val date: String? = null) : LpWidgetModel
    data object Redacted : LpWidgetModel
}

fun lifePlusWidgetPlan(width: Float, height: Float, requested: LpWidgetSize): LpWidgetSize? {
    val order = when (requested) {
        LpWidgetSize.Large -> listOf(LpWidgetSize.Large, LpWidgetSize.Medium, LpWidgetSize.Compact, LpWidgetSize.Wide)
        LpWidgetSize.Medium -> listOf(LpWidgetSize.Medium, LpWidgetSize.Compact, LpWidgetSize.Wide)
        LpWidgetSize.Wide -> listOf(LpWidgetSize.Wide, LpWidgetSize.Compact)
        LpWidgetSize.Compact -> listOf(LpWidgetSize.Compact, LpWidgetSize.Wide)
    }
    return order.firstOrNull { width >= it.width && height >= it.height }
}

@Composable
fun LpWidgetPreview(
    size: LpWidgetSize, model: LpWidgetModel, onOpen: () -> Unit, modifier: Modifier = Modifier,
    tinted: Boolean = false, openLabel: String = "Open LifePlus", onAction: ((String) -> Unit)? = null,
) {
    val c = LifePlus.colors
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val width = minOf(maxWidth, size.width.dp)
        val height = minOf(maxHeight, size.height.dp)
        val fit = lifePlusWidgetPlan(width.value, height.value, size)
        val visible = model as? LpWidgetModel.Visible
        val font = density.fontScale * LifePlus.appearance.textSize.multiplier
        val maxRows = when (fit) {
            LpWidgetSize.Large -> if (font <= 1.1f) 3 else 2
            LpWidgetSize.Medium -> if (font <= 1.1f) 2 else 1
            LpWidgetSize.Wide, LpWidgetSize.Compact -> 1
            null -> 0
        }
        if (fit == null || visible == null || visible.items.isEmpty() || font > 1.4f) {
            LpButton(openLabel, onOpen, variant = LpButtonVariant.Outlined, size = LpSize.Compact)
        } else {
            LpSurface(Modifier.size(width, height), if (fit == LpWidgetSize.Large) LpShapes.card else LpShapes.control,
                if (tinted) c.palette.tint else c.palette.raised, elevated = true) {
                Column(Modifier.fillMaxSize().padding(if (fit == LpWidgetSize.Large) 12.dp else 8.dp),
                    verticalArrangement = Arrangement.spacedBy(if (fit == LpWidgetSize.Wide) 0.dp else 4.dp)) {
                    if (fit == LpWidgetSize.Large || fit == LpWidgetSize.Medium && visible.items.size < 2) {
                        visible.date?.let { Text(it, style = LifePlus.type.meta) }
                    }
                    visible.items.take(maxRows).forEach { item ->
                        key(item.id) {
                            val canLog = item.actionLabel != null && onAction != null
                            val action: @Composable () -> Unit = {
                                IconButton(
                                    { if (canLog) onAction?.invoke(item.id) else onOpen() },
                                    Modifier.size(48.dp),
                                ) {
                                    LpIcon(if (canLog) LpGlyph.Add else LpGlyph.Widgets, Modifier.size(20.dp),
                                        description = if (canLog) item.actionLabel else openLabel, tint = c.palette.action)
                                }
                            }
                            if (fit == LpWidgetSize.Compact) {
                                val measure = androidx.compose.ui.text.rememberTextMeasurer()
                                val labelFits = measure.measure(item.label, LifePlus.type.control).size.width <=
                                    with(density) { (width - 16.dp).roundToPx() }
                                if (labelFits) {
                                    Text(item.label, style = LifePlus.type.control)
                                    action()
                                } else {
                                    IconButton(onOpen, Modifier.size(48.dp)) {
                                        LpIcon(LpGlyph.Widgets, description = openLabel, tint = c.palette.action)
                                    }
                                }
                            } else {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(item.label, Modifier.weight(1f), style = LifePlus.type.control)
                                    action()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LpReorderRow(
    label: String, position: Int, count: Int, modifier: Modifier = Modifier,
    onMoveUp: (() -> Unit)? = null, onMoveDown: (() -> Unit)? = null,
    upLabel: String = "Move up", downLabel: String = "Move down", positionLabel: String = "$position of $count",
) {
    LpSurface(modifier.fillMaxWidth(), shape = LpShapes.control, elevated = true) {
        FlowRow(Modifier.heightIn(min = 56.dp).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LpIcon(LpGlyph.Reorder, Modifier.size(24.dp))
            Column {
                Text(label, style = LifePlus.type.control)
                Text(positionLabel, style = LifePlus.type.meta)
            }
            if (onMoveUp != null && position > 1) LpButton(upLabel, onMoveUp, variant = LpButtonVariant.Text, size = LpSize.Compact)
            if (onMoveDown != null && position < count) LpButton(downLabel, onMoveDown, variant = LpButtonVariant.Text, size = LpSize.Compact)
        }
    }
}
