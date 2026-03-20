package com.momentum.app.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext

/**
 * Staggered fade-in + slide-up for list items.
 * Applies only on first composition. Items added dynamically after load fade in without stagger.
 *
 * @param index The item's position in the list (used to calculate stagger delay).
 * @param isFirstLoad True on initial screen load; false for dynamically added items.
 */
fun Modifier.staggeredFadeIn(
    index: Int,
    isFirstLoad: Boolean = true,
): Modifier = composed {
    val context = LocalContext.current
    val reduced = remember { MomentumMotion.isReducedMotion(context) }

    val alpha = remember { Animatable(if (reduced) 1f else 0f) }
    val offsetY = remember { Animatable(if (reduced) 0f else 20f) }

    LaunchedEffect(Unit) {
        if (reduced) return@LaunchedEffect
        val delay = if (isFirstLoad) MomentumMotion.staggerDelay(index) else 0
        alpha.animateTo(1f, animationSpec = tween(MomentumMotion.ENTER_DURATION, delayMillis = delay))
    }
    LaunchedEffect(Unit) {
        if (reduced) return@LaunchedEffect
        val delay = if (isFirstLoad) MomentumMotion.staggerDelay(index) else 0
        offsetY.animateTo(0f, animationSpec = tween(MomentumMotion.ENTER_DURATION, delayMillis = delay))
    }

    this.graphicsLayer {
        this.alpha = alpha.value
        translationY = offsetY.value
    }
}

/**
 * Scale-down on press (0.95), spring back to 1.0 on release.
 * Uses a state-driven approach: pointerInput sets pressed state,
 * LaunchedEffect drives the animation. This avoids blocking gesture
 * detection by calling animateTo inside awaitEachGesture.
 * Apply BEFORE .clickable() in the modifier chain.
 */
fun Modifier.bounceOnClick(): Modifier = composed {
    val context = LocalContext.current
    val reduced = remember { MomentumMotion.isReducedMotion(context) }
    if (reduced) return@composed this

    var pressed by remember { mutableStateOf(false) }
    val scale = remember { Animatable(1f) }

    LaunchedEffect(pressed) {
        if (pressed) {
            scale.animateTo(0.95f, animationSpec = tween(80))
        } else {
            scale.animateTo(1f, animationSpec = MomentumMotion.bounceScale)
        }
    }

    this
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
                val up = try {
                    waitForUpOrCancellation()
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                pressed = false
            }
        }
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
}

/**
 * Pulse animation (scale 1.0 → 1.05 → 1.0) when [key] changes.
 */
fun Modifier.pulseOnChange(key: Any?): Modifier = composed {
    val context = LocalContext.current
    val reduced = remember { MomentumMotion.isReducedMotion(context) }

    val scale = remember { Animatable(1f) }
    var isFirstComposition by remember { mutableStateOf(true) }

    LaunchedEffect(key) {
        if (isFirstComposition) { isFirstComposition = false; return@LaunchedEffect }
        if (reduced) return@LaunchedEffect
        scale.animateTo(1.05f, animationSpec = tween(MomentumMotion.PULSE_DURATION / 2))
        scale.animateTo(1f, animationSpec = tween(MomentumMotion.PULSE_DURATION / 2))
    }

    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
