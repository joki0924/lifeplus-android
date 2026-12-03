@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.health.lifeplus.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

enum class LpFieldVariant { SingleLine, Notes, Search }
enum class LpSelectionKind { Single, Multiple }
data class LpOption(val id: String, val label: String, val disabledReason: String? = null)
data class LpNumericSpec(val decimal: Boolean = true, val decrementEnabled: Boolean = true, val incrementEnabled: Boolean = true)
data class LpReplacement(val title: String, val previous: String, val revised: String, val context: String)

@Composable
fun LpTextField(
    value: String, label: String, onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier, variant: LpFieldVariant = LpFieldVariant.SingleLine,
    size: LpSize = LpSize.Standard, supportingText: String? = null, error: String? = null,
    leadingIcon: LpGlyph? = null, trailingAction: LpAction? = null, enabled: Boolean = true,
    readOnly: Boolean = false, keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val c = LifePlus.colors
    val interactions = remember { MutableInteractionSource() }
    val multiline = variant == LpFieldVariant.Notes
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value, onValueChange,
            Modifier.fillMaxWidth().lpFocus(interactions)
                .heightIn(min = if (multiline) 96.dp else listOf(48, 56, 64)[size.ordinal].dp)
                .semantics { error?.let { error(it) } },
            enabled = enabled, readOnly = readOnly, textStyle = LifePlus.type.body,
            label = { Text(label, style = LifePlus.type.control) },
            leadingIcon = leadingIcon?.let { icon -> { LpIcon(icon, Modifier.size(20.dp)) } },
            trailingIcon = trailingAction?.let { action ->
                { LpIconButton(LpGlyph.Close, action.label, action.onClick, enabled = enabled && action.enabled) }
            },
            isError = error != null, keyboardOptions = keyboardOptions, singleLine = !multiline,
            minLines = if (multiline) 3 else 1, maxLines = if (multiline) 6 else 1,
            interactionSource = interactions, shape = LpShapes.control,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = c.palette.input, unfocusedContainerColor = c.palette.input,
                errorContainerColor = c.palette.input, disabledContainerColor = c.disabledBg,
                cursorColor = c.palette.action, focusedBorderColor = c.focus,
                unfocusedBorderColor = c.outline, disabledBorderColor = if (c.high) c.outline else c.palette.outlineSoft,
                disabledTextColor = c.disabledFg, disabledLabelColor = c.disabledFg,
            ),
        )
        if (error != null) LpFieldMessage(error, LpTone.Danger)
        else if (supportingText != null) Text(supportingText, Modifier.padding(horizontal = 16.dp),
            style = LifePlus.type.control, color = c.muted)
    }
}

@Composable
fun LpNumericField(
    text: String, label: String, numericSpec: LpNumericSpec, onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier, unitLabel: String? = null, error: String? = null,
    enabled: Boolean = true, size: LpSize = LpSize.Standard,
) {
    LpTextField(text, label, onTextChange, modifier, size = size, supportingText = unitLabel,
        error = error, enabled = enabled, keyboardOptions = KeyboardOptions(
            keyboardType = if (numericSpec.decimal) KeyboardType.Decimal else KeyboardType.Number,
        ))
}

@Composable
fun LpChoiceChip(
    label: String, selected: Boolean, onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier, size: LpSize = LpSize.Standard, icon: LpGlyph? = null,
    enabled: Boolean = true,
) {
    val c = LifePlus.colors
    val motion = LifePlus.motion
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val fill by animateColorAsState(
        when {
            !enabled -> c.disabledBg
            selected || pressed -> c.palette.tint
            else -> c.palette.raised
        },
        motion.transition(if (pressed) 0 else motion.selection), label = "Choice fill",
    )
    val glossy = LocalLpGloss.current && c.dark && !c.high
    val surface = if (glossy) {
        Modifier.lpGloss(LpShapes.pill, if (selected) LpGlassFinish.Amber else LpGlassFinish.Smoke,
            glow = if (selected) .45f else 0f, enabled = enabled, pressed = pressed)
    } else Modifier.clip(LpShapes.pill).background(fill).border(if (selected) 2.dp else c.borderWidth,
        if (selected) c.palette.action else c.outline, LpShapes.pill)
    Box(modifier.lpFocus(interactions, LpShapes.pill).sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .selectable(selected, interactions, null, enabled, Role.Checkbox) { onToggle(!selected) },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.heightIn(min = listOf(32, 36, 40)[size.ordinal].dp).then(surface)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            val glyph = if (selected) LpGlyph.Check else icon
            if (glyph != null) LpIcon(glyph, Modifier.size(16.dp), tint = c.palette.action)
            Text(label, color = if (enabled) c.text else c.disabledFg, style = LifePlus.type.control)
        }
    }
}

@Composable
fun LpSwitchRow(
    label: String, checked: Boolean, onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier, supportingText: String? = null, enabled: Boolean = true,
    pending: String? = null, error: String? = null,
) {
    val source = remember { MutableInteractionSource() }
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().lpFocus(source).heightIn(min = 56.dp)
                .toggleable(checked, source, ripple(), enabled && pending == null, Role.Switch, onChange)
                .semantics { pending?.let { stateDescription = it } }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = LifePlus.type.control)
                supportingText?.let { Text(it, style = LifePlus.type.meta, color = LifePlus.colors.muted) }
                pending?.let { Text(it, style = LifePlus.type.meta) }
            }
            LpGlassSwitch(checked, null, Modifier.clearAndSetSemantics { }, enabled = enabled && pending == null)
        }
        error?.let { LpFieldMessage(it, LpTone.Danger) }
    }
}

@Composable
fun LpSelect(
    label: String, options: List<LpOption>, selectedIds: Set<String>, expanded: Boolean,
    onExpandChange: (Boolean) -> Unit, onSelect: (String) -> Unit,
    modifier: Modifier = Modifier, kind: LpSelectionKind = LpSelectionKind.Single,
    size: LpSize = LpSize.Standard, enabled: Boolean = true, loadState: LpLoad = LpLoad.Ready,
    error: String? = null, onApply: LpAction? = null,
) {
    val c = LifePlus.colors
    Box(modifier) {
        val selected = options.filter { it.id in selectedIds }.joinToString { it.label }
        LpButton(if (selected.isEmpty()) label else "$label · $selected", { onExpandChange(true) },
            variant = LpButtonVariant.Outlined, size = size, enabled = enabled, icon = LpGlyph.ChevronEnd,
            modifier = Modifier.semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" })
        DropdownMenu(expanded, { onExpandChange(false) }, Modifier.widthIn(max = 360.dp).heightIn(max = 320.dp),
            shape = LpShapes.control, containerColor = c.palette.raised, tonalElevation = 0.dp) {
            if (loadState is LpLoad.Initial) LpPending(loadState.label, Modifier.padding(12.dp))
            options.forEach { option ->
                key(option.id) {
                    val isSelected = option.id in selectedIds
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(option.label, style = LifePlus.type.control)
                                option.disabledReason?.let { Text(it, style = LifePlus.type.meta) }
                            }
                        },
                        onClick = {
                            onSelect(option.id)
                            if (kind == LpSelectionKind.Single) onExpandChange(false)
                        },
                        modifier = Modifier.heightIn(min = 48.dp).semantics { this.selected = isSelected },
                        enabled = option.disabledReason == null,
                        trailingIcon = { if (isSelected) LpIcon(LpGlyph.Check, Modifier.size(16.dp)) },
                    )
                }
            }
            onApply?.let { LpButton(it.label, it.onClick, enabled = it.enabled) }
        }
    }
    error?.let { LpFieldMessage(it, LpTone.Danger) }
}

@Composable
fun LpQuantity(
    draftText: String, label: String, unitId: String, units: List<LpOption>, presets: List<LpOption>,
    numericSpec: LpNumericSpec, onTextChange: (String) -> Unit, onUnitChange: (String) -> Unit,
    onStep: (Int) -> Unit, onPreset: (String) -> Unit, modifier: Modifier = Modifier,
    size: LpSize = LpSize.Standard, selectedPresetId: String? = null, error: String? = null,
    replacement: LpReplacement? = null, enabled: Boolean = true, loadState: LpLoad = LpLoad.Ready,
    minusLabel: String = "Decrease quantity", plusLabel: String = "Increase quantity", unitLabel: String = "Unit",
) {
    var menu by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(modifier) {
        val inline = maxWidth >= 360.dp
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val field: @Composable (Modifier) -> Unit = {
                LpNumericField(draftText, label, numericSpec, onTextChange, it,
                    error = error, enabled = enabled, size = size)
            }
            if (inline) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LpIconButton(LpGlyph.Remove, minusLabel, { onStep(-1) }, variant = LpIconVariant.Outlined,
                        enabled = enabled && numericSpec.decrementEnabled)
                    field(Modifier.weight(1f))
                    LpIconButton(LpGlyph.Add, plusLabel, { onStep(1) }, variant = LpIconVariant.Outlined,
                        enabled = enabled && numericSpec.incrementEnabled)
                }
            } else {
                field(Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LpIconButton(LpGlyph.Remove, minusLabel, { onStep(-1) }, variant = LpIconVariant.Outlined,
                        enabled = enabled && numericSpec.decrementEnabled)
                    LpIconButton(LpGlyph.Add, plusLabel, { onStep(1) }, variant = LpIconVariant.Outlined,
                        enabled = enabled && numericSpec.incrementEnabled)
                }
            }
            LpSelect(unitLabel, units, setOf(unitId), menu, { menu = it }, onUnitChange,
                enabled = enabled, loadState = loadState)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { option ->
                    key(option.id) {
                        LpChoiceChip(option.label, selectedPresetId == option.id, { onPreset(option.id) },
                            enabled = enabled && option.disabledReason == null)
                    }
                }
            }
            replacement?.let {
                LpSurface(fill = LifePlus.colors.palette.tint, shape = LpShapes.control) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LpHeading(it.title)
                        Text(it.previous)
                        Text(it.revised)
                        Text(it.context, style = LifePlus.type.meta)
                    }
                }
            }
        }
    }
}

data class LpDay(val date: LocalDate, val day: String, val weekday: String, val fullLabel: String, val hasEntry: Boolean = false)

@Composable
fun LpDateStrip(
    selected: LocalDate, days: List<LpDay>, onDateChange: (LocalDate) -> Unit, onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier, dateBounds: ClosedRange<LocalDate>? = null,
    previousLabel: String = "Previous day", nextLabel: String = "Next day", calendarLabel: String = "Open calendar",
) {
    BoxWithConstraints(modifier) {
        val compact = maxWidth < 340.dp
        Row(verticalAlignment = Alignment.CenterVertically) {
            val previous = selected.minusDays(1)
            val next = selected.plusDays(1)
            LpIconButton(LpGlyph.ChevronStart, previousLabel, { onDateChange(previous) },
                enabled = dateBounds == null || previous in dateBounds)
            if (compact) {
                LpButton(days.firstOrNull { it.date == selected }?.fullLabel ?: calendarLabel, onOpenCalendar,
                    Modifier.weight(1f), variant = LpButtonVariant.Text, icon = LpGlyph.Calendar)
            } else {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()).selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    days.take(7).forEach { day ->
                        key(day.date) {
                            val chosen = selected == day.date
                            val interaction = remember { MutableInteractionSource() }
                            Column(
                                Modifier.lpFocus(interaction).sizeIn(minWidth = 48.dp, minHeight = 56.dp)
                                    .clip(LpShapes.control).background(
                                        if (chosen) LifePlus.colors.palette.tint else Color.Transparent,
                                    ).selectable(chosen, interaction, ripple(), dateBounds == null || day.date in dateBounds) {
                                        onDateChange(day.date)
                                    }.semantics { contentDescription = day.fullLabel },
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                            ) {
                                Column(Modifier.clearAndSetSemantics { }, horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(day.weekday, style = LifePlus.type.meta)
                                    Text(day.day, style = LifePlus.type.control)
                                    if (day.hasEntry) Box(Modifier.size(4.dp).background(LifePlus.colors.palette.action, LpShapes.pill))
                                }
                            }
                        }
                    }
                }
                LpIconButton(LpGlyph.Calendar, calendarLabel, onOpenCalendar)
            }
            LpIconButton(LpGlyph.ChevronEnd, nextLabel, { onDateChange(next) },
                enabled = dateBounds == null || next in dateBounds)
        }
    }
}

private fun LocalDate.utcMillis() = atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
private fun Long.utcDate() = Instant.ofEpochMilli(this).atOffset(ZoneOffset.UTC).toLocalDate()

@Composable
fun LpDatePicker(
    initial: LocalDate?, onConfirm: (LocalDate) -> Unit, onCancel: () -> Unit,
    modifier: Modifier = Modifier, bounds: ClosedRange<LocalDate>? = null,
    title: String = "Choose a date", applyLabel: String = "Apply", cancelLabel: String = "Cancel",
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial?.utcMillis(),
        selectableDates = remember(bounds) { pickerBounds(bounds) })
    LpPickerSurface(title, state.selectedDateMillis != null, { state.selectedDateMillis?.utcDate()?.let(onConfirm) },
        onCancel, modifier, applyLabel, cancelLabel) {
        DatePicker(state, title = null, headline = null, showModeToggle = true, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun LpDateRangePicker(
    start: LocalDate?, end: LocalDate?, onConfirm: (LocalDate, LocalDate) -> Unit, onCancel: () -> Unit,
    modifier: Modifier = Modifier, bounds: ClosedRange<LocalDate>? = null,
    title: String = "Choose a date range", applyLabel: String = "Apply", cancelLabel: String = "Cancel",
) {
    val state = rememberDateRangePickerState(initialSelectedStartDateMillis = start?.utcMillis(),
        initialSelectedEndDateMillis = end?.utcMillis(), selectableDates = remember(bounds) { pickerBounds(bounds) })
    LpPickerSurface(title, state.selectedStartDateMillis != null && state.selectedEndDateMillis != null, {
        val first = state.selectedStartDateMillis?.utcDate()
        val last = state.selectedEndDateMillis?.utcDate()
        if (first != null && last != null) onConfirm(first, last)
    }, onCancel, modifier, applyLabel, cancelLabel, true) {
        DateRangePicker(state, modifier = Modifier.heightIn(max = 420.dp), title = null, headline = null)
    }
}

private fun pickerBounds(bounds: ClosedRange<LocalDate>?) = object : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) = bounds == null || utcTimeMillis.utcDate() in bounds
}

@Composable
private fun LpPickerSurface(
    title: String, canApply: Boolean, onApply: () -> Unit, onCancel: () -> Unit, modifier: Modifier,
    applyLabel: String, cancelLabel: String, large: Boolean = false, content: @Composable () -> Unit,
) {
    val window = androidx.compose.ui.platform.LocalConfiguration.current
    val actions = listOf(LpAction(cancelLabel, onCancel), LpAction(applyLabel, onApply, canApply))
    if (window.screenHeightDp < 520 || window.screenWidthDp < 368) {
        LpSheet(title, onCancel, actions, modifier, presentation = LpSheetPresentation.FullHeight,
            closeLabel = cancelLabel, content = content)
    } else {
        LpDialog(title, applyLabel, onApply, onCancel, modifier, size = if (large) LpSize.Large else LpSize.Standard,
            confirmEnabled = canApply, cancelLabel = cancelLabel, body = content)
    }
}

@Composable
fun LpTimePicker(
    initial: LocalTime, is24Hour: Boolean, onConfirm: (LocalTime) -> Unit, onCancel: () -> Unit,
    modifier: Modifier = Modifier, zoneLabel: String? = null, title: String = "Choose a time",
    applyLabel: String = "Apply", cancelLabel: String = "Cancel", inputLabel: String = "Type time",
) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour)
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 380
    var typed by rememberSaveable { mutableStateOf(narrow) }
    LpPickerSurface(title, true, { onConfirm(LocalTime.of(state.hour, state.minute)) },
        onCancel, modifier, applyLabel, cancelLabel) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            zoneLabel?.let { Text(it, style = LifePlus.type.control) }
            if (!narrow) LpSwitchRow(inputLabel, typed, { typed = it })
            if (typed) TimeInput(state) else TimePicker(state)
        }
    }
}

@Composable
fun LpZoneSelector(
    zoneId: String, options: List<LpOption>, onSelect: (String) -> Unit, modifier: Modifier = Modifier,
    label: String = "Time zone", offsets: List<LpOption> = emptyList(), offsetId: String? = null,
    onOffset: ((String) -> Unit)? = null, offsetLabel: String = "Time offset",
) {
    var zoneExpanded by rememberSaveable { mutableStateOf(false) }
    var offsetExpanded by rememberSaveable { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LpSelect(label, options, setOf(zoneId), zoneExpanded, { zoneExpanded = it }, onSelect)
        if (offsets.isNotEmpty() && onOffset != null) {
            LpSelect(offsetLabel, offsets, setOfNotNull(offsetId), offsetExpanded, { offsetExpanded = it }, onOffset)
        }
    }
}
