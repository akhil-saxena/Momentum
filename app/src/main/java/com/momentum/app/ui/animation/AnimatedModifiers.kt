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
import androidx.compose.runtime.mutableFloatStateOf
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
 * Scale down on press, spring back on release. Lightweight — no coroutines.
 */
fun Modifier.bounceOnClick(): Modifier = composed {
    val scale = remember { mutableFloatStateOf(1f) }

    this
        .graphicsLayer {
            scaleX = scale.floatValue
            scaleY = scale.floatValue
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                scale.floatValue = 0.96f
                val up = waitForUpOrCancellation()
                scale.floatValue = 1f
            }
        }
}

