package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.model.DailyTrendPoint
import com.momentum.app.data.model.GoalStats
import com.momentum.app.ui.components.CollapsibleSection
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
    if (trendData.isEmpty() && heatmapData.isEmpty()) return

    CollapsibleSection(title = "Analytics", count = 0, expanded = true) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            if (trendData.isNotEmpty()) {
                TrendLineChart(data = trendData, accentColor = accentColor)
            }

            if (heatmapData.isNotEmpty()) {
                HeatmapGrid(
                    dailyTotals = heatmapData,
                    accentColor = accentColor,
                    startDate = goalStartDate,
                    endDate = goalDeadline,
                    todayStr = todayStr,
                )
            }

            if (stats != null) {
                MomentumCard {
                    Text("Statistics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(Spacing.sm))
                    StatsRow("Consistency", "${stats.consistencyPercent}%")
                    stats.bestDay?.let { StatsRow("Best Day", it) }
                    StatsRow("Avg / Active Day", String.format("%.1f", stats.avgPerDay))
                    StatsRow("Days Active", "${stats.totalDaysActive}")
                }
            }
        }
    }
}

@Composable
private fun StatsRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
