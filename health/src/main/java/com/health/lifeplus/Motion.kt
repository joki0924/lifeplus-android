package com.health.lifeplus

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import com.health.lifeplus.core.designsystem.LifePlus
import com.health.lifeplus.core.designsystem.LpMotion

internal fun motionReduced(appPreference: Boolean, animatorScale: Float): Boolean =
    appPreference || animatorScale <= 0f

@Composable
internal fun systemMotionDisabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    val key = Settings.Global.ANIMATOR_DURATION_SCALE
    fun isDisabled() = motionReduced(false, Settings.Global.getFloat(resolver, key, 1f))
    var disabled by remember(resolver) { mutableStateOf(isDisabled()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { disabled = isDisabled() }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(key), false, observer)
        disabled = isDisabled()
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return disabled
}

internal fun AnimatedContentTransitionScope<*>.slideFade(
    motion: LpMotion, direction: Int, vertical: Boolean = false,
): ContentTransform = with(motion) {
    if (reduced) return@with (EnterTransition.None togetherWith ExitTransition.None).using(null)
    val enterSlide = if (vertical) slideInVertically(transition(routeEnter)) { it * direction / 3 }
        else slideInHorizontally(transition(routeEnter)) { it * direction / 13 }
    val exitSlide = if (vertical) slideOutVertically(transition(routeExit)) { -it * direction / 3 }
        else slideOutHorizontally(transition(routeExit)) { -it * direction / 16 }
    (fadeIn(transition(routeEnter)) + enterSlide togetherWith fadeOut(transition(routeExit)) + exitSlide)
        .using(SizeTransform(clip = true) { _, _ -> transition(routeEnter) })
}

internal fun navigationDirection(from: Page, to: Page): Int {
    // A detail page enters from the end and returns toward its parent tab.
    val order = listOf(Page.Today, Page.Statistics, Page.Insights, Page.Widgets, Page.Sleep, Page.Edit, Page.Items, Page.Reminders)
    return if (order.indexOf(to) >= order.indexOf(from)) 1 else -1
}

@Composable
internal fun layoutMotionSign(): Int = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

@Composable
internal fun MotionValue(label: String, order: Long, color: Color, style: TextStyle) {
    val motion = LifePlus.motion
    AnimatedContent(
        targetState = label to order,
        transitionSpec = { slideFade(motion, if (targetState.second >= initialState.second) 1 else -1, vertical = true) },
        label = "Value change",
    ) { (shown, _) ->
        Text(shown, if (shown == label) Modifier else Modifier.clearAndSetSemantics { }, color = color, style = style)
    }
}

@Composable
internal fun Modifier.riseIn(index: Int): Modifier {
    val motion = LifePlus.motion
    val progress = remember { Animatable(if (motion.reduced) 1f else 0f) }
    LaunchedEffect(motion.reduced) {
        progress.animateTo(1f, motion.transition(motion.routeEnter, index.coerceAtMost(6) * motion.stagger))
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = 7 * density * (1f - progress.value)
    }
}

@Composable
internal fun Modifier.movingIndicator(trackWidth: Dp, slot: Int, slots: Int): Modifier {
    val width = trackWidth / slots
    val position = animateDpAsState(width * slot, LifePlus.motion.settle(), label = "Selected pill position")
    return offset { IntOffset(position.value.roundToPx(), 0) }.width(width)
}

@Composable
internal fun Modifier.pressScale(pressed: Boolean, amount: Float = .975f): Modifier {
    val motion = LifePlus.motion
    val scale = animateFloatAsState(
        if (pressed && !motion.reduced) amount else 1f,
        if (pressed) motion.transition(motion.press) else motion.settle(Spring.StiffnessMediumLow),
        label = "Press scale",
    )
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

@Composable
internal fun Modifier.tactileClick(onClickLabel: String? = null, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    return clickable(source, ripple(), role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
        .pressScale(pressed)
}

/** A fading-out page can still draw, but only the current page accepts input. */
internal fun Modifier.outgoingLayer(outgoing: Boolean): Modifier {
    if (!outgoing) return this
    return clearAndSetSemantics { }.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}
