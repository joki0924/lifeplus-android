package com.health.lifeplus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.currentStateAsState
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.health.lifeplus.core.designsystem.*
import java.time.LocalDate
import kotlin.math.roundToInt

internal fun goalScore(counter: Counter, amount: Int): Double = when {
    counter.habit.upperLimit && amount <= counter.goal -> 1.0
    counter.habit.upperLimit -> counter.goal.toDouble() / amount
    counter.goal > 0 -> (amount.toDouble() / counter.goal).coerceIn(0.0, 1.0)
    else -> 0.0
}

@Composable
internal fun Insights(
    entries: List<HealthEntry>, day: LocalDate, counters: List<Counter>, loading: Boolean,
    navigate: (Page) -> Unit, onHabit: (Habit) -> Unit,
) {
    val from = day.minusDays(6)
    val week = entries.filter { it.date in from..day }
    val metrics = counters.flatMap { counter -> week.dailyTotals(counter.habit, from, day).values.map { goalScore(counter, it) } }
    val score = metrics.takeIf { it.isNotEmpty() }?.let { (it.average() * 100).roundToInt() }
    val motion = LifePlus.motion
    val displayed = remember { Animatable(if (motion.reduced) (score ?: 0).toFloat() else 0f) }
    LaunchedEffect(score, motion.reduced) {
        if (score != null) displayed.animateTo(score.toFloat(), motion.transition(motion.count))
    }
    var explain by rememberSaveable { mutableStateOf(false) }
    ScreenHeader("Insights", "Your health analysis\n& recommendations", LpGlyph.Sparkle)
    Spacer(Modifier.height(28.dp))
    GlassSurface(Modifier.fillMaxWidth(), bright = true, padding = PaddingValues(13.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 75.dp).clip(RoundedCornerShape(12.dp))
            .tactileClick("Explain score") { explain = true },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(85.dp, 73.dp), contentAlignment = Alignment.Center) {
                if (LifePlus.colors.dark && !LifePlus.colors.high) {
                    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
                    val glow = if (motion.reduced || !lifecycleState.isAtLeast(Lifecycle.State.RESUMED)) null
                        else rememberInfiniteTransition(label = "Heart glow").animateFloat(
                            initialValue = .48f, targetValue = .68f,
                            animationSpec = infiniteRepeatable(
                                androidx.compose.animation.core.tween(motion.breathe, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                                RepeatMode.Reverse,
                            ),
                            label = "Heart bloom",
                        )
                    Canvas(Modifier.fillMaxSize()) {
                        val radius = size.minDimension * .56f
                        drawCircle(Brush.radialGradient(listOf(Orange.copy(alpha = glow?.value ?: .56f), Color.Transparent), Offset(size.width / 2, size.height / 2), radius), radius)
                    }
                }
                ArtworkIcon(LpGlyph.HeartPulse, Modifier.size(79.dp), accentInk())
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Health Score", color = scenicText(), style = LifePlus.type.control, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (score == null) "—" else displayed.value.roundToInt().toString(),
                        Modifier.clearAndSetSemantics { text = AnnotatedString(score?.toString() ?: "—") },
                        style = LifePlus.type.heroValue, color = accentInk(Aqua),
                    )
                    Text("/ 100", style = LifePlus.type.control, color = scenicText())
                    if (score != null) {
                        val status = when {
                            score >= 75 -> "Good"
                            score >= 50 -> "Fair"
                            else -> "Building"
                        }
                        Box(Modifier.clip(RoundedCornerShape(50)).background(
                            if (LifePlus.colors.dark && !LifePlus.colors.high) Color(0xFF4C6535) else LifePlus.colors.palette.tint,
                        ).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text(status, color = scenicText(), style = LifePlus.type.meta)
                        }
                    }
                }
                Text(if (loading) "Reading your logs…" else if (score == null) "Log an entry to see your score" else "Last 7 days · ${metrics.size} recorded totals",
                    style = LifePlus.type.meta, color = scenicMuted())
            }
        }
    }
    InsightCard("Trend Analysis", trendCopy(counters, entries, day), LpGlyph.Analytics, accentInk()) { navigate(Page.Statistics) }

    SectionLabel("Recommendations for You", LpGlyph.Sparkle, Modifier.padding(top = 3.dp))
    val reviewed = listOf(Habit.Water, Habit.Sleep, Habit.Smoking).mapNotNull { habit -> counters.firstOrNull { it.habit == habit } }
    if (reviewed.isEmpty()) {
        GlassSurface(Modifier.fillMaxWidth()) { Text("Track a habit to see recommendations.", color = scenicMuted()) }
    }
    reviewed.forEachIndexed { index, counter ->
        val todaysEntries = week.filter { it.habit == counter.habit && it.date == day }
        val amount = todaysEntries.total(counter.habit)
        val entryKnown = todaysEntries.isNotEmpty()
        val title = when (counter.habit) {
            Habit.Water -> "Keep your hydration up"
            Habit.Sleep -> "Review your sleep"
            else -> "Check your smoking log"
        }
        val copy = if (!entryKnown) {
            "No entry for ${day.format(java.time.format.DateTimeFormatter.ofPattern("MMM d"))}. Add a log to compare with your goal."
        } else {
            val label = if (counter.habit.upperLimit) "limit" else "goal"
            val remaining = if (!counter.habit.upperLimit && amount < counter.goal) " ${counter.amount(counter.goal - amount)} to go." else ""
            "${counter.amount(amount)} recorded. Your $label is ${counter.amount(counter.goal)}.$remaining"
        }
        InsightCard(title, copy, counter.icon, counterColors[counter.color], counter = counter, entrance = index + 1) { onHabit(counter.habit) }
    }
    if (explain) AlertDialog(
        onDismissRequest = { explain = false }, title = { Text("About the Health Score") },
        text = {
            Text("An average of your recorded daily goal scores for ${periodLabel(from, day)}. Minimum goals count up to 100% of the target. A day at or below a limit counts as 100%. Above a limit, the score is the limit divided by your recorded total. Days without entries are excluded. This is a log summary, not a medical assessment.")
        },
        confirmButton = { GlassTextButton(onClick = { explain = false }) { Text("Done") } },
    )
}

private fun trendCopy(counters: List<Counter>, entries: List<HealthEntry>, day: LocalDate): String {
    val water = counters.firstOrNull { it.habit == Habit.Water } ?: return "Open Statistics to review recorded daily totals."
    val current = entries.dailyTotals(Habit.Water, day.minusDays(6), day).values
    val previous = entries.dailyTotals(Habit.Water, day.minusDays(13), day.minusDays(7)).values
    if (current.size < 3 || previous.size < 3) return "Log water on at least three days in each week to compare weekly averages."
    val before = previous.average()
    val after = current.average()
    val direction = when {
        after > before -> "higher"
        after < before -> "lower"
        else -> "the same"
    }
    return "Water averaged ${water.amount(after.roundToInt())} on ${current.size} recorded days this week, $direction than ${water.amount(before.roundToInt())} on ${previous.size} days the week before."
}

@Composable
private fun InsightCard(
    title: String, copy: String, icon: LpGlyph, tint: Color, counter: Counter? = null, entrance: Int = 0, onOpen: () -> Unit,
) {
    GlassSurface(Modifier.fillMaxWidth().riseIn(entrance), padding = PaddingValues(0.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 66.dp).tactileClick(onClick = onOpen).padding(11.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            if (counter != null) CounterBadge(counter, size = 40)
            else LpIcon(icon, Modifier.size(27.dp), tint = tint)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = scenicText(), style = LifePlus.type.control, fontWeight = FontWeight.SemiBold)
                Text(copy, color = scenicMuted(), style = LifePlus.type.meta)
            }
            LpIcon(LpGlyph.ChevronEnd, Modifier.size(18.dp), tint = scenicText())
        }
    }
}
