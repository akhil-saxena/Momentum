package com.momentum.app.ui.components.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.app.data.model.ProductivityScore
import com.momentum.app.data.model.ScoreTrend
import com.momentum.app.ui.animation.animateCountUp
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.MomentumColors
import com.momentum.app.ui.theme.Spacing

private val WarningOrange = Color(0xFFFF9800)

@Composable
fun ProductivityScoreCard(score: ProductivityScore, modifier: Modifier = Modifier) {
    val scoreColor = when {
        score.score > 70 -> MomentumColors.Success
        score.score >= 40 -> WarningOrange
        else -> MaterialTheme.colorScheme.error
    }

    // Animated score counter
    val animatedScore = animateCountUp(score.score.toFloat(), durationMs = 800)

    MomentumCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Productivity Score", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Spacing.xs))
                val (arrow, trendColor) = when (score.trend) {
                    ScoreTrend.UP -> "\u2191" to MomentumColors.Success
                    ScoreTrend.DOWN -> "\u2193" to MaterialTheme.colorScheme.error
                    ScoreTrend.STABLE -> "\u2192" to MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(
                    "$arrow ${score.trend.name.lowercase().replaceFirstChar { it.uppercase() }} vs last week",
                    style = MaterialTheme.typography.bodySmall,
                    color = trendColor,
                )
            }

            // Circular progress ring with animated score number
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(72.dp)) {
                    val strokeWidth = 6.dp.toPx()
                    val arcSize = size.minDimension - strokeWidth
                    val topLeft = androidx.compose.ui.geometry.Offset(strokeWidth / 2, strokeWidth / 2)

                    // Background ring
                    drawArc(
                        color = scoreColor.copy(alpha = 0.15f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = androidx.compose.ui.geometry.Size(arcSize, arcSize),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    // Foreground arc (animated via score fraction)
                    val sweep = (animatedScore / 100f) * 360f
                    drawArc(
                        color = scoreColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = androidx.compose.ui.geometry.Size(arcSize, arcSize),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
                Text(
                    "${animatedScore.toInt()}",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = scoreColor,
                )
            }
        }

        Spacer(Modifier.height(Spacing.md))

        // Breakdown badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            ScoreBadge(
                label = "Consistency ${(score.consistency * 100).toInt()}%",
                modifier = Modifier.weight(1f),
            )
            ScoreBadge(
                label = "Pace ${(score.pace * 100).toInt()}%",
                modifier = Modifier.weight(1f),
            )
            ScoreBadge(
                label = "Streak ${score.bestStreak}d",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ScoreBadge(label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(6.dp),
            )
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
