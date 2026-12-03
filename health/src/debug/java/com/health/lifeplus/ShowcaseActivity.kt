package com.health.lifeplus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Debug-only screenshot launcher. It never reads or modifies the user's health store. */
class ShowcaseActivity : ComponentActivity() {
    private val selected = mutableStateOf(Page.Today to "")
    private val day = LocalDate.of(2025, 11, 10)
    private val store by lazy { HealthStore(applicationContext, "showcase.db", "showcase_prefs") }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        select(intent)
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { seed() }
            setContent {
                val (page, token) = selected.value
                key(page, token) {
                    HealthApp(store, page, day, LocalTime.of(10, 24), ::updateBars) { displayed ->
                        android.util.Log.i("LifePlusShowcase", "Rendered ${displayed.name} $token")
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        select(intent)
    }

    private fun select(intent: Intent) {
        val page = Page.entries.firstOrNull { it.name.equals(intent.getStringExtra("screen"), ignoreCase = true) } ?: Page.Today
        selected.value = page to intent.getStringExtra("capture").orEmpty()
    }

    private fun seed() {
        if (store.preferences.getBoolean("seeded", false)) return
        val week = mapOf(
            Habit.Water to listOf(1250, 1500, 1500, 1000, 1750, 1250, 1000),
            Habit.Coffee to listOf(2, 2, 3, 2, 2, 3, 2),
            Habit.Steps to listOf(5900, 6840, 8000, 5480, 7200, 6340, 3860),
            Habit.Sleep to listOf(390, 490, 450, 305, 470, 414, 440),
            Habit.Smoking to listOf(4, 3, 4, 3, 4, 3, 3),
            Habit.Reading to listOf(30, 35, 40, 30, 30, 30, 20),
        )
        val database = store.writableDatabase
        database.beginTransaction()
        try {
            database.delete("entries", null, null)
            week.forEach { (habit, values) ->
                values.forEachIndexed { index, amount ->
                    val date = day.minusDays(6 - index.toLong())
                    val time = if (habit == Habit.Sleep) LocalTime.of(6, 0) else LocalTime.of(9, 0)
                    val start = if (habit == Habit.Sleep) date.atTime(time).minusMinutes(amount.toLong()) else null
                    store.save(HealthEntry(0L, habit, date, time, amount, "", start))
                }
            }
            for (index in 7L..13L) {
                store.save(HealthEntry(0L, Habit.Water, day.minusDays(index), LocalTime.NOON, 1000, ""))
            }
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
        store.setGoal(Habit.Smoking, 5)
        store.preferences.edit().putBoolean("widget_private", false).putBoolean("seeded", true).apply()
    }
}
