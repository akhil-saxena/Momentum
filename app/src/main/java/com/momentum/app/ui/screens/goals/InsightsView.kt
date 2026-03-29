package com.momentum.app.ui.screens.goals

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.model.*
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.charts.*
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils

@Composable
fun InsightsView(
    score: ProductivityScore? = null,
    weeklyTrend: List<WeeklyTrendPoint> = emptyList(),
    goalDistribution: List<GoalDistributionItem> = emptyList(),
    dayOfWeek: List<DayOfWeekPoint> = emptyList(),
    topStreaks: List<Pair<String, Int>> = emptyList(),
    // Per-goal insights
    goals: List<ProjectDashboardItem> = emptyList(),
    selectedGoal: ProjectDashboardItem? = null,
    onGoalSelected: (ProjectDashboardItem?) -> Unit = {},
    goalTrendData: List<DailyTrendPoint> = emptyList(),
    goalHeatmapData: List<DailyTotal> = emptyList(),
    goalStats: GoalStats? = null,
    // Insights v2
    smartInsights: List<InsightCard> = emptyList(),
    completionRate: List<CompletionRatePoint> = emptyList(),
    goalStrength: GoalStrength? = null,
    goalProjection: GoalProjectionInfo? = null,
    modifier: Modifier = Modifier,
) {
    if (weeklyTrend.isEmpty() && smartInsights.isEmpty()) {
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

    // Selected goal color
    val goalColor = selectedGoal?.project?.color?.let {
        try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { null }
    } ?: MaterialTheme.colorScheme.primary

    var showingExplanation by remember { mutableStateOf<String?>(null) }
    var dismissedInsights by remember { mutableStateOf(setOf<String>()) }
    val visibleInsights = smartInsights.filter { it.title !in dismissedInsights }

    if (showingExplanation != null) {
        AlertDialog(
            onDismissRequest = { showingExplanation = null },
            confirmButton = { TextButton(onClick = { showingExplanation = null }) { Text("Got it") } },
            title = { Text(showingExplanation!!) },
            text = {
                Text(when (showingExplanation) {
                    "Goal Strength" -> buildString {
                        append("Goal Strength measures how consistently you work on this goal using exponential smoothing.\n\n")
                        append("How it works:\n")
                        append("• Each day you log, your strength grows\n")
                        append("• Each day you miss, it shrinks — but slowly\n")
                        append("• Recent days count more than older ones\n")
                        append("• Unlike streaks, one missed day doesn't reset everything\n\n")
                        append("Levels:\n")
                        append("• 70%+ = Strong (solid habit)\n")
                        append("• 40-69% = Building (getting there)\n")
                        append("• 10-39% = Fading (needs attention)\n")
                        append("• <10% = New (just starting)\n\n")
                        if (goalStrength != null) {
                            append("This week: ${goalStrength.activeLast7}/7 days active\n")
                            append(goalStrength.reason)
                        }
                    }
                    "Consistency" -> "Percentage of days you logged progress since starting this goal. Higher consistency builds stronger habits."
                    "Best Day" -> "The day of the week where you tend to log the most. Use this to plan your biggest sessions."
                    "Avg/Session" -> "Your average amount logged per active day. This shows your typical session size."
                    "Pace" -> "How close you are to hitting your daily target. 100% means you're on track."
                    "Streak" -> "Your longest consecutive run of days with logged progress. Streaks build momentum."
                    "Progress" -> "How far along you are toward your total target. Keep logging to reach 100%."
                    "Frequency" -> "How often you log progress on average. For goals like reading books, this shows your pace between entries."
                    "Active Days" -> "Total number of days where you logged at least one entry for this goal."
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

            if (visibleInsights.isEmpty() && goals.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = Spacing.xxxl), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(FeatherIcon.resolve("trending-up"), contentDescription = null, modifier = Modifier.size(IconSize.xxl), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            Spacer(Modifier.height(Spacing.md))
                            Text("No insights yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Create a goal and log progress to see insights", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else if (visibleInsights.isEmpty() && goals.isNotEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = Spacing.xxxl), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(FeatherIcon.resolve("trending-up"), contentDescription = null, modifier = Modifier.size(IconSize.xxl), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            Spacer(Modifier.height(Spacing.md))
                            Text("Keep logging", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Log a few more sessions to unlock insights", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (visibleInsights.isNotEmpty()) {
                items(visibleInsights, key = { it.title }) { card ->
                    SwipeDismissInsightCard(
                        card = card,
                        onDismissed = { dismissedInsights = dismissedInsights + card.title },
                    )
                }
            }

        } else {
            // ── Per-goal mode ──

            // Empty state if no data for this goal
            if (goalStrength == null && goalStats == null && goalTrendData.isEmpty() && goalHeatmapData.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = Spacing.xxxl), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(FeatherIcon.resolve("activity"), contentDescription = null, modifier = Modifier.size(IconSize.xxl), tint = goalColor.copy(alpha = 0.5f))
                            Spacer(Modifier.height(Spacing.md))
                            Text("No data yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Log progress on this goal to see analytics", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // 1. Goal Strength card — tappable with explanation
            if (goalStrength != null) {
                item {
                    GoalStrengthCard(
                        strength = goalStrength,
                        accentColor = goalColor,
                        onTap = { showingExplanation = "Goal Strength" },
                    )
                }
            }

            // 1b. Goal Projection card — below strength
            if (goalProjection != null) {
                item {
                    GoalProjectionCard(
                        projection = goalProjection,
                        accentColor = goalColor,
                    )
                }
            }

            // 2. Stat badges (unit-aware)
            if (goalStats != null) {
                item {
                    MomentumCard {
                        val unit = selectedGoal?.project?.unit ?: ""
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            if (goalStats.isTimeBased) {
                                StatBadge("Consistency", "${goalStats.consistencyPercent}%", goalColor, Modifier.weight(1f)) { showingExplanation = "Consistency" }
                                goalStats.bestDay?.let { StatBadge("Best Day", it, goalColor, Modifier.weight(1f)) { showingExplanation = "Best Day" } }
                                StatBadge("Avg/Session", String.format("%.1f", goalStats.avgPerDay) + " $unit", goalColor, Modifier.weight(1f)) { showingExplanation = "Avg/Session" }
                            } else {
                                if (goalStats.progressPercent > 0) {
                                    StatBadge("Progress", "${goalStats.progressPercent}%", goalColor, Modifier.weight(1f)) { showingExplanation = "Progress" }
                                }
                                StatBadge("Active Days", "${goalStats.totalDaysActive}", goalColor, Modifier.weight(1f)) { showingExplanation = "Active Days" }
                                goalStats.bestDay?.let { StatBadge("Best Day", it, goalColor, Modifier.weight(1f)) { showingExplanation = "Best Day" } }
                            }
                        }
                    }
                }
            }

            // 3. Trend line (existing)
            if (goalTrendData.isNotEmpty()) {
                item { TrendLineChart(data = goalTrendData, accentColor = goalColor) }
            }

            // 4. Heatmap (existing)
            if (goalHeatmapData.isNotEmpty()) {
                item {
                    val heatmapStart = selectedGoal.project.startDate
                    val heatmapEnd = (selectedGoal.project.deadline ?: java.time.LocalDate.now().toString())
                    HeatmapGrid(
                        dailyTotals = goalHeatmapData,
                        accentColor = goalColor,
                        startDate = heatmapStart,
                        endDate = heatmapEnd,
                        todayStr = DateUtils.today(),
                    )
                }
            }
        }
    }
}

// ── New composables ──

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeDismissInsightCard(card: InsightCard, onDismissed: () -> Unit) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled) {
                onDismissed()
            }
            false // don't actually dismiss the box — we remove it from the list
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {},
    ) {
        MomentumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.emoji, fontSize = 24.sp)
                Spacer(Modifier.width(Spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(card.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(card.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CompletionRateChart(data: List<CompletionRatePoint>) {
    if (data.isEmpty() || data.all { it.hitRate == 0f }) return
    MomentumCard {
        Text("Target Hit Rate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("% of daily targets met per week", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(Spacing.md))
        Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
            val barWidth = size.width / (data.size * 2f)
            val gap = barWidth
            data.forEachIndexed { i, point ->
                val barHeight = point.hitRate * size.height * 0.85f
                val x = i * (barWidth + gap) + gap / 2
                drawRoundRect(
                    color = Color(0xFF4CAF50),
                    topLeft = Offset(x, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            data.forEach { Text(it.weekLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun GoalStrengthCard(strength: GoalStrength, accentColor: Color, onTap: () -> Unit = {}) {
    MomentumCard(modifier = Modifier.clickable(onClick = onTap)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Circular progress arc
            Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val strokeWidth = 5.dp.toPx()
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
                    drawArc(
                        color = accentColor.copy(alpha = 0.12f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * strength.strengthPercent / 100f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round),
                    )
                }
                Text(
                    "${strength.strengthPercent}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
            }
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text("Goal Strength", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(strength.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Subtle info hint
            Text(
                "?",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .wrapContentSize(Alignment.Center),
            )
        }
    }
}

@Composable
private fun GoalProjectionCard(projection: GoalProjectionInfo, accentColor: Color) {
    val tier = when {
        projection.percentDelta <= 0f -> ProjectionTier.GREEN
        projection.percentDelta <= 0.10f -> ProjectionTier.YELLOW
        projection.percentDelta <= 0.25f -> ProjectionTier.ORANGE
        else -> ProjectionTier.RED
    }

    val chipColor = when (tier) {
        ProjectionTier.GREEN -> Color(0xFF4CAF50)
        ProjectionTier.YELLOW -> Color(0xFFFFC107)
        ProjectionTier.ORANGE -> Color(0xFFFF9800)
        ProjectionTier.RED -> Color(0xFFF44336)
    }

    val chipText = when {
        projection.daysDelta < -1 -> "${-projection.daysDelta} days ahead"
        projection.daysDelta == -1L -> "1 day ahead"
        projection.daysDelta == 0L -> "On track"
        projection.daysDelta == 1L -> "1 day behind"
        else -> "${projection.daysDelta} days behind"
    }

    MomentumCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Calendar icon
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    FeatherIcon.resolve("calendar"),
                    contentDescription = null,
                    modifier = Modifier.size(IconSize.sm),
                    tint = accentColor,
                )
            }
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Projected Completion",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Est. ${projection.projectedDateStr} · Deadline ${projection.deadlineDateStr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    "Pace: ${String.format("%.1f", projection.ratePerDay)} ${projection.unit}/day",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
            // Status chip
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(chipColor.copy(alpha = 0.14f))
                    .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            ) {
                Text(
                    chipText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = chipColor,
                )
            }
        }
    }
}

// ── Existing private composables ──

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

// ── Subtitle builders ──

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
