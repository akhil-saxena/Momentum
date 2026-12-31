package com.momentum.app.ui.components

import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.AppLook
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.momentum.app.ui.animation.MomentumMotion
import com.momentum.app.ui.theme.Hue
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val SECONDS = 4.4f
private const val COLUMNS = 64
private val PARTY get() = listOf(Hue.Berry, Hue.Sun, Hue.Leaf, Hue.Sky, Hue.Grape)

/**
 * A few seconds of celebration over a whole screen, drawn in the same chunky pixels as the
 * scene at the top of Today: balloons, drifting confetti and a pair of birds on a light
 * screen, fireworks on a dark one. It takes no touches and leaves the screen as it found it.
 *
 * @param onStart Called once as it begins, for a sound.
 * @param onFinish Called when it is over, so the caller can stop showing it.
 */
@Composable
fun PixelCelebration(visible: Boolean, onFinish: () -> Unit, onStart: () -> Unit = {}) {
    if (!visible) return
    val context = LocalContext.current
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        onStart()
        // With animations turned off on the phone there is nothing to show.
        if (!MomentumMotion.isReducedMotion(context)) {
            val began = withFrameNanos { it }
            while (t < SECONDS) t = withFrameNanos { (it - began) / 1e9f }
        }
        onFinish()
    }
    if (AppLook.classic) {
        PaperConfetti(t)
        return
    }
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val ink = lerp(Hue.Leaf, Color(0xFF172E42), 0.45f)
    val spark = Color(0xFFFFFEF8)
    Canvas(Modifier.fillMaxSize()) {
        val px = size.width / COLUMNS
        val rows = ceil(size.height / px).toInt()
        // Everything fades out together over the last second.
        val out = ((SECONDS - t) / 1f).coerceIn(0f, 1f)
        fun cell(x: Int, y: Int, color: Color, w: Int = 1, h: Int = 1) {
            if (y >= rows || x >= COLUMNS || x + w <= 0 || y + h <= 0) return
            drawRect(color.copy(alpha = color.alpha * out), Offset(x * px, y * px), Size(w * px + 0.6f, h * px + 0.6f))
        }

        if (dark) {
            // Rockets climb from the foot of the screen and burst into a double ring of
            // sparks that spreads, sags and fades.
            listOf(14 to 0.20f, 46 to 0.28f, 30 to 0.14f, 20 to 0.40f, 50 to 0.46f).forEachIndexed { i, (fx, high) ->
                val burstY = (rows * high).roundToInt()
                val color = PARTY[i % PARTY.size]
                val age = t - i * 0.55f
                val rise = 0.45f
                if (age in 0f..rise) {
                    val y = (rows * 0.92f + (burstY - rows * 0.92f) * (age / rise)).roundToInt()
                    cell(fx, y, color)
                    cell(fx, y + 1, color.copy(alpha = 0.5f))
                    cell(fx, y + 2, color.copy(alpha = 0.25f))
                } else if (age > rise && age < rise + 1.8f) {
                    val p = (age - rise) / 1.8f
                    val spread = 11f * (1f - (1f - p) * (1f - p))
                    for (k in 0 until 18) {
                        val angle = (2 * PI * k / 18).toFloat()
                        val radius = if (k % 2 == 0) spread else spread * 0.55f
                        val x = (fx + cos(angle) * radius).roundToInt()
                        val y = (burstY + sin(angle) * radius + p * p * 5f).roundToInt()
                        cell(x, y, (if (k % 3 == 0) spark else color).copy(alpha = 1f - p))
                    }
                    if (p < 0.25f) cell(fx, burstY, spark.copy(alpha = 1f - p * 4f))
                    // Embers blink where the burst was.
                    if (p > 0.45f) for (k in 0 until 5) {
                        if (sin(t * 22f + k * 2.3f + i) > 0.3f) {
                            cell(fx + (k * 5) % 9 - 4, burstY + (k * 3) % 6 - 1 + (p * 4f).roundToInt(), color.copy(alpha = (1f - p) * 0.9f))
                        }
                    }
                }
            }
        } else {
            // Balloons let go from the foot of the screen, each with a highlight and a string.
            listOf(10, 22, 34, 46, 56).forEachIndexed { i, startX ->
                val age = t - i * 0.22f
                if (age <= 0f) return@forEachIndexed
                val x = startX + (sin(age * 2.2f + i) * 1.6f).roundToInt()
                val y = (rows * 0.98f - age * (rows * 0.24f + i * 1.5f)).roundToInt()
                val color = PARTY[i % PARTY.size]
                cell(x, y, color, w = 4, h = 4)
                cell(x + 1, y - 1, color, w = 2)
                cell(x, y, lerp(color, Color.White, 0.55f))
                cell(x + 1, y + 4, color, w = 2)
                cell(x + 1 + (if ((age * 4f).toInt() % 2 == 0) 0 else 1), y + 5, ink.copy(alpha = 0.6f))
                cell(x + 2, y + 6, ink.copy(alpha = 0.45f))
                cell(x + 1 + (if ((age * 4f).toInt() % 2 == 0) 1 else 0), y + 7, ink.copy(alpha = 0.3f))
            }
            // Confetti drifts down the whole width.
            for (k in 0 until 26) {
                val age = t - (k % 9) * 0.16f
                if (age <= 0f) continue
                val x = (k * 23) % COLUMNS + (sin(age * 3f + k) * 1.5f).roundToInt()
                val y = (-2 + age * (rows * 0.16f + (k % 5) * 2.2f)).roundToInt()
                cell(x, y, PARTY[k % PARTY.size], w = if (k % 3 == 0) 2 else 1)
            }
            // Two birds cross near the top, wings beating, as they do over the header.
            val wingsUp = (t * 4f).toInt() % 2 == 0
            listOf(0f to 6, 7f to 9).forEach { (lag, row) ->
                val x = (t * 17f - lag).roundToInt() - 4
                cell(x, row, ink)
                val wing = if (wingsUp) row - 1 else row + 1
                cell(x - 1, wing, ink); cell(x + 1, wing, ink)
            }
        }
    }
}

/** The classic look's celebration: slips of paper in its pastels, tumbling down the page. */
@Composable
private fun PaperConfetti(t: Float) {
    val party = PARTY
    Canvas(Modifier.fillMaxSize()) {
        val out = ((SECONDS - t) / 1.2f).coerceIn(0f, 1f)
        for (k in 0 until 70) {
            val age = t - (k % 14) * 0.09f
            if (age <= 0f) continue
            // Each slip has its own place, speed and turn, worked out from its number.
            val seat = ((k * 37) % 100) / 100f
            val fall = 0.24f + ((k * 13) % 10) * 0.022f
            val x = size.width * seat + sin(age * 2.4f + k) * 14.dp.toPx()
            val y = -20.dp.toPx() + size.height * fall * age
            if (y > size.height) continue
            val w = (6 + k % 4).dp.toPx()
            val h = (if (k % 3 == 0) 6 else 11).dp.toPx()
            rotate(degrees = age * (90f + (k * 29) % 160) * (if (k % 2 == 0) 1 else -1), pivot = Offset(x, y)) {
                // Turning over as it falls: seen edge-on, a slip is thin.
                val thin = 0.25f + 0.75f * kotlin.math.abs(cos(age * 3f + k))
                drawRoundRect(
                    color = party[k % party.size].copy(alpha = out),
                    topLeft = Offset(x - w * thin / 2, y - h / 2),
                    size = Size(w * thin, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5.dp.toPx()),
                )
            }
        }
    }
}
