package com.momentum.app.ui.animation

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext

/**
 * Centralized motion presets for the Momentum app.
 * All animation specs and timing constants live here for consistency.
 */
object MomentumMotion {

    // -- Duration constants (ms) --
    const val ENTER_DURATION = 300
    const val EXIT_DURATION = 200
    const val STAGGER_PER_ITEM_MS = 40
    const val STAGGER_CAP_MS = 400
    const val PULSE_DURATION = 400

    // -- Spring specs --

    /** For progress bars and rings — bouncy fill. */
    val progressFill = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow,
    )

    /** For checkmarks, FABs, badges — overshoot bounce. */
    val bounce = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    /** For bounceOnClick scale — quick snap-back. */
    val bounceScale = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    /**
     * Returns the stagger delay in milliseconds for the given item [index].
     * Capped at [STAGGER_CAP_MS] to prevent long waits on large lists.
     */
    fun staggerDelay(index: Int): Int {
        if (index < 0) return 0
        return (index * STAGGER_PER_ITEM_MS).coerceAtMost(STAGGER_CAP_MS)
    }

    /**
     * Returns true when the user has disabled animations in system settings.
     * Compose animations do NOT automatically honor ANIMATOR_DURATION_SCALE,
     * so callers must check this and snap when true.
     */
    fun isReducedMotion(context: Context): Boolean {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        return scale == 0f
    }
}

/**
 * Animated counter that tweens from old value to new value.
 * On configuration change (rotation), snaps to current value via rememberSaveable.
 *
 * @param targetValue The number to animate towards.
 * @param durationMs Animation duration in milliseconds.
 * @return The current animated value.
 */
@Composable
fun animateCountUp(targetValue: Float, durationMs: Int = 600): Float {
    val context = LocalContext.current
    val reduced = remember { MomentumMotion.isReducedMotion(context) }

    var lastSaved by rememberSaveable { mutableFloatStateOf(0f) }
    val animatable = remember { Animatable(lastSaved) }

    LaunchedEffect(targetValue) {
        if (reduced) {
            animatable.snapTo(targetValue)
        } else {
            animatable.animateTo(targetValue, animationSpec = tween(durationMs))
        }
        lastSaved = targetValue
    }

    return animatable.value
}
