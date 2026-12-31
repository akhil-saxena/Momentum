package com.momentum.app.ui.screens.goals

import com.momentum.app.ui.theme.barTrack
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.animation.MomentumMotion
import com.momentum.app.ui.animation.pulseOnChange
import com.momentum.app.ui.theme.ComponentSize

/**
 * Animated circular progress indicator with center text.
 * Draws a track arc behind an animated foreground arc representing progress.
 *
 * @param progress value between 0f and 1f
 * @param color the foreground arc color
 * @param centerText large text displayed in the center (e.g. "75%")
 * @param centerSubtext smaller text below the center text (e.g. "75 / 100 hours")
 */
@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = ComponentSize.progressRingSize,
    strokeWidth: Dp = ComponentSize.progressRingStroke,
    centerText: String = "",
    centerSubtext: String = "",
    centerTextStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.headlineMedium,
) {
    val trackColor = MaterialTheme.colorScheme.barTrack
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(progress) {
        animatedProgress.animateTo(
            targetValue = progress.coerceIn(0f, 1f),
            animationSpec = MomentumMotion.progressFill,
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .pulseOnChange(progress),
        contentAlignment = Alignment.Center,
    ) {
        val progressPercent = "${(progress * 100).toInt()}% complete"
        Canvas(modifier = Modifier.fillMaxSize().semantics { contentDescription = progressPercent }) {
            val stroke = strokeWidth.toPx()
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)

            // Track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            // Progress (animated)
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress.value,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (centerText.isNotBlank()) {
                Text(
                    text = centerText,
                    style = centerTextStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (centerSubtext.isNotBlank()) {
                Text(
                    text = centerSubtext,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
