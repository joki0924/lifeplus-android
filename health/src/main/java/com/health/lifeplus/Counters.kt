package com.health.lifeplus

import androidx.compose.ui.graphics.Color
import com.health.lifeplus.core.designsystem.LpGlyph
import java.text.NumberFormat
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

internal val counterColors = listOf(
    Color(0xFF5BBAFF), Color(0xFF53D3EF), Color(0xFFB8DA66),
    Color(0xFFFFC067), Color(0xFFFF9276), Color(0xFFC59AFB),
)
internal val counterIcons = listOf(LpGlyph.Diary, LpGlyph.Dumbbell, LpGlyph.Meals, LpGlyph.Gamepad, LpGlyph.Star, LpGlyph.More)
internal val counterColorNames = listOf("Blue", "Aqua", "Green", "Amber", "Coral", "Purple")

internal data class Counter(
    val habit: Habit,
    val title: String,
    val goal: Int,
    val unit: String,
    val icon: LpGlyph,
    val color: Int,
    val inWidget: Boolean,
) {
    val step get() = habit.quick

    fun format(amount: Int): String = when (unit) {
        "cups" -> if (habit == Habit.Water) decimal(amount / 250.0) else integer(amount)
        "h" -> durationLabel(amount)
        else -> integer(amount)
    }

    fun amount(amount: Int) = if (unit == "h" || unit.isEmpty()) format(amount) else "${format(amount)} $unit"

}

internal fun integer(value: Int): String = NumberFormat.getIntegerInstance().format(value)
internal fun decimal(value: Double): String = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }.format(value)
internal fun durationLabel(minutes: Int): String = when {
    minutes < 60 -> "$minutes m"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} m"
}

internal fun HealthStore.counter(habit: Habit): Counter {
    val unit = when (habit) {
        Habit.Water -> "cups"
        Habit.Sleep -> "h"
        Habit.Smoking -> ""
        else -> habit.unit
    }
    val title = if (habit == Habit.Smoking) "Cigarettes" else habit.title
    val color = when (habit) {
        Habit.Water -> 0
        Habit.Coffee -> 3
        Habit.Smoking -> 4
        Habit.Steps, Habit.Movement -> 2
        Habit.Sleep -> 5
        else -> 1
    }
    return Counter(
        habit, preferences.getString("name_${habit.name}", title) ?: title, goal(habit),
        preferences.getString("unit_${habit.name}", unit) ?: unit,
        preferences.getString("icon_${habit.name}", null)?.let { name -> LpGlyph.entries.firstOrNull { it.name == name } } ?: habit.icon,
        preferences.getInt("color_${habit.name}", color).coerceIn(counterColors.indices),
        preferences.getBoolean("widget_${habit.name}", habit in listOf(Habit.Water, Habit.Coffee, Habit.Steps)),
    )
}

internal fun HealthStore.saveCounter(counter: Counter) {
    val habit = counter.habit.name
    preferences.edit()
        .putString("name_$habit", counter.title)
        .putInt("goal_$habit", counter.goal)
        .putString("unit_$habit", counter.unit)
        .putString("icon_$habit", counter.icon.name)
        .putInt("color_$habit", counter.color)
        .putBoolean("widget_$habit", counter.inWidget)
        .apply()
}

internal fun counterUnits(habit: Habit) = when (habit) {
    Habit.Water -> listOf("cups", "mL")
    Habit.Sleep -> listOf("h", "min")
    Habit.Smoking -> listOf("", "cigarettes")
    else -> listOf(habit.unit)
}

internal fun sleepMinutes(start: LocalDateTime, end: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()): Int? =
    Duration.between(start.atZone(zone), end.atZone(zone)).toMinutes()
        .takeIf { it in 1..1440 }?.toInt()

internal fun List<HealthEntry>.dailyTotals(habit: Habit, start: LocalDate, end: LocalDate): Map<LocalDate, Int> =
    filter { it.habit == habit && it.date in start..end }.groupBy(HealthEntry::date).mapValues { (_, entries) -> entries.total(habit) }
