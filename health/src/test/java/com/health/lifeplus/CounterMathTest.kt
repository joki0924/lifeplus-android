package com.health.lifeplus

import com.health.lifeplus.core.designsystem.LpGlyph
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class CounterMathTest {
    @Test
    fun waterCupsUseStoredMillilitersAndKeepFractionalServings() {
        val counter = Counter(Habit.Water, "Water", 2000, "cups", LpGlyph.Hydration, 0, true)
        assertEquals("4", counter.format(1000))
        assertEquals("8 cups", counter.amount(2000))
        assertEquals(decimal(0.5), counter.format(125))
    }

    @Test
    fun goalScoresRespectUpperLimitsAndNeverExceedOne() {
        val water = Counter(Habit.Water, "Water", 2000, "cups", LpGlyph.Hydration, 0, true)
        val smoking = Counter(Habit.Smoking, "Cigarettes", 5, "", LpGlyph.Smoking, 4, false)
        assertEquals(0.5, goalScore(water, 1000), 0.001)
        assertEquals(1.0, goalScore(water, 3000), 0.001)
        assertEquals(1.0, goalScore(smoking, 5), 0.001)
        assertEquals(0.5, goalScore(smoking, 10), 0.001)
        assertEquals(1.0, goalScore(smoking.copy(goal = 0), 0), 0.001)
        assertEquals(0.0, goalScore(smoking.copy(goal = 0), 1), 0.001)
    }

    @Test
    fun overnightSleepUsesElapsedTimeAcrossDaylightSavingChange() {
        val start = LocalDateTime.of(2025, 3, 8, 22, 0)
        val end = LocalDateTime.of(2025, 3, 9, 6, 0)
        val zone = ZoneId.of("America/Los_Angeles")
        assertEquals(420, sleepMinutes(start, end, zone))
        assertNull(sleepMinutes(end, start, zone))
        assertNull(sleepMinutes(start, end.plusDays(1), zone))
    }

    @Test
    fun dailyTotalsKeepMissingDaysSeparateFromRecordedZero() {
        val day = LocalDate.of(2025, 11, 10)
        val entries = listOf(
            HealthEntry(1, Habit.Water, day, LocalTime.NOON, 250, ""),
            HealthEntry(2, Habit.Water, day, LocalTime.NOON, 500, ""),
            HealthEntry(3, Habit.Water, day.minusDays(2), LocalTime.NOON, 0, ""),
            HealthEntry(4, Habit.Steps, day.minusDays(1), LocalTime.NOON, 2000, ""),
        )
        val totals = entries.dailyTotals(Habit.Water, day.minusDays(2), day)
        assertEquals(mapOf(day to 750, day.minusDays(2) to 0), totals)
        assertFalse(totals.containsKey(day.minusDays(1)))
    }
}
