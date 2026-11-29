@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.health.lifeplus.catalog

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*

@Composable
internal fun ButtonDemo() {
    var selected by rememberSaveable { mutableStateOf(false) }
    var pressed by rememberSaveable { mutableIntStateOf(0) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LpButtonVariant.entries.forEach { variant ->
            LpButton(variant.name, { pressed++ }, variant = variant, icon = LpGlyph.Add)
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LpSize.entries.forEach { size -> LpButton(size.name, { pressed++ }, size = size) }
        LpButton("Disabled", {}, enabled = false)
        LpButton("Saving", {}, busyLabel = "Saving sample")
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LpIconButton(LpGlyph.Add, "Add sample", { pressed++ })
        LpIconButton(LpGlyph.Remove, "Remove sample", { pressed++ }, variant = LpIconVariant.Outlined)
        LpIconButton(LpGlyph.Reminders, "Toggle sample reminder", { selected = !selected },
            variant = LpIconVariant.Toggle, selected = selected)
        LpIconButton(LpGlyph.Time, "Check status", {}, variant = LpIconVariant.Tonal, busyLabel = "Checking status")
        LpIconButton(LpGlyph.Lock, "Unavailable action", {}, enabled = false)
    }
    Text("Actions triggered: $pressed", style = LifePlus.type.meta)
}

@Composable
internal fun CardDemo() {
    var selected by rememberSaveable { mutableStateOf(false) }
    LpMetricCard("Water", LpValue.Known("750\u00a0mL"), LpMetric.Hydration, Modifier.fillMaxWidth(),
        supportingText = "Goal · 1,500 mL", progress = {
            LpLinearProgress("Daily goal", LpProgress.Fraction(.5f, "50%"))
        })
    LpMetricCard("Steps", LpValue.Known("0 recorded"), LpMetric.Movement, size = LpSize.Compact,
        supportingText = "Manual", status = "Verified")
    LpMetricCard("Sleep", LpValue.Missing("No entry"), LpMetric.Sleep, size = LpSize.Large,
        variant = LpMetricCardVariant.Selectable, selected = selected, onSelect = { selected = it })
    LpMetricCard("Phone use", LpValue.Partial("38 min", "Partial · 8 hours observed"), LpMetric.Phone)
    LpMetricCard("Private sample", LpValue.Redacted("Private entry"), LpMetric.PersonalCare)
}

@Composable
internal fun HeroDemo(showNoGoals: Boolean = true) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var met by rememberSaveable { mutableIntStateOf(3) }
    var commit by rememberSaveable { mutableIntStateOf(0) }
    LpDailyHero("Sunday, November 29", "Good morning", met, 4, 1,
        listOf(LpGoalRow("water", "Water", "At least 750 mL", "Goal met", LpTone.Success),
            LpGoalRow("sleep", "Sleep", "At least 7 h", "Unknown")), expanded, { expanded = it },
        confirmedGoalChangeId = if (commit == 0) null else commit.toString())
    LpButton("Simulate a confirmed goal change", {
        met = if (met >= 4) 3 else 4
        commit++
    }, variant = LpButtonVariant.Outlined)
    if (showNoGoals) {
        LpDailyHero("Monday, November 30", "Good morning", 0, 0, 0, emptyList(), false, {},
            size = LpSize.Compact, onSetup = LpAction("Set up goals", {}))
    }
}

@Composable
internal fun QuickDemo() {
    var total by rememberSaveable { mutableIntStateOf(0) }
    var event by rememberSaveable { mutableIntStateOf(0) }
    var demoState by rememberSaveable { mutableStateOf("ready") }
    val state = when (demoState) {
        "pending" -> LpWrite.Pending("Adding water", 2, true)
        "failed" -> LpWrite.Rejected("Could not add 250 mL", "Retry water log")
        else -> LpWrite.Idle
    }
    if (demoState == "ready" && total > 0) Text("Sample total updates in memory", style = LifePlus.type.meta)
    LpQuickLog("Water", "Today", LpValue.Known("$total\u00a0mL"), "250 mL", {
        total += 250
        demoState = "ready"
    }, variant = LpQuickVariant.PlusMinus, family = LpMetric.Hydration, writeState = state,
        onRemove = LpAction("Remove the last 250 mL of water", { total -= 250 }, total >= 250),
        onRetry = { total += 250; demoState = "ready" }, actionLabel = "Add 250 milliliters of water for today")
    LpQuickLog("Personal care", "November 28", LpValue.Known("$event recorded"), "Log event", { event++ },
        variant = LpQuickVariant.Event, family = LpMetric.PersonalCare, size = LpSize.Compact)
    FlowRow {
        LpButton("Show pending", { demoState = "pending" }, variant = LpButtonVariant.Text)
        LpButton("Show failure", { demoState = "failed" }, variant = LpButtonVariant.Text)
    }
}

@Composable
internal fun ProgressDemo() {
    LpLinearProgress("Goal", LpProgress.Fraction(1.25f, "125%", "Goal exceeded · 125%"))
    LpLinearProgress("Import", LpProgress.Fraction(.72f, "72%"), variant = LpProgressVariant.Task, size = LpSize.Compact)
    LpLinearProgress("Phone use coverage", LpProgress.Coverage(listOf(
        LpCoverageSegment(.05f, .45f, "9:00 AM to noon"),
        LpCoverageSegment(.55f, .85f, "2:00 to 5:00 PM · Partial", partial = true),
    ), "6 h observed"), variant = LpProgressVariant.Coverage, size = LpSize.Large, metricFamily = LpMetric.Phone)
    LpLinearProgress("Import", LpProgress.Pending("Importing"), variant = LpProgressVariant.Task)
    LpLinearProgress("Steps", LpProgress.Missing("Unknown"))
}

@Composable
internal fun RingDemo() {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LpProgressRing(LpProgress.Fraction(.35f, "35%"), size = LpSize.Compact)
        LpProgressRing(LpProgress.Partial(.65f, "65%", "Partial coverage"), metricFamily = LpMetric.Phone)
        LpProgressRing(LpProgress.Missing("No entry"), size = LpSize.Large)
    }
}

@Composable
internal fun ReminderDemo() {
    var snoozed by rememberSaveable { mutableStateOf(false) }
    LpReminderCard(LpReminderPresentation("Water reminder", "Hydration goal · Daily", if (snoozed) "4:15 PM" else "4:00 PM",
        if (snoozed) "Snoozed" else "Scheduled", LpTone.Info), actions = listOf(LpAction("Snooze 15 minutes", { snoozed = true })))
    LpReminderCard(LpReminderPresentation("Stretch break", "After prolonged sitting", "Unavailable", "Paused",
        disabledReason = "Notifications are turned off"), size = LpSize.Compact)
    LpStreakCard("Logging streak", "November 23–29", LpValue.Known("7 days"),
        milestone = LpMilestone("Seven days logged", eligible = true))
    LpStreakCard("Goal streak", "November 26–29", LpValue.Known("4 days"), size = LpSize.Compact)
}
