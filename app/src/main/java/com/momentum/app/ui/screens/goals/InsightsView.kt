package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.model.*
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.charts.*
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import com.momentum.app.util.TimeOfDay

@Composable
fun InsightsView(
    score: ProductivityScore?,
    weeklyTrend: List<WeeklyTrendPoint>,
    goalDistribution: List<GoalDistributionItem>,
    dayOfWeek: List<DayOfWeekPoint>,
    topStreaks: List<Pair<String, Int>>,
    // Per-goal insights
    goals: List<ProjectDashboardItem> = emptyList(),
    selectedGoal: ProjectDashboardItem? = null,
    onGoalSelected: (ProjectDashboardItem?) -> Unit = {},
    goalTrendData: List<DailyTrendPoint> = emptyList(),
    goalHeatmapData: List<DailyTotal> = emptyList(),
    goalStats: GoalStats? = null,
    modifier: Modifier = Modifier,
) {
    if (score == null && weeklyTrend.isEmpty()) {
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

    val weeklySubtitle = buildWeeklySubtitle(weeklyTrend)
    val bestDaySubtitle = buildBestDaySubtitle(dayOfWeek)
    val goalBreakdownSubtitle = buildGoalBreakdownSubtitle(goalDistribution)
    val streakSubtitle = buildStreakSubtitle(topStreaks)
    val timeHint = TimeOfDay.current().motivationalHint

    // Selected goal color
    val goalColor = selectedGoal?.project?.color?.let {
        try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { null }
    } ?: MaterialTheme.colorScheme.primary

    var showingExplanation by remember { mutableStateOf<String?>(null) }

    if (showingExplanation != null) {
        AlertDialog(
            onDismissRequest = { showingExplanation = null },
            confirmButton = { TextButton(onClick = { showingExplanation = null }) { Text("Got it") } },
            title = { Text(showingExplanation!!) },
            text = {
                Text(when (showingExplanation) {
                    "Consistency" -> "Percentage of days you logged progress since starting this goal. Higher consistency builds stronger habits."
                    "Best Day" -> "The day of the week where you tend to log the most. Use this to plan your biggest sessions."
                    "Avg/Day" -> "Your average amount logged per active day. This shows your typical session size."
                    "Pace" -> "How close you are to hitting your daily target. 100% means you're on track."
                    "Streak" -> "Your longest consecutive run of days with logged progress. Streaks build momentum."
                    "Progress" -> "How far along you are toward your total target. Keep logging to reach 100%."
                    "Frequency" -> "How often you log progress on average. For goals like reading books, this shows your pace."
                    "Active Days" -> "Total number of days where you logged at least one entry for this goal."
                    "Avg/Session" -> "Your average amount logged per active day. This shows your typical session size."
                    else -> ""
                })
            },
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.sm, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        // Goal filter chips
        if (goals.isNotEmpty()) {
            item {
                val chipListState = rememberLazyListState()
                val selectedIndex = if (selectedGoal == null) 0
                    else goals.indexOfFirst { it.project.id == selectedGoal.project.id } + 1
                LaunchedEffect(selectedIndex) {
                    chipListState.animateScrollToItem(selectedIndex.coerceAtLeast(0))
                }
                LazyRow(
                    state = chipListState,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    item {
                        MomentumChip(
                            selected = selectedGoal == null,
                            onClick = { onGoalSelected(null) },
                            label = "Overview",
                            leadingIcon = FeatherIcon.resolve("layers"),
                        )
                    }
                    items(goals, key = { it.project.id }) { goal ->
                        val chipColor = try {
                            Color(android.graphics.Color.parseColor(goal.project.color))
                        } catch (_: Exception) { null }
                        MomentumChip(
                            selected = selectedGoal?.project?.id == goal.project.id,
                            onClick = { onGoalSelected(goal) },
                            label = goal.project.name,
                            leadingIcon = FeatherIcon.resolve(goal.project.icon),
                            accentColor = chipColor,
                        )
                    }
                }
            }
        }

        if (selectedGoal == null) {
            // ── Overview mode ──
            if (score != null) {
                item { ProductivityScoreCard(score = score) }
            }
            if (weeklyTrend.isNotEmpty()) {
                item {
                    Column {
                        WeeklyBarChart(data = weeklyTrend)
                        weeklySubtitle?.let {
                            Spacer(Modifier.height(Spacing.xs))
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = Spacing.sm))
                        }
                    }
                }
            }
            if (goalDistribution.size > 1) {
                item {
                    Column {
                        GoalBreakdownChart(data = goalDistribution)
                        goalBreakdownSubtitle?.let {
                            Spacer(Modifier.height(Spacing.xs))
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = Spacing.sm))
                        }
                    }
                }
            }
            if (dayOfWeek.isNotEmpty()) {
                item {
                    Column {
                        DayOfWeekChart(data = dayOfWeek)
                        bestDaySubtitle?.let {
                            Spacer(Modifier.height(Spacing.xs))
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = Spacing.sm))
                        }
                    }
                }
            }
            if (topStreaks.isNotEmpty()) {
                item {
                    MomentumCard {
                        Text("Active Streaks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        streakSubtitle?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(Spacing.sm))
                        topStreaks.forEach { (name, streak) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(name, style = MaterialTheme.typography.bodyMedium)
                                Text(if (streak == 1) "1 day" else "$streak days", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        } else {
            // ── Per-goal mode ──
            if (goalStats != null) {
                item {
                    MomentumCard {
                        // Headline adapts to unit type
                        val headline = if (goalStats.isTimeBased) {
                            "You've been ${goalStats.consistencyPercent}% consistent over ${goalStats.totalDaysActive} ${if (goalStats.totalDaysActive == 1) "day" else "days"}"
                        } else if (goalStats.progressPercent > 0) {
                            "${goalStats.progressPercent}% complete — logged every ${String.format("%.0f", goalStats.avgFrequencyDays)} ${if (goalStats.avgFrequencyDays.toInt() == 1) "day" else "days"}"
                        } else {
                            "${goalStats.totalDaysActive} ${if (goalStats.totalDaysActive == 1) "day" else "days"} of activity"
                        }
                        Text(headline, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = goalColor)

                        // Pace status for count-based goals
                        goalStats.paceStatus?.let {
                            Spacer(Modifier.height(Spacing.xs))
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Spacer(Modifier.height(Spacing.sm))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            if (goalStats.isTimeBased) {
                                // Time-based: Consistency, Best Day, Avg/Day
                                StatBadge("Consistency", "${goalStats.consistencyPercent}%", goalColor, Modifier.weight(1f)) { showingExplanation = "Consistency" }
                                goalStats.bestDay?.let { StatBadge("Best Day", it, goalColor, Modifier.weight(1f)) { showingExplanation = "Best Day" } }
                                StatBadge("Avg/Session", String.format("%.1f", goalStats.avgPerDay), goalColor, Modifier.weight(1f)) { showingExplanation = "Avg/Day" }
                            } else {
                                // Count-based: Progress, Frequency, Total Active
                                if (goalStats.progressPercent > 0) {
                                    StatBadge("Progress", "${goalStats.progressPercent}%", goalColor, Modifier.weight(1f)) { showingExplanation = "Progress" }
                                }
                                if (goalStats.avgFrequencyDays > 0) {
                                    StatBadge("Frequency", "Every ${String.format("%.0f", goalStats.avgFrequencyDays)}d", goalColor, Modifier.weight(1f)) { showingExplanation = "Frequency" }
                                }
                                StatBadge("Active Days", "${goalStats.totalDaysActive}", goalColor, Modifier.weight(1f)) { showingExplanation = "Active Days" }
                            }
                        }
                    }
                }
            }
            if (goalTrendData.isNotEmpty()) {
                item { TrendLineChart(data = goalTrendData, accentColor = goalColor) }
            }
            if (goalHeatmapData.isNotEmpty()) {
                item {
                    HeatmapGrid(
                        dailyTotals = goalHeatmapData,
                        accentColor = goalColor,
                        startDate = selectedGoal.project.startDate,
                        endDate = selectedGoal.project.deadline,
                        todayStr = DateUtils.today(),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, accentColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .background(
                color = accentColor.copy(alpha = 0.08f),
                shape = RoundedCornerShape(8.dp),
            )
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accentColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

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
    val best = data.maxByOrNull { it.avgLogged } ?: return null
    if (best.avgLogged <= 0) return null
    return "Your best day is ${best.dayName} — plan big sessions then"
}

private fun buildGoalBreakdownSubtitle(data: List<GoalDistributionItem>): String? {
    val top = data.maxByOrNull { it.percentage } ?: return null
    return "${top.name} gets the most attention at ${(top.percentage * 100).toInt()}%"
}

private fun buildStreakSubtitle(data: List<Pair<String, Int>>): String? {
    val longest = data.maxByOrNull { it.second } ?: return null
    return "Keep going! Your longest streak is ${longest.second} ${if (longest.second == 1) "day" else "days"}"
}
