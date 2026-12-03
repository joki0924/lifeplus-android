package com.health.lifeplus

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class HealthAppTest {
    @get:Rule val compose = createAndroidComposeRule<HealthActivity>()

    @Test
    fun allSixScreensAreReachable() {
        compose.onNodeWithText("My Health").assertIsDisplayed()
        compose.onNodeWithText("Reading").performScrollTo().performClick()
        compose.onNodeWithText("Edit Counter").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Sleep").performScrollTo().performClick()
        compose.onNodeWithText("Sleep Period").assertIsDisplayed()
        compose.onNodeWithText("Stats").performClick()
        compose.onNodeWithText("Statistics").assertIsDisplayed()
        compose.onNodeWithText("Insights").performClick()
        compose.onNodeWithText("Health Score").assertIsDisplayed()
        compose.onNodeWithText("Me").performClick()
        compose.onNodeWithText("Widgets & Settings").assertIsDisplayed()
        compose.onNodeWithText("App Settings").performClick()
        compose.onNodeWithText("Appearance").assertIsDisplayed()
    }

    @Test
    fun recordsSurviveDatabaseReopenAndCanBeCorrectedAndDeleted() {
        val context = compose.activity.applicationContext
        val date = LocalDate.of(2000, 1, 2)
        val draft = HealthEntry(0L, Habit.Water, date, LocalTime.of(8, 15), 250, "Test entry")
        val id = HealthStore(context).use { it.save(draft) }
        try {
            HealthStore(context).use { store ->
                assertEquals(draft.copy(id = id), store.entries(date).single { it.id == id })
                store.save(draft.copy(id = id, amount = 500))
                assertEquals(500, store.entries(date).single { it.id == id }.amount)
                store.delete(id)
                assertFalse(store.entries(date).any { it.id == id })
            }
        } finally {
            HealthStore(context).use { it.delete(id) }
        }
    }
}
