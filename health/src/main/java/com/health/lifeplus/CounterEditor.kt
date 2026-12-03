package com.health.lifeplus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CounterEditor(
    original: Counter, onBack: () -> Unit, save: (Counter) -> Unit, onAccentChanged: (Color) -> Unit, active: Boolean = true,
) {
    var name by rememberSaveable(original.habit) { mutableStateOf(original.title) }
    var icon by rememberSaveable(original.habit) { mutableStateOf(original.icon.name) }
    var goal by rememberSaveable(original.habit) { mutableIntStateOf(original.goal) }
    var unit by rememberSaveable(original.habit) { mutableStateOf(original.unit) }
    var color by rememberSaveable(original.habit) { mutableIntStateOf(original.color) }
    var inWidget by rememberSaveable(original.habit) { mutableStateOf(original.inWidget) }
    var choices by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf(false) }
    val counter = original.copy(title = name.trim(), icon = LpGlyph.valueOf(icon), goal = goal, unit = unit, color = color, inWidget = inWidget)
    val minimum = if (original.habit.upperLimit) 0 else 1
    val dirty = counter != original
    val allowSave = name.isNotBlank() && goal in minimum..100_000
    val goalStep = when {
        original.habit == Habit.Water && unit == "cups" -> 250
        unit == "h" -> 60
        original.habit == Habit.Steps -> 100
        else -> 1
    }

    fun close() {
        if (dirty) confirm = true else onBack()
    }
    SideEffect { onAccentChanged(counterColors[color]) }
    BackHandler(active) { close() }
    val motion = LifePlus.motion
    ScreenHeader("Edit Counter", back = ::close, actionIcon = LpGlyph.Check, actionLabel = "Save counter", enabled = allowSave,
        onAction = { if (allowSave) save(counter) })

    Box(Modifier.fillMaxWidth().padding(bottom = 3.dp), contentAlignment = Alignment.Center) {
        Crossfade(counter.icon, animationSpec = motion.transition(motion.preview), label = "Preview icon") { glyph ->
            CounterBadge(counter.copy(icon = glyph), size = 70)
        }
    }
    GlassSurface(Modifier.fillMaxWidth(), bright = true, padding = PaddingValues(horizontal = 13.dp, vertical = 10.dp)) {
        Text(name.ifBlank { "Untitled counter" }, color = scenicText(), style = LifePlus.type.control, fontWeight = FontWeight.SemiBold)
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Name", Modifier.width(80.dp), style = LifePlus.type.control, color = scenicText())
        OutlinedTextField(
            name, { name = it.take(48) }, Modifier.weight(1f), singleLine = true,
            shape = RoundedCornerShape(14.dp), textStyle = LifePlus.type.control,
            isError = name.isBlank(),
            trailingIcon = {
                GlassIcon(LpGlyph.Close, "Clear name", { name = "" }, plain = true, enabled = name.isNotEmpty(), size = 25)
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = LifePlus.colors.palette.input,
                unfocusedContainerColor = LifePlus.colors.palette.raised,
            ),
        )
    }
    Text("Icon", color = scenicText(), style = LifePlus.type.control)
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val visibleIcons = if (original.icon in counterIcons) counterIcons else listOf(original.icon) + counterIcons.dropLast(1)
        val names = mapOf(LpGlyph.Diary to "Book", LpGlyph.Dumbbell to "Dumbbell", LpGlyph.Meals to "Food",
            LpGlyph.Gamepad to "Game controller", LpGlyph.Star to "Star", LpGlyph.More to "More icons")
        visibleIcons.forEach { choice ->
            OptionTile(choice.name == icon, names[choice] ?: choice.name, {
                if (choice == LpGlyph.More) choices = "icon" else icon = choice.name
            }) { ArtworkIcon(choice, Modifier.size(26.dp), accentInk()) }
        }
    }
    EditorLine(if (original.habit.upperLimit) "Limit (per day)" else "Goal (per day)") {
        GlassSurface(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassIcon(LpGlyph.Remove, "Lower goal", { goal = (goal - goalStep).coerceAtLeast(minimum) }, enabled = goal > minimum, size = 31)
                Text(if (unit == "h") decimal(goal / 60.0) else counter.format(goal),
                    Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button, onClickLabel = "Type goal") { choices = "goal" }
                        .wrapContentHeight(), color = scenicText(), style = LifePlus.type.sectionTitle, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                GlassIcon(LpGlyph.Add, "Raise goal", { goal = (goal + goalStep).coerceAtMost(100_000) },
                    enabled = goal < 100_000, size = 31)
            }
        }
    }
    EditorLine("Unit") {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).lpGloss(RoundedCornerShape(18.dp))
                .tactileClick("Choose unit") { choices = "unit" }
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(unitLabel(unit), Modifier.weight(1f), color = scenicText(), style = LifePlus.type.control)
            LpIcon(LpGlyph.ChevronDown, Modifier.size(18.dp), tint = scenicMuted())
        }
    }
    Text("Color", color = scenicText(), style = LifePlus.type.control)
    FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        counterColors.forEachIndexed { i, tint ->
            val source = remember { MutableInteractionSource() }
            val pressed by source.collectIsPressedAsState()
            val glow by animateFloatAsState(if (i == color) .86f else .29f, motion.transition(motion.highlight), label = "Swatch glow")
            Box(
                Modifier.size(48.dp).selectable(i == color, source, ripple(), role = Role.RadioButton) { color = i }
                    .semantics { contentDescription = counterColorNames[i] },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(36.dp).pressScale(pressed, .94f)
                    .lpGloss(CircleShape, LpGlassFinish.Color, tint, glow = glow, pressed = pressed),
                    contentAlignment = Alignment.Center) {
                    if (i == color) LpIcon(LpGlyph.Check, Modifier.size(19.dp), tint = scenicText())
                }
            }
        }
    }
    GlassSurface(Modifier.fillMaxWidth(), bright = true, padding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LpIcon(LpGlyph.Widgets, Modifier.size(24.dp), tint = accentInk())
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Show in Home Widget", color = scenicText(), style = LifePlus.type.control, fontWeight = FontWeight.SemiBold)
                Text("Display this counter in the widget.", color = scenicMuted(), style = LifePlus.type.meta)
            }
            LpGlassSwitch(inWidget, { inWidget = it }, Modifier.semantics { contentDescription = "Show in Home Widget" })
        }
    }

    when (choices) {
        "unit" -> AlertDialog(
            onDismissRequest = { choices = "" }, title = { Text("Display unit") },
            text = {
                Column {
                    counterUnits(original.habit).forEach { option ->
                        GlassTextButton(onClick = { unit = option; choices = "" }) { Text(unitLabel(option)) }
                    }
                }
            },
            confirmButton = { GlassTextButton(onClick = { choices = "" }) { Text("Close") } },
        )
        "icon" -> AlertDialog(
            onDismissRequest = { choices = "" }, title = { Text("Counter icon") },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(LpGlyph.Diary, LpGlyph.Dumbbell, LpGlyph.Meals, LpGlyph.Gamepad, LpGlyph.Star, LpGlyph.Sun,
                        LpGlyph.Sleep, LpGlyph.Cup, LpGlyph.Hydration, LpGlyph.Movement).forEach { option ->
                        OptionTile(icon == option.name, option.name, { icon = option.name; choices = "" }) {
                            ArtworkIcon(option, Modifier.size(26.dp), accentInk())
                        }
                    }
                }
            },
            confirmButton = { GlassTextButton(onClick = { choices = "" }) { Text("Close") } },
        )
        "goal" -> {
            val factor = when {
                original.habit == Habit.Water && unit == "cups" -> 250
                unit == "h" -> 60
                else -> 1
            }
            var input by rememberSaveable { mutableStateOf((goal.toDouble() / factor).toBigDecimal().stripTrailingZeros().toPlainString()) }
            val amount = input.replace(',', '.').toBigDecimalOrNull()?.multiply(factor.toBigDecimal())
                ?.let { runCatching { it.setScale(0, java.math.RoundingMode.HALF_UP).intValueExact() }.getOrNull() }
                ?.takeIf { it in minimum..100_000 }
            AlertDialog(
                onDismissRequest = { choices = "" }, title = { Text("Daily target") },
                text = {
                    OutlinedTextField(input, { input = it.take(12).filter { digit -> digit.isDigit() || digit == '.' || digit == ',' } },
                        singleLine = true, label = { Text(unitLabel(unit)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                },
                confirmButton = { GlassTextButton(enabled = amount != null, onClick = { goal = requireNotNull(amount); choices = "" }) { Text("Apply") } },
                dismissButton = { GlassTextButton(onClick = { choices = "" }) { Text("Cancel") } },
            )
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false }, title = { Text("Discard changes?") },
        confirmButton = { GlassTextButton(onClick = onBack) { Text("Discard changes") } },
        dismissButton = { GlassTextButton(onClick = { confirm = false }) { Text("Keep editing") } },
    )
}

private fun unitLabel(unit: String): String = when (unit) {
    "min" -> "min (minutes)"
    "h" -> "h (hours)"
    "mL" -> "mL (milliliters)"
    "" -> "Count"
    else -> unit
}


@Composable
private fun EditorLine(label: String, content: @Composable BoxScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(15.dp)) {
        Text(label, Modifier.weight(.85f), style = LifePlus.type.control, color = scenicText())
        Box(Modifier.weight(1.15f), contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
private fun OptionTile(selected: Boolean, label: String, select: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val motion = LifePlus.motion
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val accent by animateColorAsState(if (selected) Orange else Color(0xFF8F798A),
        motion.transition(motion.highlight), label = "Icon tile color")
    val glow by animateFloatAsState(if (selected) .88f else 0f, motion.transition(motion.highlight), label = "Icon tile glow")
    Box(
        Modifier.size(49.dp)
            .selectable(selected, source, ripple(), role = Role.RadioButton, onClick = select)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.matchParentSize().pressScale(pressed, .94f)
            .lpGloss(shape, LpGlassFinish.Color, accent = accent, glow = glow, pressed = pressed))
        content()
    }
}
