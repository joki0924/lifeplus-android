@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.health.lifeplus.core.designsystem

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

enum class LpMetricCardVariant { Informational, Summary, Actionable, Selectable }
enum class LpQuickVariant { Plus, PlusMinus, Event }

internal fun LpValue.displayText() = when (this) {
    is LpValue.Known -> text
    is LpValue.Partial -> text
    is LpValue.Missing -> label
    is LpValue.Unavailable -> label
    is LpValue.Redacted -> label
}

@Composable
fun LpMetricBadge(metric: LpMetric, modifier: Modifier = Modifier, size: LpSize = LpSize.Standard) {
    val pair = LifePlus.colors.metric(metric)
    val large = size == LpSize.Large
    Box(modifier.size(if (large) 40.dp else 32.dp).background(pair.container, LpShapes.control),
        contentAlignment = Alignment.Center) {
        LpIcon(metric.glyph(), Modifier.size(if (large) 24.dp else 20.dp), tint = pair.ink)
    }
}

@Composable
fun LpMetricCard(
    title: String, value: LpValue, family: LpMetric, modifier: Modifier = Modifier,
    variant: LpMetricCardVariant = LpMetricCardVariant.Informational, size: LpSize = LpSize.Standard,
    supportingText: String? = null, status: String? = null, selected: Boolean = false, onOpen: LpAction? = null,
    onSelect: ((Boolean) -> Unit)? = null, progress: (@Composable () -> Unit)? = null,
    loadState: LpLoad = LpLoad.Ready, onRetry: (() -> Unit)? = null,
    trailingActions: (@Composable () -> Unit)? = null,
) {
    val hidden = value is LpValue.Redacted
    val motion = LifePlus.motion
    val colors = LifePlus.colors
    LpSurface(modifier, if (size == LpSize.Compact) LpShapes.tile else LpShapes.card,
        fill = if (variant == LpMetricCardVariant.Selectable && selected) colors.palette.tint else colors.palette.raised,
        elevated = true, sheen = if (hidden) null else colors.metric(family).ink) {
        Column(Modifier.fillMaxWidth().heightIn(min = listOf(88, 112, 144)[size.ordinal].dp)
            .padding(listOf(12, 16, 20)[size.ordinal].dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (hidden) {
                Text(value.displayText(), style = LifePlus.type.control)
                return@Column
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LpMetricBadge(family, size = size)
                if (onOpen != null && variant == LpMetricCardVariant.Summary) {
                    LpButton(onOpen.label, onOpen.onClick, variant = LpButtonVariant.Text, enabled = onOpen.enabled)
                } else LpHeading(title)
            }
            if (loadState is LpLoad.Initial) {
                LpSkeleton(LpSkeletonLayout.Tile, loadState.label)
            } else {
                if (value is LpValue.Known || value is LpValue.Partial) {
                    Crossfade(value.displayText(), animationSpec = motion.transition(motion.value), label = "Confirmed value") {
                        Text(it, style = LifePlus.type.metricValue)
                    }
                    if (value is LpValue.Partial) LpStatusBadge(value.coverage, tone = LpTone.Warning)
                } else Text(value.displayText(), style = LifePlus.type.control, color = colors.muted)
                supportingText?.let { Text(it, style = LifePlus.type.control, color = colors.muted) }
                status?.let { LpStatusBadge(it) }
                LpLoadMessage(loadState, onRetry)
                progress?.invoke()
                if (variant == LpMetricCardVariant.Selectable && onSelect != null) LpChoiceChip(title, selected, onSelect)
                if (onOpen != null && variant != LpMetricCardVariant.Summary) {
                    LpButton(onOpen.label, onOpen.onClick, variant = LpButtonVariant.Text, enabled = onOpen.enabled)
                }
                trailingActions?.invoke()
            }
        }
    }
}

@Composable
fun LpQuickLog(
    label: String, dateLabel: String, value: LpValue, presetLabel: String, onAdd: () -> Unit,
    modifier: Modifier = Modifier, variant: LpQuickVariant = LpQuickVariant.Plus,
    size: LpSize = LpSize.Standard, family: LpMetric = LpMetric.Generic,
    writeState: LpWrite = LpWrite.Idle, onRemove: LpAction? = null, onCorrect: LpAction? = null,
    onRetry: (() -> Unit)? = null, actionLabel: String = "$presetLabel · $label · $dateLabel",
    enabled: Boolean = true, confirmedOperationId: String? = null,
) {
    val pending = writeState as? LpWrite.Pending
    val view = androidx.compose.ui.platform.LocalView.current
    val hapticsEnabled = LifePlus.appearance.hapticsEnabled
    var lastHapticId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(confirmedOperationId) }
    LaunchedEffect(confirmedOperationId, writeState) {
        if (confirmedOperationId != null && confirmedOperationId != lastHapticId && writeState is LpWrite.Confirmed) {
            lastHapticId = confirmedOperationId
            if (hapticsEnabled && value !is LpValue.Redacted && android.os.Build.VERSION.SDK_INT >= 30) {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
            }
        }
    }
    LpMetricCard(label, value, family, modifier, variant = LpMetricCardVariant.Actionable, size = size,
        supportingText = dateLabel, trailingActions = {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LpButton(presetLabel, onAdd, variant = LpButtonVariant.Tonal,
                    size = LpSize.Compact, icon = LpGlyph.Add,
                    actionLabel = actionLabel, quickPreset = true,
                    enabled = enabled && value !is LpValue.Unavailable && (pending == null || pending.canQueue))
                if (variant == LpQuickVariant.PlusMinus && onRemove != null) {
                    LpIconButton(LpGlyph.Remove, onRemove.label, onRemove.onClick,
                        variant = LpIconVariant.Outlined, enabled = enabled && onRemove.enabled)
                }
                onCorrect?.let { LpButton(it.label, it.onClick, variant = LpButtonVariant.Text, enabled = enabled && it.enabled) }
            }
            LpWriteMessage(writeState, onRetry)
        })
}

sealed interface LpNotificationModel {
    data class Visible(
        val title: String, val body: String, val status: String, val time: String? = null, val action: LpAction? = null,
    ) : LpNotificationModel
    data class Redacted(val publicLabel: String) : LpNotificationModel
}

@Composable
fun LpNotificationPreview(
    model: LpNotificationModel, modifier: Modifier = Modifier, size: LpSize = LpSize.Standard,
) {
    LpSurface(modifier, if (size == LpSize.Compact) LpShapes.tile else LpShapes.card, elevated = true) {
        Column(Modifier.fillMaxWidth().heightIn(min = listOf(88, 112, 144)[size.ordinal].dp)
            .padding(listOf(12, 16, 20)[size.ordinal].dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (model) {
                is LpNotificationModel.Redacted -> LpStatusBadge(model.publicLabel, icon = LpGlyph.Lock)
                is LpNotificationModel.Visible -> {
                    Text(model.title, style = LifePlus.type.control)
                    Text(model.body)
                    model.time?.let { Text(it, style = LifePlus.type.meta) }
                    LpStatusBadge(model.status)
                    model.action?.let { LpButton(it.label, it.onClick, enabled = it.enabled, variant = LpButtonVariant.Text) }
                }
            }
        }
    }
}

data class LpReminderPresentation(
    val title: String, val scope: String, val nextOccurrence: String, val status: String,
    val tone: LpTone = LpTone.Neutral, val disabledReason: String? = null,
)
data class LpMilestone(val message: String, val eligible: Boolean = false, val eventId: String? = null)

@Composable
fun LpReminderCard(
    presentation: LpReminderPresentation, modifier: Modifier = Modifier, size: LpSize = LpSize.Standard,
    writeState: LpWrite = LpWrite.Idle, actions: List<LpAction> = emptyList(), onRetry: (() -> Unit)? = null,
) {
    LpMetricCard(presentation.title, LpValue.Known(presentation.nextOccurrence), LpMetric.Generic, modifier,
        size = size, supportingText = presentation.scope, trailingActions = {
            LpStatusBadge(presentation.status, tone = presentation.tone, icon = LpGlyph.Reminders)
            presentation.disabledReason?.let { Text(it, style = LifePlus.type.control) }
            LpActionRow(actions.map { it.copy(enabled = it.enabled && writeState !is LpWrite.Pending) })
            LpWriteMessage(writeState, onRetry)
        })
}

@Composable
fun LpStreakCard(
    name: String, period: String, value: LpValue, modifier: Modifier = Modifier, size: LpSize = LpSize.Standard,
    milestone: LpMilestone? = null, onOpen: LpAction? = null,
) {
    val showMilestone = milestone != null && milestone.eligible && value !is LpValue.Redacted
    LpMetricCard(name, value, LpMetric.Generic, modifier, size = size, supportingText = period, onOpen = onOpen,
        trailingActions = if (showMilestone) ({ LpMilestoneNotice(requireNotNull(milestone)) }) else null)
}

@Composable
private fun LpMilestoneNotice(milestone: LpMilestone) {
    val motion = LifePlus.motion
    val tone = LifePlus.colors.status(LpTone.Success)
    val animate = !motion.reduced && LifePlus.appearance.milestoneEffectsEnabled && milestone.eventId != null
    val progress = remember { androidx.compose.animation.core.Animatable(1f) }
    var lastEvent by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(milestone.eventId, animate) {
        if (animate && lastEvent != milestone.eventId) {
            lastEvent = milestone.eventId
            progress.snapTo(0f)
            progress.animateTo(1f, androidx.compose.animation.core.tween(motion.milestone, easing = motion.enter))
        } else progress.snapTo(1f)
    }
    Box {
        LpBanner(milestone.message, LpTone.Success)
        if (animate) {
            androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                val fraction = progress.value
                repeat(6) { index ->
                    val x = size.width * (.62f + index * .06f)
                    val y = size.height * .5f + (if (index % 2 == 0) -1 else 1) * 16.dp.toPx() * fraction
                    drawCircle(tone.ink.copy(alpha = .24f * (1f - fraction)), (2 + index % 3).dp.toPx() / 2,
                        androidx.compose.ui.geometry.Offset(x, y))
                }
            }
        }
    }
}
