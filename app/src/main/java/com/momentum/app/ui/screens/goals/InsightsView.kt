package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.*
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.charts.*
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing

@Composable
fun InsightsView(
    score: ProductivityScore?,
    weeklyTrend: List<WeeklyTrendPoint>,
    goalDistribution: List<GoalDistributionItem>,
    dayOfWeek: List<DayOfWeekPoint>,
    topStreaks: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
) {
    if (score == null && weeklyTrend.isEmpty()) {
        // Empty state
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    FeatherIcon.resolve("trending-up"),
                    contentDescription = null,
                    modifier = Modifier.size(IconSize.xxl),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    "Start logging to see your analytics",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "Your productivity insights will appear here",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.lg, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        if (score != null) {
            item { ProductivityScoreCard(score = score) }
        }
        if (weeklyTrend.isNotEmpty()) {
            item { WeeklyBarChart(data = weeklyTrend) }
        }
        if (goalDistribution.size > 1) {
            item { GoalBreakdownChart(data = goalDistribution) }
        }
        if (dayOfWeek.isNotEmpty()) {
            item { DayOfWeekChart(data = dayOfWeek) }
        }
        if (topStreaks.isNotEmpty()) {
            item {
                MomentumCard {
                    Text(
                        "Active Streaks",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    topStreaks.forEach { (name, streak) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "$streak days",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
