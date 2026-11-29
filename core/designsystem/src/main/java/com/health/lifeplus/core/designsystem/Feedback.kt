@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.health.lifeplus.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

internal fun LpTone.glyph() = when (this) {
    LpTone.Neutral, LpTone.Info -> LpGlyph.Info
    LpTone.Danger, LpTone.Warning -> LpGlyph.Warning
    LpTone.Success -> LpGlyph.Check
}

@Composable
fun LpStatusBadge(
    label: String, modifier: Modifier = Modifier, tone: LpTone = LpTone.Neutral,
    size: LpSize = LpSize.Standard, icon: LpGlyph = tone.glyph(),
) {
    val pair = LifePlus.colors.status(tone)
    val compact = size == LpSize.Compact
    LpSurface(modifier, LpShapes.badge, pair.container,
        if (LifePlus.colors.high) BorderStroke(2.dp, pair.ink) else null) {
        Row(Modifier.heightIn(min = if (compact) 24.dp else 28.dp).padding(horizontal = 8.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            LpIcon(icon, Modifier.size(16.dp), tint = pair.ink)
            Text(label, color = pair.ink, style = if (compact) LifePlus.type.meta else LifePlus.type.control)
        }
    }
}

@Composable
fun LpFieldMessage(text: String, tone: LpTone, modifier: Modifier = Modifier) {
    val color = LifePlus.colors.status(tone).ink
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        LpIcon(tone.glyph(), Modifier.padding(top = 2.dp).size(16.dp), tint = color)
        Text(text, color = color, style = LifePlus.type.control)
    }
}

@Composable
fun LpBanner(
    message: String, tone: LpTone, modifier: Modifier = Modifier, actions: List<LpAction> = emptyList(),
    size: LpSize = LpSize.Standard,
) {
    if (size == LpSize.Compact && actions.isEmpty()) {
        LpFieldMessage(message, tone, modifier)
        return
    }
    val c = LifePlus.colors
    val pair = c.status(tone)
    LpSurface(modifier, LpShapes.control, pair.container, BorderStroke(c.borderWidth, pair.ink)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                LpIcon(tone.glyph(), Modifier.size(20.dp), tint = pair.ink)
                Text(message, style = LifePlus.type.body)
            }
            LpActionRow(actions.take(2))
        }
    }
}

@Composable
internal fun LpActionRow(actions: List<LpAction>, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        actions.forEach { LpButton(it.label, it.onClick, enabled = it.enabled, variant = LpButtonVariant.Text) }
    }
}

data class LpSnackbarMessage(val id: String, val text: String, val actionLabel: String? = null, val persistent: Boolean = false)

@Composable
fun LpSnackbarHost(
    messages: List<LpSnackbarMessage>, onAction: (String) -> Unit, onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = messages.firstOrNull() ?: return
    val accessibility = LocalAccessibilityManager.current
    val dismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(message.id, message.persistent, accessibility) {
        if (!message.persistent) {
            val timeout = if (message.actionLabel == null) 4_000L else 8_000L
            delay(accessibility?.calculateRecommendedTimeoutMillis(timeout, containsText = true,
                containsControls = message.actionLabel != null) ?: timeout)
            dismiss(message.id)
        }
    }
    LpSurface(modifier.widthIn(max = 560.dp).padding(12.dp)
        .semantics { liveRegion = LiveRegionMode.Polite }, shape = LpShapes.control, elevated = true) {
        FlowRow(Modifier.heightIn(min = 48.dp).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(message.text)
            message.actionLabel?.let { LpButton(it, { onAction(message.id) }, variant = LpButtonVariant.Text) }
        }
    }
}

enum class LpStateCase(val icon: LpGlyph) {
    Empty(LpGlyph.Diary), Filtered(LpGlyph.Items), Zero(LpGlyph.Info), Missing(LpGlyph.Info),
    Partial(LpGlyph.Time), Stale(LpGlyph.Time), Unavailable(LpGlyph.Info), Denied(LpGlyph.Lock),
    Revoked(LpGlyph.Lock), Error(LpGlyph.Warning), Locked(LpGlyph.Lock), Redacted(LpGlyph.Lock),
    Success(LpGlyph.Check), Loading(LpGlyph.Time),
}
enum class LpSkeletonLayout { List, Tile }

@Composable
fun LpContentState(
    case: LpStateCase, title: String, modifier: Modifier = Modifier, body: String? = null,
    icon: LpGlyph = case.icon, actions: List<LpAction> = emptyList(), size: LpSize = LpSize.Standard,
) {
    val c = LifePlus.colors
    val pair = c.status(when (case) {
        LpStateCase.Error -> LpTone.Danger
        LpStateCase.Success -> LpTone.Success
        LpStateCase.Partial, LpStateCase.Stale -> LpTone.Warning
        else -> LpTone.Neutral
    })
    val hideDetails = case == LpStateCase.Redacted || case == LpStateCase.Locked
    LpSurface(modifier.widthIn(max = 480.dp), shape = if (size == LpSize.Compact) LpShapes.control else LpShapes.card) {
        Column(Modifier.heightIn(min = if (size == LpSize.Compact) 48.dp else 144.dp)
            .padding(if (size == LpSize.Large) 24.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (size == LpSize.Compact) 8.dp else 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (case == LpStateCase.Loading) LpPending(title, showLabel = false)
                else LpIcon(icon, Modifier.size(listOf(16, 32, 48)[size.ordinal].dp), tint = pair.ink)
                LpHeading(title)
            }
            if (!hideDetails) body?.let { Text(it) }
            LpActionRow(actions.take(2))
        }
    }
}

@Composable
fun LpSkeleton(layout: LpSkeletonLayout, loadingLabel: String, modifier: Modifier = Modifier) {
    val c = LifePlus.colors
    Column(modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(loadingLabel, style = LifePlus.type.control)
        Column(Modifier.clearAndSetSemantics { }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(if (layout == LpSkeletonLayout.List) 3 else 1) {
                Column(Modifier.fillMaxWidth().background(c.skeletonBase, LpShapes.tile).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth(.64f).height(14.dp).background(c.skeletonInset, LpShapes.badge))
                    Box(Modifier.fillMaxWidth(.4f).height(20.dp).background(c.skeletonInset, LpShapes.badge))
                }
            }
        }
    }
}

@Composable
internal fun LpLoadMessage(state: LpLoad, onRetry: (() -> Unit)? = null) {
    when (state) {
        is LpLoad.Refreshing -> LpPending(state.label)
        is LpLoad.Failed -> LpBanner(state.message, LpTone.Danger, actions =
            if (state.retryLabel != null && onRetry != null) listOf(LpAction(state.retryLabel, onRetry)) else emptyList())
        else -> Unit
    }
}

@Composable
internal fun LpWriteMessage(state: LpWrite, onRetry: (() -> Unit)? = null) {
    when (state) {
        is LpWrite.Pending -> LpPending(if (state.count > 1) "${state.label} (${state.count})" else state.label)
        is LpWrite.Rejected -> LpBanner(state.message, LpTone.Danger, actions =
            if (state.retryLabel != null && onRetry != null) listOf(LpAction(state.retryLabel, onRetry)) else emptyList())
        is LpWrite.Confirmed -> LpStatusBadge(state.label, tone = LpTone.Success)
        LpWrite.Idle -> Unit
    }
}

enum class LpDialogVariant { Informative, Discard, Rationale, Correction, Destructive }
enum class LpSheetPresentation { Adaptive, Bottom, FullHeight }

@Composable
fun LpDialog(
    title: String, confirmLabel: String, onConfirm: () -> Unit, onCancel: () -> Unit,
    modifier: Modifier = Modifier, variant: LpDialogVariant = LpDialogVariant.Informative,
    size: LpSize = LpSize.Standard, cancelLabel: String? = "Cancel", confirmEnabled: Boolean = true,
    writeState: LpWrite = LpWrite.Idle, error: String? = null, blockDismiss: Boolean = false,
    body: @Composable () -> Unit,
) {
    val busy = (writeState as? LpWrite.Pending)?.label
    val destructive = variant == LpDialogVariant.Destructive
    val target = remember { FocusRequester() }
    Dialog(onDismissRequest = { if (!blockDismiss) onCancel() },
        properties = DialogProperties(dismissOnBackPress = !blockDismiss, dismissOnClickOutside = !blockDismiss,
            usePlatformDefaultWidth = false)) {
        LpSurface(modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .wrapContentWidth().widthIn(max = listOf(320, 400, 560)[size.ordinal].dp).fillMaxWidth()
            .semantics { paneTitle = title }, elevated = true, overlay = true) {
            Column(Modifier.padding(if (size == LpSize.Compact) 16.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LpHeading(title, if (destructive && cancelLabel != null) Modifier else Modifier.focusRequester(target).focusable())
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    body()
                    error?.let { LpFieldMessage(it, LpTone.Danger) }
                    if (writeState is LpWrite.Rejected) LpWriteMessage(writeState)
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cancelLabel?.let {
                        LpButton(it, onCancel, if (destructive && !blockDismiss) Modifier.focusRequester(target) else Modifier,
                            variant = LpButtonVariant.Text, enabled = !blockDismiss)
                    }
                    LpButton(confirmLabel, onConfirm, variant = if (destructive) LpButtonVariant.Destructive else LpButtonVariant.Filled,
                        enabled = confirmEnabled, busyLabel = busy)
                }
            }
        }
        LaunchedEffect(target) { if (!destructive || cancelLabel == null || !blockDismiss) target.requestFocus() }
    }
}

@Composable
fun LpSheet(
    title: String, onRequestClose: () -> Unit, actions: List<LpAction>,
    modifier: Modifier = Modifier, dateLabel: String? = null,
    presentation: LpSheetPresentation = LpSheetPresentation.Adaptive, dirty: Boolean = false,
    writeState: LpWrite = LpWrite.Idle, blockDismiss: Boolean = false,
    closeLabel: String = "Close", cancelActionLabel: String? = null, discardTitle: String = "Discard changes?",
    discardLabel: String = "Discard changes", keepEditingLabel: String = "Keep editing",
    content: @Composable () -> Unit,
) {
    val configuration = LocalConfiguration.current
    val c = LifePlus.colors
    val keyboard = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)
    val full = presentation == LpSheetPresentation.FullHeight ||
        presentation == LpSheetPresentation.Adaptive && (configuration.screenHeightDp < 520 || keyboard > 0)
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val request = {
        if (!blockDismiss) {
            if (dirty) confirmDiscard = true else onRequestClose()
        }
    }
    val editor: @Composable ColumnScope.() -> Unit = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LpHeading(title, Modifier.weight(1f), screen = true)
            LpIconButton(LpGlyph.Close, closeLabel, request, enabled = !blockDismiss)
        }
        dateLabel?.let { Text(it, style = LifePlus.type.control) }
        Column(Modifier.fillMaxWidth().weight(1f, fill = full).verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            content()
            if (writeState is LpWrite.Rejected) LpWriteMessage(writeState)
        }
        HorizontalDivider(color = c.palette.outlineSoft)
        FlowRow(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            cancelActionLabel?.let { LpButton(it, request, variant = LpButtonVariant.Text, enabled = !blockDismiss) }
            actions.forEachIndexed { index, action ->
                LpButton(action.label, action.onClick, enabled = action.enabled,
                    busyLabel = if (index == actions.lastIndex) (writeState as? LpWrite.Pending)?.label else null,
                    variant = if (index == actions.lastIndex) LpButtonVariant.Filled else LpButtonVariant.Text)
            }
        }
    }
    if (full) {
        Dialog(request, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false,
            dismissOnClickOutside = false, dismissOnBackPress = !blockDismiss)) {
            Surface(modifier.fillMaxSize(), color = c.palette.raised) {
                Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal = 16.dp)
                    .semantics { paneTitle = title }, content = editor)
            }
        }
    } else {
        val latestBlocked by rememberUpdatedState(blockDismiss)
        val latestDirty by rememberUpdatedState(dirty)
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = {
            if (it == SheetValue.Hidden && latestDirty && !latestBlocked) confirmDiscard = true
            it != SheetValue.Hidden || (!latestBlocked && !latestDirty)
        })
        ModalBottomSheet(onDismissRequest = request, modifier = modifier, sheetState = sheet,
            sheetMaxWidth = 640.dp, shape = LpShapes.sheet, containerColor = c.palette.raised, scrimColor = c.scrim,
            dragHandle = { Box(Modifier.padding(top = 8.dp, bottom = 8.dp).size(32.dp, 4.dp)
                .background(c.outline, LpShapes.pill)) }) {
            Column(Modifier.padding(horizontal = 20.dp).semantics { paneTitle = title }, content = editor)
        }
    }
    if (confirmDiscard) {
        LpDialog(discardTitle, discardLabel, { confirmDiscard = false; onRequestClose() }, { confirmDiscard = false },
            variant = LpDialogVariant.Destructive, cancelLabel = keepEditingLabel) { }
    }
}

@Composable
fun LpEditorScaffold(
    title: String, effectiveDate: String, onSave: () -> Unit, onCancel: () -> Unit,
    modifier: Modifier = Modifier, dirty: Boolean = false, writeState: LpWrite = LpWrite.Idle,
    summaryErrors: List<String> = emptyList(), saveLabel: String = "Save", cancelLabel: String = "Cancel",
    content: @Composable () -> Unit,
) {
    LpSheet(title, onCancel, listOf(LpAction(saveLabel, onSave)), modifier,
        dateLabel = effectiveDate, presentation = LpSheetPresentation.FullHeight, dirty = dirty,
        writeState = writeState, closeLabel = cancelLabel, cancelActionLabel = cancelLabel) {
        summaryErrors.forEach { LpFieldMessage(it, LpTone.Danger) }
        content()
    }
}
