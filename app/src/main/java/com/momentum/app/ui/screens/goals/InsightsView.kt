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
import com.momentum.app.util.TimeOfDay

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
        // Empty state — inviting CTA
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = Spacing.xxl),
            ) {
                Icon(
                    FeatherIcon.resolve("trending-up"),
                    contentDescription = null,
                    modifier = Modifier.size(IconSize.xxl),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                )
                Spacer(Modifier.height(Spacing.md))
                Text(
                    "Your insights are waiting",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    "Log a few sessions and we'll show you trends, streaks, and your best days — all in one place.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    // Compute contextual subtitles
    val weeklySubtitle = buildWeeklySubtitle(weeklyTrend)
    val bestDaySubtitle = buildBestDaySubtitle(dayOfWeek)
    val goalBreakdownSubtitle = buildGoalBreakdownSubtitle(goalDistribution)
    val streakSubtitle = buildStreakSubtitle(topStreaks)
    val timeHint = TimeOfDay.current().motivationalHint

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.lg, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        // Time-of-day context line
        item {
            Text(
                timeHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (score != null) {
            item { ProductivityScoreCard(score = score) }
        }
        if (weeklyTrend.isNotEmpty()) {
            item {
                Column {
                    WeeklyBarChart(data = weeklyTrend)
                    if (weeklySubtitle != null) {
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            weeklySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = Spacing.sm),
                        )
                    }
                }
            }
        }
        if (goalDistribution.size > 1) {
            item {
                Column {
                    GoalBreakdownChart(data = goalDistribution)
                    if (goalBreakdownSubtitle != null) {
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            goalBreakdownSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = Spacing.sm),
                        )
                    }
                }
            }
        }
        if (dayOfWeek.isNotEmpty()) {
            item {
                Column {
                    DayOfWeekChart(data = dayOfWeek)
                    if (bestDaySubtitle != null) {
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            bestDaySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = Spacing.sm),
                        )
                    }
                }
            }
        }
        if (topStreaks.isNotEmpty()) {
            item {
                MomentumCard {
                    Text(
                        "Active Streaks",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (streakSubtitle != null) {
                        Text(
                            streakSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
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
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Contextual subtitle builders ────────────────────────────────────

private fun buildWeeklySubtitle(data: List<WeeklyTrendPoint>): String? {
    if (data.size < 2) return null
    val current = data.last().totalLogged
    val previous = data[data.size - 2].totalLogged
    if (previous <= 0) return null
    val changePercent = ((current - previous) / previous * 100).toInt()
    return when {
        changePercent > 0 -> "You logged $changePercent% more this week"
        changePercent < 0 -> "Down ${-changePercent}% from last week"
        else -> "Holding steady week over week"
    }
}

private fun buildBestDaySubtitle(data: List<DayOfWeekPoint>): String? {
    if (data.isEmpty()) return null
    val best = data.maxByOrNull { it.avgLogged } ?: return null
    if (best.avgLogged <= 0) return null
    return "Your best day is ${best.dayName} — plan big sessions then"
}

private fun buildGoalBreakdownSubtitle(data: List<GoalDistributionItem>): String? {
    if (data.isEmpty()) return null
    val top = data.maxByOrNull { it.percentage } ?: return null
    val pct = (top.percentage * 100).toInt()
    return "${top.name} gets the most attention at $pct%"
}

private fun buildStreakSubtitle(data: List<Pair<String, Int>>): String? {
    if (data.isEmpty()) return null
    val longest = data.maxByOrNull { it.second } ?: return null
    return "Keep going! Your longest streak is ${longest.second} days"
}
