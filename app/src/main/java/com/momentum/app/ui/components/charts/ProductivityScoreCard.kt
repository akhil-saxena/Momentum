package com.momentum.app.ui.components.charts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.momentum.app.data.model.ProductivityScore
import com.momentum.app.data.model.ScoreTrend
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.MomentumColors
import com.momentum.app.ui.theme.Spacing

@Composable
fun ProductivityScoreCard(score: ProductivityScore, modifier: Modifier = Modifier) {
    MomentumCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Productivity Score", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    "${score.consistencyPercent}% consistent \u00b7 ${score.bestStreak} day streak",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${score.score}",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(Spacing.xs))
                val (arrow, color) = when (score.trend) {
                    ScoreTrend.UP -> "\u2191" to MomentumColors.Success
                    ScoreTrend.DOWN -> "\u2193" to MaterialTheme.colorScheme.error
                    ScoreTrend.STABLE -> "\u2192" to MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(arrow, fontSize = 24.sp, color = color)
            }
        }
    }
}

private val ProductivityScore.consistencyPercent: Int
    get() = (consistency * 100).toInt()
