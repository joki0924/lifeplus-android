package com.health.lifeplus

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.health.lifeplus.core.designsystem.LpGlyph
import com.health.lifeplus.core.designsystem.LpMetric
import java.time.LocalDate
import java.time.LocalTime
import java.time.LocalDateTime

internal enum class Habit(
    val title: String, val unit: String, val goal: Int, val quick: Int,
    val metric: LpMetric, val icon: LpGlyph, val initiallyTracked: Boolean = true,
    val upperLimit: Boolean = false,
) {
    Water("Water", "mL", 2000, 250, LpMetric.Hydration, LpGlyph.Hydration),
    Coffee("Coffee", "cups", 4, 1, LpMetric.Meals, LpGlyph.Cup, upperLimit = true),
    Steps("Steps", "steps", 8000, 1000, LpMetric.Movement, LpGlyph.Movement),
    Reading("Reading", "min", 30, 5, LpMetric.Generic, LpGlyph.Diary),
    Meals("Meals", "meals", 3, 1, LpMetric.Meals, LpGlyph.Meals, false),
    Movement("Movement", "min", 30, 10, LpMetric.Movement, LpGlyph.Movement, false),
    Sleep("Sleep", "min", 480, 60, LpMetric.Sleep, LpGlyph.Sleep),
    Screen("Screen time", "min", 120, 15, LpMetric.Phone, LpGlyph.Screen, false, true),
    Care("Personal care", "sessions", 1, 1, LpMetric.PersonalCare, LpGlyph.PersonalCare, false),
    Smoking("Smoking", "cigarettes", 0, 1, LpMetric.Smoking, LpGlyph.Smoking, true, true);

    fun amount(value: Int): String = if (this == Sleep || this == Screen) {
        when {
            value % 60 == 0 -> "${value / 60} h"
            value < 60 -> "$value min"
            else -> "${value / 60} h ${value % 60} min"
        }
    } else "$value $unit"
}

internal data class HealthEntry(
    val id: Long, val habit: Habit, val date: LocalDate, val time: LocalTime,
    val amount: Int, val note: String, val start: LocalDateTime? = null,
)

internal val dashboardOrder = listOf(Habit.Water, Habit.Coffee, Habit.Smoking, Habit.Steps, Habit.Sleep, Habit.Reading) +
    Habit.entries.filter { it !in setOf(Habit.Water, Habit.Coffee, Habit.Smoking, Habit.Steps, Habit.Sleep, Habit.Reading) }

internal class HealthStore(
    context: Context, database: String = "health.db", preferenceName: String = "health_settings",
) : SQLiteOpenHelper(context, database, null, 2) {
    val preferences = context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE entries (
                id INTEGER PRIMARY KEY, habit TEXT NOT NULL, day TEXT NOT NULL,
                time TEXT NOT NULL, amount INTEGER NOT NULL, note TEXT NOT NULL, start TEXT
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX entry_day ON entries(day, time)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("ALTER TABLE entries ADD COLUMN start TEXT")
    }

    fun getEntry(id: Long): HealthEntry? =
        readableDatabase.query("entries", null, "id = ?", arrayOf(id.toString()), null, null, null)
            .use { if (it.moveToFirst()) it.entry() else null }

    private fun android.database.Cursor.entry() = HealthEntry(
        getLong(0), Habit.valueOf(getString(1)), LocalDate.parse(getString(2)), LocalTime.parse(getString(3)),
        getInt(4), getString(5), getString(6)?.let(LocalDateTime::parse),
    )

    fun entries(from: LocalDate, through: LocalDate = from): List<HealthEntry> =
        readableDatabase.query(
            "entries", null, "day BETWEEN ? AND ?", arrayOf(from.toString(), through.toString()),
            null, null, "day DESC, time DESC, id DESC",
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.entry())
                }
            }
        }

    fun save(entry: HealthEntry): Long {
        val values = ContentValues().apply {
            put("habit", entry.habit.name)
            put("day", entry.date.toString())
            put("time", entry.time.toString())
            put("amount", entry.amount)
            put("note", entry.note)
            put("start", entry.start?.toString())
        }
        if (entry.id == 0L) return writableDatabase.insertOrThrow("entries", null, values)
        check(writableDatabase.update("entries", values, "id = ?", arrayOf(entry.id.toString())) == 1)
        return entry.id
    }

    fun delete(id: Long) {
        writableDatabase.delete("entries", "id = ?", arrayOf(id.toString()))
    }

    fun tracked(habit: Habit) = preferences.getBoolean("track_${habit.name}", habit.initiallyTracked)
    fun goal(habit: Habit) = preferences.getInt("goal_${habit.name}", habit.goal)
    fun track(habit: Habit, tracked: Boolean) {
        preferences.edit().putBoolean("track_${habit.name}", tracked).apply()
    }
    fun setGoal(habit: Habit, goal: Int) {
        preferences.edit().putInt("goal_${habit.name}", goal).apply()
    }
}

internal fun HealthStore.goalMet(habit: Habit, entries: List<HealthEntry>): Boolean? {
    val relevant = entries.filter { it.habit == habit }
    if (relevant.isEmpty()) return null
    val total = relevant.sumOf { it.amount.toLong() }
    return if (habit.upperLimit) total <= goal(habit) else total >= goal(habit)
}

internal fun List<HealthEntry>.total(habit: Habit) =
    filter { it.habit == habit }.sumOf { it.amount.toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

internal fun HealthStore.changeCounter(habit: Habit, day: LocalDate, delta: Int): (() -> Unit)? {
    if (delta > 0) {
        val id = save(HealthEntry(0, habit, day, LocalTime.now(), delta, ""))
        return { delete(id) }
    }
    val database = writableDatabase
    var remaining = -delta
    val edited = mutableListOf<Pair<HealthEntry, HealthEntry>>()
    database.beginTransaction()
    try {
        for (entry in entries(day).filter { it.habit == habit && it.amount > 0 && it.start == null }) {
            val taken = minOf(remaining, entry.amount)
            val updated = entry.copy(amount = entry.amount - taken)
            save(updated)
            edited.add(entry to updated)
            remaining -= taken
            if (remaining == 0) break
        }
        database.setTransactionSuccessful()
    } finally {
        database.endTransaction()
    }
    if (edited.isEmpty()) return null
    return {
        database.beginTransaction()
        try {
            edited.forEach { (original, updated) ->
                if (getEntry(original.id) == updated) save(original)
            }
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }
}
