package com.momentum.app.ui.animation

import com.momentum.app.ui.theme.Hue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A small burst of dots flying outward, played once each time [active] turns true: the little
 * cheer when a task or habit is ticked off. It draws outside its own bounds, so place it over
 * the check it celebrates, not inside anything that clips.
 *
 * Nothing plays on first appearance (a list of already-finished items stays still), nor when
 * the system's animations are turned off.
 *
 * @param color Main colour of the dots; every other dot is [accent].
 */
@Composable
fun SparkleBurst(
    active: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    accent: Color = Hue.Sun,
) {
    val context = LocalContext.current
    val reduced = remember { MomentumMotion.isReducedMotion(context) }
    val progress = remember { Animatable(1f) }
    var seen by remember { mutableStateOf(false) }

    LaunchedEffect(active) {
        if (seen && active && !reduced) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
        seen = true
    }

    Canvas(modifier) {
        val p = progress.value
        if (p >= 1f) return@Canvas
        val centre = Offset(size.width / 2, size.height / 2)
        val from = size.minDimension * 0.42f
        val to = size.minDimension * 0.95f
        val reach = from + (to - from) * p
        val dots = 8
        for (i in 0 until dots) {
            val angle = (2 * PI * i / dots - PI / 2).toFloat()
            val long = i % 2 == 0
            drawCircle(
                color = (if (long) color else accent).copy(alpha = 1f - p),
                radius = (if (long) 2.6.dp else 2.dp).toPx() * (1f - p * 0.6f),
                center = centre + Offset(cos(angle), sin(angle)) * (if (long) reach else reach * 0.82f),
            )
        }
    }
}
