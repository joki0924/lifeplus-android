@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.health.lifeplus.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

data class LpTimelineEntry(
    val id: String, val title: String, val time: String, val family: LpMetric = LpMetric.Generic,
    val source: String? = null, val status: String? = null, val preview: String? = null, val detail: String? = null,
)
data class LpTimelineGroup(val id: String, val heading: String, val entries: List<LpTimelineEntry>, val summary: String? = null)

@Composable
fun LpTimeline(
    groups: List<LpTimelineGroup>, expandedIds: Set<String>, onExpand: (String) -> Unit,
    modifier: Modifier = Modifier, selectionId: String? = null, loadState: LpLoad = LpLoad.Ready,
    onOpen: ((String) -> Unit)? = null, onRetry: (() -> Unit)? = null,
    emptyTitle: String = "No entries", openLabel: String = "Open entry",
) {
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(0.dp)) {
        if (loadState is LpLoad.Initial) {
            item { LpSkeleton(LpSkeletonLayout.List, loadState.label) }
        } else {
            item { LpLoadMessage(loadState, onRetry) }
            if (groups.isEmpty()) item { LpContentState(LpStateCase.Empty, emptyTitle) }
            groups.forEach { group ->
                item(key = "heading:${group.id}") {
                    Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LpHeading(group.heading)
                        group.summary?.let { Text(it, style = LifePlus.type.control) }
                    }
                }
                itemsIndexed(group.entries, key = { _, entry -> "entry:${group.id}:${entry.id}" }) { index, entry ->
                    LpTimelineRow(entry, entry.id in expandedIds, { onExpand(entry.id) },
                        selected = if (selectionId != null) selectionId == entry.id else null,
                        onOpen = onOpen?.let { LpAction("$openLabel · ${entry.title}", { it(entry.id) }) },
                        railBefore = index > 0, railAfter = index < group.entries.lastIndex)
                }
            }
        }
    }
}

@Composable
fun LpTimelineRow(
    entry: LpTimelineEntry, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier,
    selected: Boolean? = null, size: LpSize = LpSize.Standard, onOpen: LpAction? = null,
    railBefore: Boolean = true, railAfter: Boolean = true,
    expandLabel: String = "Show details", collapseLabel: String = "Hide details",
) {
    val c = LifePlus.colors
    val motion = LifePlus.motion
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val minHeight = listOf(56, 64, 72)[size.ordinal].dp
    Box(modifier.fillMaxWidth()) {
        Canvas(Modifier.matchParentSize().clearAndSetSemantics { }) {
            val x = if (rtl) this.size.width - 12.dp.toPx() else 12.dp.toPx()
            val y = minHeight.toPx() / 2
            if (railBefore) drawLine(c.palette.outlineSoft, Offset(x, 0f), Offset(x, y), 1.dp.toPx())
            if (railAfter) drawLine(c.palette.outlineSoft, Offset(x, y), Offset(x, this.size.height), 1.dp.toPx())
            drawCircle(c.palette.raised, 6.dp.toPx(), Offset(x, y))
            drawCircle(c.metric(entry.family).ink, 4.dp.toPx(), Offset(x, y))
        }
        LpSurface(Modifier.padding(start = 24.dp).fillMaxWidth(),
            shape = LpShapes.control, fill = if (selected == true) c.palette.tint else c.palette.raised) {
            Column(Modifier.fillMaxWidth().heightIn(min = minHeight).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.title, Modifier.weight(1f), style = LifePlus.type.control)
                    if (selected == true) LpIcon(LpGlyph.Check, Modifier.size(16.dp), tint = c.palette.action)
                }
                Text(entry.time, style = LifePlus.type.meta, color = c.muted)
                entry.preview?.let { Text(it, style = LifePlus.type.body) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.source?.let { LpStatusBadge(it, size = LpSize.Compact) }
                    entry.status?.let { LpStatusBadge(it, tone = LpTone.Warning, size = LpSize.Compact) }
                }
                if (entry.detail != null) {
                    LpButton(if (expanded) collapseLabel else expandLabel, onToggle,
                        Modifier.semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" },
                        variant = LpButtonVariant.Text)
                    AnimatedVisibility(expanded, enter = fadeIn(motion.transition(motion.expand)) +
                        expandVertically(motion.transition(motion.expand)),
                        exit = fadeOut(motion.transition(motion.expand)) + shrinkVertically(motion.transition(motion.expand))) {
                        Text(entry.detail)
                    }
                }
                onOpen?.let { LpButton(it.label, it.onClick, variant = LpButtonVariant.Text, enabled = it.enabled) }
            }
        }
    }
}

sealed interface LpField {
    val id: String
    val label: String
    val enabled: Boolean
    data class Text(override val id: String, override val label: String, val variant: LpFieldVariant = LpFieldVariant.SingleLine,
        override val enabled: Boolean = true) : LpField
    data class Number(override val id: String, override val label: String, val spec: LpNumericSpec = LpNumericSpec(),
        val unit: String? = null, override val enabled: Boolean = true) : LpField
    data class Choice(override val id: String, override val label: String, val options: List<LpOption>,
        override val enabled: Boolean = true) : LpField
    data class Toggle(override val id: String, override val label: String, override val enabled: Boolean = true) : LpField
    data class Anchor(override val id: String, override val label: String, val icon: LpGlyph,
        val onOpen: () -> Unit, override val enabled: Boolean = true) : LpField
}

sealed interface LpDraftValue {
    data class Text(val text: String) : LpDraftValue
    data class Option(val id: String) : LpDraftValue
    data class Toggle(val checked: Boolean) : LpDraftValue
}

@Composable
fun LpTypedForm(
    fields: List<LpField>, draft: Map<String, LpDraftValue>, errors: Map<String, String>,
    onFieldChange: (String, LpDraftValue) -> Unit, modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        fields.forEach { field ->
            key(field.id) {
                val value = draft[field.id]
                val error = errors[field.id]
                val text = (value as? LpDraftValue.Text)?.text.orEmpty()
                val enterText: (String) -> Unit = { onFieldChange(field.id, LpDraftValue.Text(it)) }
                when (field) {
                    is LpField.Text -> LpTextField(text, field.label, enterText, Modifier.fillMaxWidth(),
                        variant = field.variant, error = error, enabled = field.enabled)
                    is LpField.Number -> LpNumericField(text, field.label, field.spec, enterText, Modifier.fillMaxWidth(),
                        error = error, unitLabel = field.unit, enabled = field.enabled)
                    is LpField.Choice -> {
                        var expanded by rememberSaveable { mutableStateOf(false) }
                        LpSelect(field.label, field.options, setOfNotNull((value as? LpDraftValue.Option)?.id), expanded,
                            { expanded = it }, { onFieldChange(field.id, LpDraftValue.Option(it)) },
                            enabled = field.enabled, error = error)
                    }
                    is LpField.Toggle -> LpSwitchRow(field.label, (value as? LpDraftValue.Toggle)?.checked ?: false,
                        { onFieldChange(field.id, LpDraftValue.Toggle(it)) }, enabled = field.enabled, error = error)
                    is LpField.Anchor -> {
                        LpButton(if (text.isEmpty()) field.label else "${field.label} · $text", field.onOpen,
                            icon = field.icon, enabled = field.enabled, variant = LpButtonVariant.Outlined)
                        error?.let { LpFieldMessage(it, LpTone.Danger) }
                    }
                }
            }
        }
    }
}

data class LpMealLine(val id: String, val food: String, val quantity: String, val estimate: String? = null, val issue: String? = null)
data class LpMealDraft(val date: String, val lines: List<LpMealLine>, val editable: Boolean = true)
sealed interface LpMealEvent {
    data object AddLine : LpMealEvent
    data class EditLine(val id: String) : LpMealEvent
    data class RemoveLine(val id: String) : LpMealEvent
}

@Composable
fun LpMealComposer(
    draft: LpMealDraft, onEvent: (LpMealEvent) -> Unit, modifier: Modifier = Modifier,
    writeState: LpWrite = LpWrite.Idle, additionalFields: (@Composable () -> Unit)? = null,
    addLabel: String = "Add food", editLabel: String = "Edit", removeLabel: String = "Remove",
) {
    val active = draft.editable && writeState !is LpWrite.Pending
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(draft.date, style = LifePlus.type.control)
        draft.lines.forEach { entry ->
            key(entry.id) {
                LpSurface(Modifier.fillMaxWidth(), elevated = true) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LpHeading(entry.food)
                        Text(entry.quantity, style = LifePlus.type.metricValue)
                        entry.estimate?.let { Text(it, style = LifePlus.type.meta) }
                        entry.issue?.let { LpFieldMessage(it, LpTone.Danger) }
                        LpActionRow(listOf(
                            LpAction("$editLabel · ${entry.food}", { onEvent(LpMealEvent.EditLine(entry.id)) }, active),
                            LpAction("$removeLabel · ${entry.food}", { onEvent(LpMealEvent.RemoveLine(entry.id)) }, active),
                        ))
                    }
                }
            }
        }
        LpButton(addLabel, { onEvent(LpMealEvent.AddLine) }, icon = LpGlyph.Add, enabled = active)
        additionalFields?.invoke()
        LpWriteMessage(writeState)
    }
}

enum class LpSessionKind { Running, Retrospective, DurationOnly }
data class LpSessionDraft(
    val kind: LpSessionKind, val title: String, val timingPreview: String,
    val fields: List<LpField>, val values: Map<String, LpDraftValue>, val attribution: String? = null,
)

@Composable
fun LpSessionComposer(
    draft: LpSessionDraft, issues: Map<String, String>, onFieldChange: (String, LpDraftValue) -> Unit,
    modifier: Modifier = Modifier, writeState: LpWrite = LpWrite.Idle,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LpSurface(Modifier.fillMaxWidth(), shape = LpShapes.control) {
            LpDecoration(LpDecor.Moonlit, Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp).heightIn(min = if (draft.kind == LpSessionKind.Running) 56.dp else 0.dp)
                    .padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LpHeading(draft.title)
                    Text(draft.timingPreview, style = LifePlus.type.metricValue)
                }
            }
        }
        draft.attribution?.let { Text(it, style = LifePlus.type.control) }
        HorizontalDivider(color = LifePlus.colors.palette.outlineSoft)
        LpTypedForm(draft.fields, draft.values, issues, onFieldChange)
        LpWriteMessage(writeState)
    }
}
