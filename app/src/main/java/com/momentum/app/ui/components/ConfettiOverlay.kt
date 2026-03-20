package com.momentum.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(
    val x: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val rotation: Float,
    val wobble: Float,
)

private val CONFETTI_COLORS = listOf(
    Color(0xFFE88D9B), Color(0xFF7C6CF7), Color(0xFF4CAF82),
    Color(0xFFF0A050), Color(0xFF89CFF0), Color(0xFFFFB347),
    Color(0xFFE06B63), Color(0xFFD4A843), Color(0xFFCB99C9),
)

/**
 * Full-screen confetti celebration animation drawn on a [Canvas].
 * Particles fall and fade out over ~2.5 seconds, then [onFinish] is called.
 *
 * @param visible When true, the animation plays; when false, nothing is rendered.
 * @param onFinish Callback invoked after the animation completes.
 * @param onStart Callback invoked when the animation begins.
 */
@Composable
fun ConfettiOverlay(
    visible: Boolean,
    onFinish: () -> Unit,
    onStart: () -> Unit = {},
) {
    if (!visible) return

    val particles = remember {
        List(40) {
            Particle(
                x = Random.nextFloat(),
                speed = 200f + Random.nextFloat() * 300f,
                size = 6f + Random.nextFloat() * 8f,
                color = CONFETTI_COLORS.random(),
                rotation = Random.nextFloat() * 360f,
                wobble = Random.nextFloat() * 50f,
            )
        }
    }

    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        onStart()
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2500, easing = LinearEasing),
        )
        delay(200)
        onFinish()
    }

    Canvas(modifier = Modifier.fillMaxSize().semantics { contentDescription = "Celebration animation" }) {
        val w = size.width
        val h = size.height
        val t = progress.value

        particles.forEach { p ->
            val y = t * p.speed * 3f
            val xOffset = sin(t * 10f + p.wobble) * p.wobble
            val px = p.x * w + xOffset
            val py = y - h * 0.2f
            val alpha = (1f - t).coerceIn(0f, 1f)

            if (py in -p.size..h + p.size) {
                rotate(degrees = p.rotation + t * 360f, pivot = Offset(px, py)) {
                    drawRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(px - p.size / 2, py - p.size / 2),
                        size = Size(p.size, p.size * 0.6f),
                    )
                }
            }
        }
    }
}
