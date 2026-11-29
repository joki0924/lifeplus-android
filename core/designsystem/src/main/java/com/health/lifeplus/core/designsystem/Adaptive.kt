@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.health.lifeplus.core.designsystem

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature

enum class LpNavigationLayout { Bottom, Rail, Overflow }
enum class LpPaneArrangement { Single, SideBySide, Stacked, FirstRegion, SecondRegion }
data class LpHinge(val start: Float, val end: Float, val vertical: Boolean)
data class LpPanePlan(val arrangement: LpPaneArrangement, val first: Float, val gap: Float = 0f, val second: Float = 0f)

fun lifePlusPanePlan(width: Float, height: Float, hinge: LpHinge?, hasDetails: Boolean): LpPanePlan {
    if (hinge != null) {
        val length = if (hinge.vertical) width else height
        val start = (hinge.start - 12f).coerceIn(0f, length)
        val end = (hinge.end + 12f).coerceIn(start, length)
        val after = length - end
        val minimum = if (hinge.vertical) 320f else 240f
        if (hasDetails && start >= minimum && after >= minimum) {
            return LpPanePlan(if (hinge.vertical) LpPaneArrangement.SideBySide else LpPaneArrangement.Stacked,
                start, end - start, after)
        }
        return LpPanePlan(if (start >= after) LpPaneArrangement.FirstRegion else LpPaneArrangement.SecondRegion,
            start, end - start, after)
    }
    if (hasDetails && width >= 840f) {
        val first = (width - 24f) / 2f
        return LpPanePlan(LpPaneArrangement.SideBySide, first, 24f, first)
    }
    return LpPanePlan(LpPaneArrangement.Single, width)
}

@Composable
fun lifePlusSeparatingFold(): FoldingFeature? {
    val features by androidx.compose.material3.adaptive.collectFoldingFeaturesAsState()
    return features.firstOrNull { it.isSeparating }
}

@Composable
fun LpAdaptivePanes(
    foldingFeature: FoldingFeature?, modifier: Modifier = Modifier, details: (@Composable () -> Unit)? = null,
    primary: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    var bounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    BoxWithConstraints(modifier.onGloballyPositioned {
        val next = it.boundsInWindow()
        if (bounds != next) bounds = next
    }) {
        val physical = foldingFeature?.takeIf { it.isSeparating }?.let { feature ->
            bounds?.let { viewport ->
                with(density) {
                    if (feature.orientation == FoldingFeature.Orientation.VERTICAL &&
                        feature.bounds.right >= viewport.left && feature.bounds.left <= viewport.right) {
                        LpHinge((feature.bounds.left - viewport.left).toDp().value,
                            (feature.bounds.right - viewport.left).toDp().value, true)
                    } else if (feature.orientation == FoldingFeature.Orientation.HORIZONTAL &&
                        feature.bounds.bottom >= viewport.top && feature.bounds.top <= viewport.bottom) {
                        LpHinge((feature.bounds.top - viewport.top).toDp().value,
                            (feature.bounds.bottom - viewport.top).toDp().value, false)
                    } else null
                }
            }
        }
        val plan = lifePlusPanePlan(maxWidth.value, maxHeight.value, physical, details != null)
        val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
        val viewportWidth = maxWidth
        val readable: @Composable BoxScope.() -> Unit = {
            val width = when {
                viewportWidth < 400.dp -> 16.dp
                viewportWidth < 600.dp -> 20.dp
                else -> 24.dp
            }
            Box(Modifier.align(Alignment.TopCenter).widthIn(max = LpSpace.readable).fillMaxWidth()
                .padding(horizontal = width)) { primary() }
        }
        when (plan.arrangement) {
            LpPaneArrangement.Single -> Box(Modifier.fillMaxSize(), content = readable)
            LpPaneArrangement.SideBySide -> {
                val first = if (direction == LayoutDirection.Rtl) plan.second else plan.first
                val second = if (direction == LayoutDirection.Rtl) plan.first else plan.second
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.width(first.dp).fillMaxHeight(), content = readable)
                    Spacer(Modifier.width(plan.gap.dp))
                    Box(Modifier.width(second.dp).fillMaxHeight().padding(horizontal = 12.dp)) { details?.invoke() }
                }
            }
            LpPaneArrangement.Stacked -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(plan.first.dp), content = readable)
                Spacer(Modifier.height(plan.gap.dp))
                Box(Modifier.fillMaxWidth().height(plan.second.dp)) { details?.invoke() }
            }
            LpPaneArrangement.FirstRegion, LpPaneArrangement.SecondRegion -> {
                val first = plan.arrangement == LpPaneArrangement.FirstRegion
                val usable = if (first) plan.first else plan.second
                val origin = if (first) 0f else plan.first + plan.gap
                if (physical?.vertical == true) {
                    Box(Modifier.absoluteOffset(x = origin.dp).width(usable.dp).fillMaxHeight(), content = readable)
                } else {
                    Box(Modifier.offset(y = origin.dp).height(usable.dp).fillMaxWidth(), content = readable)
                }
            }
        }
    }
}

data class LpDestination(val id: String, val label: String, val icon: LpGlyph, val spokenLabel: String = label, val enabled: Boolean = true)
data class LpTab(val id: String, val label: String, val enabled: Boolean = true)
enum class LpTabVariant { Underlined, Segmented }

@Composable
fun LpTabs(
    tabs: List<LpTab>, selectedId: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier,
    variant: LpTabVariant = LpTabVariant.Underlined, size: LpSize = LpSize.Standard,
) {
    Row(modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        tabs.forEach { tab ->
            key(tab.id) {
                val selected = tab.id == selectedId
                val interactions = remember { MutableInteractionSource() }
                val shape = LpShapes.control
                if (variant == LpTabVariant.Segmented) {
                    LpChoiceChip(tab.label, selected, { onSelect(tab.id) }, size = size, enabled = tab.enabled)
                } else {
                    Box(Modifier.lpFocus(interactions, shape).sizeIn(minWidth = 48.dp, minHeight = listOf(48, 52, 56)[size.ordinal].dp)
                        .clip(shape).selectable(selected, interactions, ripple(), tab.enabled, Role.Tab) { onSelect(tab.id) }
                        .padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                        Text(tab.label, style = LifePlus.type.control, color =
                            if (tab.enabled) LifePlus.colors.text else LifePlus.colors.disabledFg)
                        if (selected) Box(Modifier.align(Alignment.BottomCenter).matchParentSize()) {
                            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp)
                                .background(LifePlus.colors.palette.action, LpShapes.pill))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LpPrimaryNavigation(
    destinations: List<LpDestination>, selectedId: String, layout: LpNavigationLayout, onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier, overflowLabel: String = "Destinations",
) {
    val overflow = layout == LpNavigationLayout.Overflow
    val rail = layout == LpNavigationLayout.Rail
    var expanded by rememberSaveable { mutableStateOf(false) }
    val selected = destinations.firstOrNull { it.id == selectedId }
    val item: @Composable (LpDestination, Modifier) -> Unit = { entry, placement ->
        val current = selectedId == entry.id
        val source = remember(entry.id) { MutableInteractionSource() }
        val c = LifePlus.colors
        Column(placement.lpFocus(source, LpShapes.control).heightIn(min = if (rail) 64.dp else 72.dp)
            .clip(LpShapes.control).selectable(current, source, ripple(), entry.enabled, Role.Tab) { onNavigate(entry.id) }
            .semantics { contentDescription = entry.spokenLabel }.padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Crossfade(current, animationSpec = LifePlus.motion.transition(LifePlus.motion.selection), label = "Destination") { active ->
                Box(Modifier.size(48.dp, 32.dp).then(if (active) Modifier.background(c.palette.tint, LpShapes.pill) else Modifier),
                    contentAlignment = Alignment.Center) {
                    LpIcon(if (active) LpGlyph.Check else entry.icon, Modifier.size(24.dp),
                        tint = if (entry.enabled) c.text else c.disabledFg)
                }
            }
            Text(entry.label, Modifier.clearAndSetSemantics { }, style = LifePlus.type.control, textAlign = TextAlign.Center)
        }
    }
    when {
        overflow -> {
            LpButton(overflowLabel, { expanded = true }, modifier, variant = LpButtonVariant.Tonal,
                icon = selected?.icon, actionLabel = listOfNotNull(overflowLabel, selected?.spokenLabel).joinToString(" · "))
            if (expanded) LpSheet(overflowLabel, { expanded = false }, emptyList()) {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    destinations.forEach { entry ->
                        LpChoiceChip(entry.spokenLabel, selectedId == entry.id,
                            { onNavigate(entry.id); expanded = false }, enabled = entry.enabled, icon = entry.icon)
                    }
                }
            }
        }
        rail -> Column(modifier.width(80.dp).background(LifePlus.colors.palette.raised).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            destinations.forEach { entry -> key(entry.id) { item(entry, Modifier.fillMaxWidth()) } }
        }
        else -> Row(modifier.fillMaxWidth().background(LifePlus.colors.palette.raised).selectableGroup()) {
            destinations.forEach { entry -> key(entry.id) { item(entry, Modifier.weight(1f)) } }
        }
    }
}

@Composable
fun LpAppBar(
    title: String, modifier: Modifier = Modifier, navAction: LpAction? = null, dateAction: LpAction? = null,
    actions: List<LpAction> = emptyList(), compactTitle: Boolean = false,
) {
    BoxWithConstraints(modifier.fillMaxWidth().background(LifePlus.colors.palette.raised)) {
        val barHeight = if (maxWidth >= 840.dp) 64.dp else 56.dp
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = barHeight),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                navAction?.let { LpIconButton(LpGlyph.ChevronStart, it.label, it.onClick, enabled = it.enabled) }
                if (compactTitle) {
                    Text(title, Modifier.weight(1f).semantics { heading() }, style = LifePlus.type.control)
                } else LpHeading(title, Modifier.weight(1f), screen = true)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                dateAction?.let { LpButton(it.label, it.onClick, icon = LpGlyph.Calendar,
                    variant = LpButtonVariant.Text, enabled = it.enabled) }
                LpActionRow(actions)
            }
        }
    }
}
