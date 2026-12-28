package com.momentum.app.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.animation.core.spring
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Staggered fade-in with slide-up. Only animates first 8 items — rest appear instantly.
 */
fun Modifier.staggeredFadeIn(index: Int): Modifier = composed {
    // Skip animation for items beyond the first 8 (they're offscreen anyway)
    if (index >= 8) return@composed this

    val context = LocalContext.current
    val reduced = remember { MomentumMotion.isReducedMotion(context) }
    if (reduced) return@composed this

    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(12f) }

    LaunchedEffect(Unit) {
        val delay = index * 30 // 30ms per item, fast
        alpha.animateTo(1f, animationSpec = tween(200, delayMillis = delay))
    }
    LaunchedEffect(Unit) {
        val delay = index * 30
        offsetY.animateTo(0f, animationSpec = tween(200, delayMillis = delay))
    }

    this.graphicsLayer {
        this.alpha = alpha.value
        this.translationY = offsetY.value
    }
}

/**
 * Subtle pulse when the observed key changes.
 */
fun Modifier.pulseOnChange(key: Any?): Modifier = composed {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(key) {
        if (key != null) {
            scale.animateTo(1.05f, animationSpec = tween(150))
            scale.animateTo(1f, animationSpec = tween(150))
        }
    }
    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * Compresses the element while it is pressed and springs it back on release.
 * A quick tap still plays the full press-and-release, so the response is always visible.
 *
 * @param pressedScale Scale while pressed: about 0.94 for buttons, 0.98 for large cards.
 */
fun Modifier.bounceOnClick(pressedScale: Float = 0.94f): Modifier = composed {
    val context = LocalContext.current
    val reduced = remember { MomentumMotion.isReducedMotion(context) }
    if (reduced) return@composed this

    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .pointerInput(pressedScale) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                scope.launch { scale.animateTo(pressedScale, tween(90)) }
                waitForUpOrCancellation()
                scope.launch {
                    scale.animateTo(pressedScale, tween(60))
                    scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f))
                }
            }
        }
}
