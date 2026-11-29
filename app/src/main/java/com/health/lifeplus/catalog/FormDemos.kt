@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.health.lifeplus.catalog

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val demoDate = LocalDate.of(2026, 11, 29)

@Composable
internal fun QuantityDemo() {
    var text by rememberSaveable { mutableStateOf("250") }
    var unit by rememberSaveable { mutableStateOf("ml") }
    val invalid = text.isNotBlank() && text.toBigDecimalOrNull() == null
    LpQuantity(text, "Amount", unit, listOf(LpOption("ml", "mL"), LpOption("l", "L")),
        listOf(LpOption("250", "250 mL"), LpOption("500", "500 mL")),
        LpNumericSpec(decrementEnabled = !invalid && (text.toBigDecimalOrNull()?.signum() ?: 1) > 0,
            incrementEnabled = !invalid), { text = it }, {
            if (unit != it) {
                text = text.toBigDecimalOrNull()?.let { value ->
                    (if (it == "l") value.movePointLeft(3) else value.movePointRight(3)).stripTrailingZeros().toPlainString()
                } ?: text
                unit = it
            }
        }, { step ->
            val starting = text.toBigDecimalOrNull() ?: if (unit == "ml") java.math.BigDecimal("250") else java.math.BigDecimal(".25")
            val delta = if (unit == "ml") java.math.BigDecimal("50") else java.math.BigDecimal(".05")
            text = (starting + delta * step.toBigDecimal()).max(java.math.BigDecimal.ZERO).stripTrailingZeros().toPlainString()
        }, { text = if (unit == "ml") it else it.toBigDecimal().movePointLeft(3).stripTrailingZeros().toPlainString() },
        selectedPresetId = if (unit == "ml") text else text.toBigDecimalOrNull()?.movePointRight(3)?.stripTrailingZeros()?.toPlainString(),
        error = if (invalid) "Enter a number before adjusting the amount" else null,
        replacement = LpReplacement("Review replacement", "Previous · 650 mL", "Revised · $text ${if (unit == "ml") "mL" else "L"}",
            "November 29 · Manual · Replaces the daily total"))
}

@Composable
internal fun DateDemo() {
    var day by rememberSaveable { mutableLongStateOf(demoDate.toEpochDay()) }
    var time by rememberSaveable { mutableIntStateOf(8 * 60 + 30) }
    var zone by rememberSaveable { mutableStateOf("local") }
    var offset by rememberSaveable { mutableStateOf("early") }
    var picker by rememberSaveable { mutableStateOf("") }
    var rangeStart by rememberSaveable { mutableStateOf<Long?>(null) }
    var rangeEnd by rememberSaveable { mutableStateOf<Long?>(null) }
    val current = LocalDate.ofEpochDay(day)
    val formatting = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    val dateBounds = demoDate.minusDays(30)..demoDate.plusDays(30)
    val localTime = LocalTime.of(time / 60, time % 60)
    val timeFormatting = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    val days = (-3..3).map { delta ->
        val date = current.plusDays(delta.toLong())
        LpDay(date, date.dayOfMonth.toString(), date.format(DateTimeFormatter.ofPattern("EEE")),
            date.format(formatting), delta == -1 || delta == 0)
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val is24 = android.text.format.DateFormat.is24HourFormat(context)
    LpDateStrip(current, days, { day = it.toEpochDay() }, { picker = "day" }, dateBounds = dateBounds)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LpButton("Choose date range", { picker = "range" }, variant = LpButtonVariant.Outlined, icon = LpGlyph.Calendar)
        LpButton(localTime.format(timeFormatting), { picker = "time" }, variant = LpButtonVariant.Outlined, icon = LpGlyph.Time,
            actionLabel = "Change time · ${localTime.format(timeFormatting)}")
    }
    if (rangeStart != null && rangeEnd != null) {
        Text("${LocalDate.ofEpochDay(requireNotNull(rangeStart)).format(formatting)} – ${LocalDate.ofEpochDay(requireNotNull(rangeEnd)).format(formatting)}")
    }
    LpZoneSelector(zone, listOf(LpOption("local", "Reporting time zone"), LpOption("utc", "UTC")), { zone = it },
        offsets = if (zone == "local") listOf(LpOption("early", "First occurrence · UTC−07:00"),
            LpOption("late", "Second occurrence · UTC−08:00")) else emptyList(),
        offsetId = offset, onOffset = { offset = it })
    when (picker) {
        "day" -> LpDatePicker(current, { day = it.toEpochDay(); picker = "" }, { picker = "" }, bounds = dateBounds)
        "range" -> LpDateRangePicker(rangeStart?.let(LocalDate::ofEpochDay), rangeEnd?.let(LocalDate::ofEpochDay),
            { start, end -> rangeStart = start.toEpochDay(); rangeEnd = end.toEpochDay(); picker = "" }, { picker = "" }, bounds = dateBounds)
        "time" -> LpTimePicker(localTime, is24, { time = it.hour * 60 + it.minute; picker = "" }, { picker = "" },
            zoneLabel = if (zone == "utc") "UTC" else "Reporting time zone")
    }
}

@Composable
internal fun FieldDemo() {
    var title by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var editor by rememberSaveable { mutableStateOf(false) }
    var validate by rememberSaveable { mutableStateOf(false) }
    LpTextField(title, "Item name", { title = it }, Modifier.fillMaxWidth(),
        error = if (validate && title.isBlank()) "Enter an item name" else null, supportingText = "Visible in Today and Timeline")
    LpTextField(note, "Notes", { note = it }, Modifier.fillMaxWidth(), variant = LpFieldVariant.Notes)
    LpTextField("Sleep", "Search", {}, Modifier.fillMaxWidth(), variant = LpFieldVariant.Search,
        trailingAction = LpAction("Clear search", {}), size = LpSize.Compact)
    LpTextField("Imported", "Source", {}, Modifier.fillMaxWidth(), readOnly = true)
    LpButton("Open form shell", { editor = true; validate = false }, variant = LpButtonVariant.Outlined)
    if (editor) {
        var draft by rememberSaveable { mutableStateOf(title) }
        LpEditorScaffold("Edit item", "November 29", {
            validate = true
            if (draft.isNotBlank()) {
                title = draft
                editor = false
                validate = false
            }
        }, { editor = false; validate = false }, dirty = draft != title) {
            LpTextField(draft, "Item name", { draft = it }, Modifier.fillMaxWidth(),
                error = if (validate && draft.isBlank()) "Enter an item name" else null)
        }
    }
}

@Composable
internal fun ChoiceDemo() {
    var selected by rememberSaveable { mutableStateOf("manual") }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var archived by rememberSaveable { mutableStateOf(false) }
    var answer by rememberSaveable { mutableStateOf<String?>(null) }
    var rating by rememberSaveable { mutableIntStateOf(0) }
    LpSelect("Source", listOf(LpOption("manual", "Manual"), LpOption("import", "Import"), LpOption("sensor", "Sensor", "Unavailable")),
        setOf(selected), expanded, { expanded = it }, { selected = it })
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Yes", "No").forEach { label -> LpChoiceChip(label, answer == label, { answer = label }) }
        LpButton("Clear answer", { answer = null }, variant = LpButtonVariant.Text, enabled = answer != null)
    }
    Text("Energy rating", style = LifePlus.type.control)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..5).forEach { value -> LpChoiceChip(value.toString(), rating == value, { rating = value }) }
    }
    LpSwitchRow("Show archived items", archived, { archived = it }, supportingText = "Archived history stays visible")
    LpSwitchRow("Allow reminders", false, {}, enabled = false, supportingText = "Notifications are turned off")
}

@Composable
internal fun ComposerDemo() {
    var line by rememberSaveable { mutableStateOf(true) }
    var editLine by rememberSaveable { mutableStateOf(false) }
    var amount by rememberSaveable { mutableStateOf("120") }
    var note by rememberSaveable { mutableStateOf("") }
    var restful by rememberSaveable { mutableStateOf(false) }
    LpMealComposer(LpMealDraft("Lunch · November 29", if (line) listOf(LpMealLine("rice", "Rice", "$amount g", "Estimated")) else emptyList()),
        { event ->
            when (event) {
                LpMealEvent.AddLine -> line = true
                is LpMealEvent.EditLine -> editLine = true
                is LpMealEvent.RemoveLine -> line = false
            }
        })
    if (editLine) {
        var draft by rememberSaveable { mutableStateOf(amount) }
        LpDialog("Edit rice", "Apply", { amount = draft; editLine = false }, { editLine = false }) {
            LpNumericField(draft, "Quantity", LpNumericSpec(decimal = false), { draft = it }, unitLabel = "g")
        }
    }
    val session = LpSessionDraft(LpSessionKind.Retrospective, "Sleep session", "7 h 20 min",
        listOf(LpField.Toggle("restful", "Restful sleep"), LpField.Text("notes", "Sleep notes", LpFieldVariant.Notes)),
        mapOf("restful" to LpDraftValue.Toggle(restful), "notes" to LpDraftValue.Text(note)),
        "November 28 at 11:00 PM to November 29 at 6:20 AM · Reporting zone")
    LpSessionComposer(session, emptyMap(), { id, value ->
        if (id == "restful") restful = (value as LpDraftValue.Toggle).checked
        if (id == "notes") note = (value as LpDraftValue.Text).text
    })
}
