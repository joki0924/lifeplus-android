@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.health.lifeplus.catalog

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*

@Composable
internal fun SheetDemo() {
    var presentation by rememberSaveable { mutableStateOf<LpSheetPresentation?>(null) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LpButton("Open sample sheet", { presentation = LpSheetPresentation.Adaptive })
        LpButton("Open full-height editor", { presentation = LpSheetPresentation.FullHeight }, variant = LpButtonVariant.Outlined)
    }
    presentation?.let { style ->
        var content by rememberSaveable { mutableStateOf("") }
        LpSheet("Quick add", { presentation = null }, listOf(LpAction("Apply sample", { presentation = null })),
            dateLabel = "November 29", presentation = style, dirty = content.isNotEmpty()) {
            LpTextField(content, "Private draft", { content = it }, Modifier.fillMaxWidth(),
                variant = LpFieldVariant.Notes, supportingText = "Sample text is kept while the editor is open")
        }
    }
}

@Composable
internal fun DialogDemo() {
    var variant by rememberSaveable { mutableStateOf<LpDialogVariant?>(null) }
    var applied by rememberSaveable { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LpDialogVariant.entries.forEach {
            LpButton(it.name, { variant = it }, variant = LpButtonVariant.Outlined, size = LpSize.Compact)
        }
    }
    if (applied) Text("Sample confirmed", style = LifePlus.type.control)
    variant?.let { current ->
        val title = when (current) {
            LpDialogVariant.Informative -> "About this sample"
            LpDialogVariant.Discard -> "Discard sample changes?"
            LpDialogVariant.Rationale -> "Allow notification previews?"
            LpDialogVariant.Correction -> "Replace sample total?"
            LpDialogVariant.Destructive -> "Delete sample entry?"
        }
        LpDialog(title, if (current == LpDialogVariant.Destructive) "Delete sample entry" else "Confirm sample",
            { applied = true; variant = null }, { variant = null }, variant = current) {
            Text("This action applies to the catalog’s fictional example.")
        }
    }
}

@Composable
internal fun StatusDemo() {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LpStatusBadge("Manual", size = LpSize.Compact)
        LpStatusBadge("Scheduled", tone = LpTone.Info)
        LpStatusBadge("Partial", tone = LpTone.Warning)
        LpStatusBadge("Verified", tone = LpTone.Success)
        LpStatusBadge("Failed", tone = LpTone.Danger)
        LpStatusBadge("Private", icon = LpGlyph.Lock)
    }
    LpNotificationPreview(LpNotificationModel.Visible("Water reminder", "Time for your afternoon water break.",
        "Planned", "4:00 PM", LpAction("Preview snooze", {})))
    LpNotificationPreview(LpNotificationModel.Redacted("Private notification"), size = LpSize.Compact)
}

@Composable
internal fun FeedbackDemo() {
    var nextId by rememberSaveable { mutableIntStateOf(1) }
    var messages by remember { mutableStateOf(emptyList<LpSnackbarMessage>()) }
    var failed by rememberSaveable { mutableStateOf(true) }
    LpButton("Queue sample Undo", {
        messages = messages + LpSnackbarMessage((nextId++).toString(), "Water added · 250 mL", "Undo")
    }, variant = LpButtonVariant.Outlined)
    LpSnackbarHost(messages, { id ->
        messages = messages.filterNot { it.id == id } + LpSnackbarMessage((nextId++).toString(), "Sample edit undone")
    }, { id -> messages = messages.filterNot { it.id == id } })
    if (failed) LpBanner("Could not refresh the sample", LpTone.Danger,
        actions = listOf(LpAction("Retry", { failed = false })))
    else LpBanner("Sample refreshed", LpTone.Success)
    LpFieldMessage("Enter a quantity larger than zero", LpTone.Danger)
}

@Composable
internal fun ContentDemo() {
    var case by rememberSaveable { mutableStateOf(LpStateCase.Empty) }
    LpTabs(LpStateCase.entries.map { LpTab(it.name, it.name) }, case.name, { case = LpStateCase.valueOf(it) })
    val label = when (case) {
        LpStateCase.Empty -> "No entries for November 29"
        LpStateCase.Filtered -> "No matching entries"
        LpStateCase.Zero -> "0 recorded"
        LpStateCase.Missing -> "No entry"
        LpStateCase.Partial -> "Partial"
        LpStateCase.Stale -> "Last updated at 9:10 AM"
        LpStateCase.Unavailable -> "Unavailable"
        LpStateCase.Denied -> "Permission denied"
        LpStateCase.Revoked -> "Access revoked"
        LpStateCase.Error -> "The sample could not load"
        LpStateCase.Locked -> "LifePlus locked"
        LpStateCase.Redacted -> "Private entry"
        LpStateCase.Success -> "Sample saved"
        LpStateCase.Loading -> "Loading sample"
    }
    if (case == LpStateCase.Loading) LpSkeleton(LpSkeletonLayout.List, label, Modifier.fillMaxWidth())
    else LpContentState(case, label, body = when (case) {
        LpStateCase.Zero -> "Manually verified"
        LpStateCase.Partial -> "Six of eight hours observed"
        LpStateCase.Unavailable -> "Manual entry is available"
        else -> null
    }, actions = when (case) {
        LpStateCase.Filtered -> listOf(LpAction("Clear filters", { case = LpStateCase.Empty }))
        LpStateCase.Error, LpStateCase.Stale -> listOf(LpAction("Retry", { case = LpStateCase.Success }))
        else -> emptyList()
    })
}

@Composable
internal fun WidgetDemo() {
    var size by rememberSaveable { mutableStateOf(LpWidgetSize.Medium) }
    var hidden by rememberSaveable { mutableStateOf(false) }
    var tinted by rememberSaveable { mutableStateOf(false) }
    var count by rememberSaveable { mutableIntStateOf(0) }
    var waterFirst by rememberSaveable { mutableStateOf(true) }
    LpTabs(LpWidgetSize.entries.map { LpTab(it.name, it.name) }, size.name, { size = LpWidgetSize.valueOf(it) })
    LpSwitchRow("Redact widget", hidden, { hidden = it })
    LpSwitchRow("Tinted widget", tinted, { tinted = it })
    val sample = listOf(LpWidgetItem("water", "Water · ${750 + count * 250} mL", "Add 250 milliliters of water"),
        LpWidgetItem("steps", "Steps · 2,500"))
    val items = if (waterFirst) sample else sample.reversed()
    LpWidgetPreview(size, if (hidden) LpWidgetModel.Redacted else LpWidgetModel.Visible(items, "November 29"),
        onOpen = {}, tinted = tinted, onAction = { count++ })
    items.forEachIndexed { index, item ->
        key(item.id) {
            LpReorderRow(item.label.substringBefore(" ·"), index + 1, items.size,
                onMoveUp = { waterFirst = !waterFirst }, onMoveDown = { waterFirst = !waterFirst })
        }
    }
}

@Composable
internal fun ThemeDemo(applied: AppearancePreferences, onApply: (AppearancePreferences) -> Unit) {
    var preset by rememberSaveable(applied.presetId) { mutableStateOf(applied.presetId) }
    var mode by rememberSaveable(applied.mode) { mutableStateOf(applied.mode) }
    val draft = applied.copy(presetId = preset, mode = mode)
    LpThemePreview(draft, applied, { preset = it.presetId; mode = it.mode }, { onApply(draft) },
        { preset = applied.presetId; mode = applied.mode }, { preset = LpPreset.Sunset; mode = LpMode.System })
}
