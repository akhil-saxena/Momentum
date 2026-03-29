package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.StrokeCap
import com.momentum.app.ui.components.charts.TrendLineChart
import com.momentum.app.ui.components.charts.HeatmapGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.GoalProjectionInfo
import com.momentum.app.data.model.LogEntity
import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.data.model.ProjectionTier
import com.momentum.app.ui.components.AnimatedProgressBar
import com.momentum.app.ui.components.ConfettiOverlay
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumDivider
import com.momentum.app.ui.components.StreakCelebrationDialog
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumMiniCard
import com.momentum.app.ui.components.MomentumSectionHeader
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.screens.logs.EditLogModal
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.momentumTopAppBarColors
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.animation.animateCountUp
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.HapticUtils
import com.momentum.app.util.ShareUtils
import com.momentum.app.util.formatNum

/**
 * Detail screen for a single goal showing overall progress ring, today's stats,
 * milestones, recent logs, and linked tasks. Provides quick-log functionality
 * via a bottom sheet and supports timer-based logging.
 *
 * @param onNavigateBack called to return to the goals dashboard
 * @param onNavigateToEdit called with the project ID to open the edit-goal screen
 * @param onNavigateToLogs called with the project ID to view full log history
 * @param onNavigateToTasks called with the project ID to navigate to the tasks tab
 * @param onNavigateToAddMilestone called with (projectId, unit) to open the add-milestone screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToEdit: (String) -> Unit = {},
    onNavigateToLogs: (String) -> Unit = {},
    onNavigateToTasks: (String) -> Unit = {},
    onNavigateToInsights: (String) -> Unit = {},
    onNavigateToTasksFiltered: (String) -> Unit = {},
    onNavigateToAddMilestone: (String, String) -> Unit = { _, _ -> },
    viewModel: GoalDetailViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView("GoalDetailScreen") }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    // Refresh data when returning from edit/add screens
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val project by viewModel.project.collectAsState()
    val todayStats by viewModel.todayStats.collectAsState()
    val totalLogged by viewModel.totalLogged.collectAsState()
    val recentLogs by viewModel.recentLogs.collectAsState()
    val milestones by viewModel.milestones.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val showConfetti by viewModel.showConfetti.collectAsState()
    val lastLogResult by viewModel.lastLogResult.collectAsState()
    val trendData by viewModel.trendData.collectAsState()
    val heatmapData by viewModel.heatmapData.collectAsState()
    val goalStats by viewModel.goalStats.collectAsState()
    val goalStrength by viewModel.goalStrength.collectAsState()
    val goalProjection by viewModel.goalProjection.collectAsState()
    val personalBest by viewModel.personalBestAmount.collectAsState()
    val maxAllowable by viewModel.maxAllowable.collectAsState()
    val streak by viewModel.streak.collectAsState()
    val streakMilestone by viewModel.streakMilestone.collectAsState()

    var showLogModal by remember { mutableStateOf(false) }
    var showingExplanation by remember { mutableStateOf<String?>(null) }
    var prefilledLogAmount by remember { mutableStateOf<Double?>(null) }
    var editingLog by remember { mutableStateOf<LogEntity?>(null) }
    var editingMilestone by remember { mutableStateOf<MilestoneEntity?>(null) }
    // showCreateTaskDialog removed — navigates to Tasks tab instead

    val snackbarHostState = remember { SnackbarHostState() }

    // Snackbar + haptic on log result
    LaunchedEffect(lastLogResult) {
        val result = lastLogResult ?: return@LaunchedEffect
        HapticUtils.success(context)
        viewModel.soundManager.play(SoundEvent.GOAL_LOGGED)
        val msg = if (result.dailyTargetHit) {
            "Daily target hit! Logged ${formatNum(result.amount)} ${result.unit}"
        } else {
            "Logged ${formatNum(result.amount)} ${result.unit}"
        }
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        viewModel.clearLogResult()
    }

    // Personal best snackbar
    LaunchedEffect(personalBest) {
        val amount = personalBest ?: return@LaunchedEffect
        HapticUtils.success(context)
        snackbarHostState.showSnackbar(
            "\u2B50 Personal best! ${formatNum(amount)} ${project?.unit ?: ""} today",
            duration = SnackbarDuration.Short,
        )
        viewModel.clearPersonalBest()
    }

    val p = project
    if (p == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val projectColor = try {
        Color(android.graphics.Color.parseColor(p.color))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val progress = if ((p.totalTarget ?: 0.0) > 0) {
        (totalLogged / (p.totalTarget ?: 0.0)).toFloat().coerceIn(0f, 1f)
    } else 0f

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                colors = momentumTopAppBarColors(),
                title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val iconColor = try {
                                Color(android.graphics.Color.parseColor(p.color))
                            } catch (_: Exception) { MaterialTheme.colorScheme.primary }
                            Icon(
                                imageVector = FeatherIcon.resolve(p.icon),
                                contentDescription = "${p.name} icon",
                                tint = iconColor,
                                modifier = Modifier.size(IconSize.lg),
                            )
                            Spacer(Modifier.width(Spacing.sm))
                            Text(p.name, style = MaterialTheme.typography.titleLarge)
                        }
                    },
                    navigationIcon = {
                        MomentumIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            onClick = onNavigateBack,
                            contentDescription = "Navigate back",
                        )
                    },
                    actions = {
                        MomentumIconButton(
                            icon = FeatherIcon.resolve("share"),
                            onClick = {
                                ShareUtils.shareGoalProgress(
                                    context = context,
                                    name = p.name,
                                    totalLogged = totalLogged,
                                    totalTarget = p.totalTarget,
                                    unit = p.unit,
                                    streak = streak,
                                    startDate = p.startDate,
                                    deadline = p.deadline,
                                    milestonesDone = milestones.count { it.status == "completed" },
                                    milestonesTotal = milestones.size,
                                )
                            },
                            contentDescription = "Share",
                        )
                        MomentumIconButton(
                            icon = Icons.Outlined.Edit,
                            onClick = { onNavigateToEdit(p.id) },
                            contentDescription = "Edit goal",
                        )
                    },
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .fadingEdges(),
                contentPadding = PaddingValues(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                // 1. Progress Ring
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        ProgressRing(
                            progress = progress,
                            color = projectColor,
                            centerText = if ((p.totalTarget ?: 0.0) > 0) {
                                val animatedPercent = animateCountUp(progress * 100f)
                                "${animatedPercent.toInt()}%"
                            } else formatNum(totalLogged),
                            centerSubtext = if ((p.totalTarget ?: 0.0) > 0) "${formatNum(totalLogged)} / ${formatNum((p.totalTarget ?: 0.0))} ${p.unit}" else "${p.unit} logged",
                        )
                    }
                }

                // 2. Today Card — compact with progress bar
                item {
                    MomentumCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Today", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            val statsText = if (todayStats.required > 0) {
                                "${formatNum(todayStats.logged)} / ${formatNum(todayStats.required)} ${p.unit}"
                            } else if (todayStats.logged > 0) {
                                "${formatNum(todayStats.logged)} ${p.unit} logged"
                            } else {
                                "No target set"
                            }
                            Text(
                                statsText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        // Only show progress bar when there's a daily target
                        if (todayStats.required > 0) {
                            Spacer(Modifier.height(Spacing.sm))
                            val todayProgress = (todayStats.logged / todayStats.required).toFloat().coerceIn(0f, 1f)
                            AnimatedProgressBar(
                                progress = todayProgress,
                                color = projectColor,
                            )
                            if (todayStats.remaining > 0) {
                                Spacer(Modifier.height(Spacing.xs))
                                Text(
                                    "${formatNum(todayStats.remaining)} ${p.unit} remaining",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(Spacing.md))
                        Button(
                            onClick = {
                                prefilledLogAmount = null
                                viewModel.refreshMaxAllowable()
                                showLogModal = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ComponentSize.buttonHeight)
                                .bounceOnClick(),
                            shape = RoundedCornerShape(Radius.xxl),
                            colors = ButtonDefaults.buttonColors(containerColor = projectColor),
                        ) {
                            Text("Log Progress", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Quick actions — navigate to Insights or Tasks for this goal
                item {
                    val activeTaskCount = tasks.count { it.completedAt == null }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        OutlinedButton(
                            onClick = { onNavigateToTasksFiltered(p.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(Radius.xl),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = projectColor),
                            border = ButtonDefaults.outlinedButtonBorder(enabled = true),
                        ) {
                            Icon(FeatherIcon.resolve("check-circle"), contentDescription = "Target met", modifier = Modifier.size(IconSize.sm))
                            Spacer(Modifier.width(Spacing.xs))
                            Text(
                                when (activeTaskCount) {
                                    0 -> "Tasks"
                                    1 -> "1 Task"
                                    else -> "$activeTaskCount Tasks"
                                },
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }

                // 3. Insights — inline
                if (goalStats != null || goalStrength != null || trendData.isNotEmpty()) {
                    item { MomentumSectionHeader(title = "Insights") }
                }
                if (goalStrength != null) {
                    item {
                        MomentumCard(modifier = Modifier.clickable { showingExplanation = "Goal Strength" }) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    Canvas(Modifier.fillMaxSize()) {
                                        val sw = 5.dp.toPx()
                                        val arcSize = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw)
                                        val tl = androidx.compose.ui.geometry.Offset(sw / 2, sw / 2)
                                        drawArc(projectColor.copy(alpha = 0.12f), -90f, 360f, false, tl, arcSize, style = androidx.compose.ui.graphics.drawscope.Stroke(sw, cap = StrokeCap.Round))
                                        drawArc(projectColor, -90f, 360f * goalStrength!!.strengthPercent / 100f, false, tl, arcSize, style = androidx.compose.ui.graphics.drawscope.Stroke(sw, cap = StrokeCap.Round))
                                    }
                                    Text("${goalStrength!!.strengthPercent}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = projectColor)
                                }
                                Spacer(Modifier.width(Spacing.md))
                                Column {
                                    Text("Goal Strength · ${goalStrength!!.label}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(goalStrength!!.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                if (goalProjection != null) {
                    item {
                        GoalProjectionCardInline(
                            projection = goalProjection!!,
                            accentColor = projectColor,
                        )
                    }
                }
                if (goalStats != null) {
                    item {
                        val gs = goalStats!!
                        MomentumCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                if (gs.isTimeBased) {
                                    StatBadge("Consistency", "${gs.consistencyPercent}%", projectColor, Modifier.weight(1f)) { showingExplanation = "Consistency" }
                                    gs.bestDay?.let { StatBadge("Best Day", it, projectColor, Modifier.weight(1f)) { showingExplanation = "Best Day" } }
                                    StatBadge("Avg/Session", String.format("%.1f", gs.avgPerDay) + " ${p.unit}", projectColor, Modifier.weight(1f)) { showingExplanation = "Avg/Session" }
                                } else {
                                    if (gs.progressPercent > 0) StatBadge("Progress", "${gs.progressPercent}%", projectColor, Modifier.weight(1f)) { showingExplanation = "Progress" }
                                    StatBadge("Active Days", "${gs.totalDaysActive}", projectColor, Modifier.weight(1f)) { showingExplanation = "Active Days" }
                                    gs.bestDay?.let { StatBadge("Best Day", it, projectColor, Modifier.weight(1f)) { showingExplanation = "Best Day" } }
                                }
                            }
                        }
                    }
                }
                if (trendData.isNotEmpty()) {
                    item { TrendLineChart(data = trendData, accentColor = projectColor) }
                }
                if (heatmapData.isNotEmpty()) {
                    item {
                        HeatmapGrid(
                            dailyTotals = heatmapData,
                            accentColor = projectColor,
                            startDate = p.startDate,
                            endDate = p.deadline,
                            todayStr = DateUtils.today(),
                        )
                    }
                }

                // 4. Milestones
                item {
                    MomentumSectionHeader(
                        title = "Milestones",
                        action = {
                            MomentumIconButton(
                                icon = Icons.Default.Add,
                                onClick = { onNavigateToAddMilestone(p.id, p.unit) },
                                contentDescription = "Add Milestone",
                                tint = projectColor,
                            )
                        },
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    if (milestones.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            items(milestones, key = { it.id }) { m ->
                                val milestoneProgress = when {
                                    m.status == "completed" -> 1f
                                    m.targetPercent != null && (p.totalTarget ?: 0.0) > 0 ->
                                        ((totalLogged / (p.totalTarget ?: 1.0)) / (m.targetPercent / 100.0)).toFloat().coerceIn(0f, 1f)
                                    m.targetUnits != null && m.targetUnits > 0 ->
                                        (totalLogged / m.targetUnits).toFloat().coerceIn(0f, 1f)
                                    else -> 0f
                                }
                                MilestoneChip(
                                    name = m.name,
                                    status = m.status,
                                    date = m.date,
                                    color = projectColor,
                                    progress = milestoneProgress,
                                    onClick = { editingMilestone = m },
                                )
                            }
                        }
                    } else {
                        EmptyState(
                            title = "No milestones",
                            subtitle = "Set checkpoints along the way",
                            icon = FeatherIcon.resolve("flag"),
                        )
                    }
                }

                // 5. Recent Logs — mini cards, tap to edit, "View All" link
                item {
                    MomentumSectionHeader(
                        title = "Recent Logs",
                        action = if (recentLogs.isNotEmpty()) {
                            {
                                MomentumTextButton(
                                    text = "View All",
                                    onClick = { onNavigateToLogs(p.id) },
                                )
                            }
                        } else null,
                    )
                }
                if (recentLogs.isNotEmpty()) {
                    items(recentLogs.take(3), key = { it.id }) { log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .clip(RoundedCornerShape(Radius.sm))
                                .clickable { editingLog = log }
                                .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = DateUtils.formatShort(log.date),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(52.dp),
                            )
                            Text(
                                text = "${formatNum(log.amount)} ${p.unit}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                            )
                            if (log.note.isNotBlank()) {
                                Text(
                                    text = log.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                } else {
                    item {
                        EmptyState(
                            title = "No logs yet",
                            subtitle = "Start logging to track progress",
                            icon = FeatherIcon.resolve("clock"),
                        )
                    }
                }

            }
        }

        // Stat explanation dialog
        if (showingExplanation != null) {
            AlertDialog(
                onDismissRequest = { showingExplanation = null },
                confirmButton = { TextButton(onClick = { showingExplanation = null }) { Text("Got it") } },
                title = { Text(showingExplanation!!) },
                text = {
                    Text(when (showingExplanation) {
                        "Goal Strength" -> buildString {
                            append("Measures how consistently you work on this goal using exponential smoothing.\n\n")
                            append("Each day you log, strength grows. Each day you miss, it shrinks slowly.\n\n")
                            append("70%+ = Strong · 40-69% = Building · 10-39% = Fading · <10% = New\n\n")
                            if (goalStrength != null) append("This week: ${goalStrength!!.activeLast7}/7 days active\n${goalStrength!!.reason}")
                        }
                        "Consistency" -> "Percentage of days you logged progress since starting this goal."
                        "Best Day" -> "The day of the week where you tend to log the most."
                        "Avg/Session" -> "Your average amount logged per active day."
                        "Progress" -> "How far along you are toward your total target."
                        "Active Days" -> "Total number of days where you logged at least one entry."
                        else -> ""
                    })
                },
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            )
        }

        // Confetti overlay
        ConfettiOverlay(
            visible = showConfetti,
            onFinish = { viewModel.dismissConfetti() },
            onStart = { viewModel.soundManager.play(SoundEvent.STREAK_MILESTONE) },
        )

        // Streak milestone celebration dialog
        if (streakMilestone != null) {
            StreakCelebrationDialog(
                streak = streakMilestone!!,
                goalName = p.name,
                onDismiss = { viewModel.clearStreakMilestone() },
            )
        }
    }

    // Log modal
    SmartLogModal(
        visible = showLogModal,
        onDismiss = {
            showLogModal = false
            prefilledLogAmount = null
        },
        onSubmit = { amount, note -> viewModel.logProgress(amount, note) },
        unit = p.unit,
        projectName = p.name,
        required = todayStats.required,
        logged = todayStats.logged,
        accentColor = projectColor,
        prefilledAmount = prefilledLogAmount,
        maxAllowable = maxAllowable,
    )

    // Edit log modal
    EditLogModal(
        log = editingLog,
        unit = p.unit,
        onDismiss = { editingLog = null },
        onSave = { id, amount, note ->
            viewModel.editLog(id, amount, note)
        },
        onDelete = { id -> viewModel.deleteLog(id) },
    )

    // Edit milestone dialog
    EditMilestoneDialog(
        milestone = editingMilestone,
        onDismiss = { editingMilestone = null },
        onSave = { updated -> viewModel.updateMilestone(updated) },
        onDelete = { id -> viewModel.deleteMilestone(id) },
    )

    // Task creation navigates to Tasks tab via onNavigateToTasks
}

@Composable
private fun GoalProjectionCardInline(projection: GoalProjectionInfo, accentColor: Color) {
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

@Composable
private fun MilestoneChip(
    name: String,
    status: String,
    date: String,
    color: Color,
    progress: Float = 0f,
    onClick: () -> Unit = {},
) {
    val statusColor = when (status) {
        "completed" -> color
        "missed" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.md),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)) {
            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(if (status == "completed") color else color.copy(alpha = 0.7f), RoundedCornerShape(2.dp)),
                )
            }
            Spacer(Modifier.height(4.dp))
            val subtitle = buildList {
                if (date.isNotBlank()) add(DateUtils.formatShort(date))
                if (status != "completed") add("${(progress * 100).toInt()}%")
                add(status.replaceFirstChar { it.uppercase() })
            }.joinToString(" · ")
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = statusColor)
        }
    }
}

// ---- Edit Milestone Dialog ----

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditMilestoneDialog(
    milestone: MilestoneEntity?,
    onDismiss: () -> Unit,
    onSave: (MilestoneEntity) -> Unit,
    onDelete: (String) -> Unit,
) {
    if (milestone == null) return

    var name by remember(milestone.id) { mutableStateOf(milestone.name) }
    var date by remember(milestone.id) { mutableStateOf(milestone.date) }
    var targetPercent by remember(milestone.id) {
        mutableStateOf(milestone.targetPercent?.toString() ?: "")
    }

    var showMilestoneDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(Radius.lg),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Edit Milestone", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                MomentumTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Name",
                )
                OutlinedButton(
                    onClick = { showMilestoneDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Radius.md),
                ) {
                    Text(if (date.isNotBlank()) "Date: ${DateUtils.formatShort(date)}" else "Set date (optional)")
                }
                MomentumTextField(
                    value = targetPercent,
                    onValueChange = { targetPercent = it },
                    label = "Target %",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(Spacing.sm))
                TextButton(onClick = {
                    val updated = milestone.copy(
                        name = name.trim(),
                        date = date.trim(),
                        targetPercent = targetPercent.toDoubleOrNull(),
                    )
                    onSave(updated)
                    onDismiss()
                }) { Text("Save") }
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onDelete(milestone.id); onDismiss() },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Delete") }
        },
    )

    if (showMilestoneDatePicker) {
        val dpState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showMilestoneDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let {
                        date = java.time.Instant.ofEpochMilli(it)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                    }
                    showMilestoneDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showMilestoneDatePicker = false }) { Text("Cancel") }
            },
        ) { DatePicker(state = dpState) }
    }
}



@Composable
private fun StatBadge(label: String, value: String, accentColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .background(accentColor.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accentColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
