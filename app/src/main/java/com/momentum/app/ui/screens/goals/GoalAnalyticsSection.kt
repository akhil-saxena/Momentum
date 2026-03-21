package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.model.DailyTrendPoint
import com.momentum.app.data.model.GoalStats
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.charts.HeatmapGrid
import com.momentum.app.ui.components.charts.TrendLineChart
import com.momentum.app.ui.theme.Spacing

@Composable
fun GoalAnalyticsSection(
    trendData: List<DailyTrendPoint>,
    heatmapData: List<DailyTotal>,
    stats: GoalStats?,
    accentColor: Color,
    todayStr: String,
    goalStartDate: String? = null,
    goalDeadline: String? = null,
    modifier: Modifier = Modifier,
) {
    if (trendData.isEmpty() && heatmapData.isEmpty() && stats == null) return

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        // Inline header
        Text(
            "Analytics",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )

        // Stats summary — shown first as a compact highlighted card
        if (stats != null) {
            MomentumCard {
                // Contextual headline
                val consistencyText = "You've been ${stats.consistencyPercent}% consistent over ${stats.totalDaysActive} days"
                Text(
                    consistencyText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = accentColor,
                )
                Spacer(Modifier.height(Spacing.sm))

                // Compact stats row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    StatBadge(
                        label = "Consistency",
                        value = "${stats.consistencyPercent}%",
                        accentColor = accentColor,
                        modifier = Modifier.weight(1f),
                    )
                    stats.bestDay?.let { day ->
                        StatBadge(
                            label = "Best Day",
                            value = day,
                            accentColor = accentColor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    StatBadge(
                        label = "Avg/Day",
                        value = String.format("%.1f", stats.avgPerDay),
                        accentColor = accentColor,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Trend line
        if (trendData.isNotEmpty()) {
            TrendLineChart(data = trendData, accentColor = accentColor)
        }

        // Heatmap
        if (heatmapData.isNotEmpty()) {
            HeatmapGrid(
                dailyTotals = heatmapData,
                accentColor = accentColor,
                startDate = goalStartDate,
                endDate = goalDeadline,
                todayStr = todayStr,
            )
        }
    }
}

@Composable
private fun StatBadge(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(
                color = accentColor.copy(alpha = 0.08f),
                shape = RoundedCornerShape(8.dp),
            )
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accentColor,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
