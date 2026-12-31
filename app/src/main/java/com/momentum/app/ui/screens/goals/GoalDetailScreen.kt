package com.momentum.app.ui.screens.goals

import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumBottomSheet
import androidx.compose.foundation.lazy.rememberLazyListState
import com.momentum.app.ui.theme.cardTitle
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.content
import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.ui.sound.Sfx
import com.momentum.app.util.formatAmount
import com.momentum.app.ui.components.charts.ChartPager
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.cardBorder
import com.momentum.app.ui.components.MomentumPickerField
import com.momentum.app.ui.components.EmptyHint
import androidx.compose.foundation.BorderStroke
import com.momentum.app.ui.components.MomentumCircleButton
import com.momentum.app.ui.theme.raised
import com.momentum.app.ui.components.MomentumTopBar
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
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
import com.momentum.app.ui.components.PixelCelebration
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumDivider
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumMiniCard
import com.momentum.app.ui.components.MomentumSectionHeader
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.screens.logs.EditLogModal
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.animation.animateCountUp
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.Haptics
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
 * @param onNavigateToAddMilestone called with (projectId, unit) to open the add-milestone screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToEdit: (String) -> Unit = {},
    onNavigateToLogs: (String) -> Unit = {},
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
        Haptics.success()
        Sfx.play(SoundEvent.GOAL_LOGGED)
        val msg = if (result.dailyTargetHit) {
            "Logged ${formatNum(result.amount)} ${result.unit}. Today's target is met."
        } else {
            "Logged ${formatNum(result.amount)} ${result.unit}"
        }
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        viewModel.clearLogResult()
    }

    // Personal best snackbar
    LaunchedEffect(personalBest) {
        val amount = personalBest ?: return@LaunchedEffect
        Haptics.success()
        Sfx.play(SoundEvent.BADGE_EARNED)
        snackbarHostState.showSnackbar(
            "Your best day yet: ${formatNum(amount)} ${project?.unit ?: ""}",
            duration = SnackbarDuration.Short,
        )
        viewModel.clearPersonalBest()
    }

    // A streak reaching a week, two, a month, fifty or a hundred days is said once, in a line.
    // It waits for the "Logged" message before it, since one bar shows them in turn.
    LaunchedEffect(streakMilestone) {
        val days = streakMilestone ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            "$days days in a row" + (project?.name?.let { " on $it" } ?: ""),
            duration = SnackbarDuration.Short,
        )
        viewModel.clearStreakMilestone()
    }

    val p = project
    if (p == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val projectColor = parseHexColor(p.color) ?: MaterialTheme.colorScheme.primary

    val progress = if ((p.totalTarget ?: 0.0) > 0) {
        (totalLogged / (p.totalTarget ?: 0.0)).toFloat().coerceIn(0f, 1f)
    } else 0f

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                MomentumTopBar(
                    title = p.name,
                    onBack = onNavigateBack,
                    titleIcon = AppIcons.resolve(p.icon),
                    titleIconTint = parseHexColor(p.color) ?: MaterialTheme.colorScheme.primary,
                    actions = {
                        MomentumCircleButton(
                            icon = AppIcons.resolve("share"),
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
                        MomentumCircleButton(
                            icon = AppIcons.resolve("edit-3"),
                            onClick = { onNavigateToEdit(p.id) },
                            contentDescription = "Edit goal",
                        )
                    },
                )
            },
        ) { padding ->
            val scroll = rememberLazyListState()
            LazyColumn(
                state = scroll,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .fadingEdges(scroll),
                contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                // 1. Summary: overall progress, today's numbers and the two actions, in one card
                item {
                    val hasTarget = (p.totalTarget ?: 0.0) > 0
                    val activeTaskCount = tasks.count { it.completedAt == null }
                    if (AppLook.classic) {
                        ClassicGoalSummary(
                            color = projectColor,
                            progress = progress,
                            hasTarget = hasTarget,
                            amount = if (hasTarget) "${formatNum(totalLogged)} / ${formatNum(p.totalTarget ?: 0.0)} ${p.unit}" else "${p.unit} logged",
                            total = formatNum(totalLogged),
                            today = when {
                                todayStats.required > 0 -> "${formatNum(todayStats.logged)} / ${formatNum(todayStats.required)} ${p.unit}"
                                todayStats.logged > 0 -> formatAmount(todayStats.logged, p.unit)
                                else -> "Nothing logged yet"
                            },
                            todayProgress = if (todayStats.required > 0) (todayStats.logged / todayStats.required).toFloat() else null,
                            tasks = when (activeTaskCount) {
                                0 -> "Tasks"
                                1 -> "1 task"
                                else -> "$activeTaskCount tasks"
                            },
                            onLog = {
                                prefilledLogAmount = null
                                viewModel.refreshMaxAllowable()
                                showLogModal = true
                            },
                            onTasks = { onNavigateToTasksFiltered(p.id) },
                        )
                        return@item
                    }
                    MomentumCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProgressRing(
                                progress = progress,
                                color = projectColor,
                                size = 92.dp,
                                strokeWidth = 8.dp,
                                centerText = if (hasTarget) {
                                    val animatedPercent = animateCountUp(progress * 100f)
                                    "${animatedPercent.toInt()}%"
                                } else formatNum(totalLogged),
                                centerTextStyle = MaterialTheme.typography.titleLarge,
                            )
                            Spacer(Modifier.width(Spacing.lg))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (hasTarget) "${formatNum(totalLogged)} / ${formatNum(p.totalTarget ?: 0.0)} ${p.unit}"
                                    else "${formatAmount(totalLogged, p.unit)} logged",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Spacer(Modifier.height(Spacing.xs))
                                Text(
                                    when {
                                        todayStats.required > 0 ->
                                            "Today: ${formatNum(todayStats.logged)} / ${formatNum(todayStats.required)} ${p.unit}"
                                        todayStats.logged > 0 -> "Today: ${formatAmount(todayStats.logged, p.unit)}"
                                        else -> "Nothing logged today"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (todayStats.required > 0) {
                                    Spacer(Modifier.height(Spacing.sm))
                                    AnimatedProgressBar(
                                        progress = (todayStats.logged / todayStats.required).toFloat().coerceIn(0f, 1f),
                                        color = projectColor,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(Spacing.lg))
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Button(
                                onClick = {
                                    prefilledLogAmount = null
                                    viewModel.refreshMaxAllowable()
                                    showLogModal = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(ComponentSize.buttonHeight)
                                    .bounceOnClick(0.97f)
                                    .raised(Ui.control, 6.dp),
                                shape = Ui.control,
                                colors = ButtonDefaults.buttonColors(containerColor = projectColor, contentColor = projectColor.content),
                            ) {
                                Text("Log progress", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = { onNavigateToTasksFiltered(p.id) },
                                modifier = Modifier.height(ComponentSize.buttonHeight)
                                    .bounceOnClick(0.97f)
                                    .raised(Ui.control, 4.dp),
                                shape = Ui.control,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                Text(
                                    when (activeTaskCount) {
                                        0 -> "Tasks"
                                        1 -> "1 task"
                                        else -> "$activeTaskCount tasks"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }

                // 3. Insights — inline
                if (goalStats != null || goalStrength != null || trendData.isNotEmpty()) {
                    item { MomentumSectionHeader(title = "Insights") }
                }
                if (goalStrength != null || goalStats != null) {
                    item {
                        MomentumCard {
                            goalStrength?.let { strength ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(Ui.small)
                                        .clickable { showingExplanation = "Goal strength" },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                        Canvas(Modifier.fillMaxSize()) {
                                            val sw = 4.dp.toPx()
                                            val arcSize = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw)
                                            val tl = androidx.compose.ui.geometry.Offset(sw / 2, sw / 2)
                                            drawArc(projectColor.copy(alpha = 0.15f), -90f, 360f, false, tl, arcSize, style = androidx.compose.ui.graphics.drawscope.Stroke(sw, cap = StrokeCap.Round))
                                            drawArc(projectColor, -90f, 360f * strength.strengthPercent / 100f, false, tl, arcSize, style = androidx.compose.ui.graphics.drawscope.Stroke(sw, cap = StrokeCap.Round))
                                        }
                                        Text("${strength.strengthPercent}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.width(Spacing.md))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Strength: ${strength.label}", style = MaterialTheme.typography.cardTitle)
                                        Spacer(Modifier.height(Spacing.xs))
                                        // Short on purpose; the longer explanation is one tap away
                                        Text(
                                            "${strength.activeLast7} of the last 7 days active",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        AppIcons.resolve("info"),
                                        contentDescription = "What is strength?",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(IconSize.md),
                                    )
                                }
                            }
                            goalStats?.let { gs ->
                                if (goalStrength != null) Spacer(Modifier.height(Spacing.lg))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                    if (gs.isTimeBased) {
                                        StatBadge("How often", "${gs.consistencyPercent}%", projectColor, Modifier.weight(1f)) { showingExplanation = "How often" }
                                        gs.bestDay?.let { StatBadge("Best day", it, projectColor, Modifier.weight(1f)) { showingExplanation = "Best day" } }
                                        StatBadge("Daily average", String.format("%.1f", gs.avgPerDay) + " ${p.unit}", projectColor, Modifier.weight(1f)) { showingExplanation = "Daily average" }
                                    } else {
                                        if (gs.progressPercent > 0) StatBadge("Progress", "${gs.progressPercent}%", projectColor, Modifier.weight(1f)) { showingExplanation = "Progress" }
                                        StatBadge("Active days", "${gs.totalDaysActive}", projectColor, Modifier.weight(1f)) { showingExplanation = "Active days" }
                                        gs.bestDay?.let { StatBadge("Best day", it, projectColor, Modifier.weight(1f)) { showingExplanation = "Best day" } }
                                    }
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
                            onExplain = { showingExplanation = "Likely finish" },
                        )
                    }
                }
                // Charts share one card's space: swipe between the week and the activity grid
                if (trendData.isNotEmpty() || heatmapData.isNotEmpty()) {
                    item {
                        ChartPager(
                            pages = buildList {
                                if (trendData.isNotEmpty()) {
                                    add { TrendLineChart(data = trendData, accentColor = projectColor, unit = p.unit) }
                                }
                                if (heatmapData.isNotEmpty()) {
                                    add {
                                        HeatmapGrid(
                                            dailyTotals = heatmapData,
                                            accentColor = projectColor,
                                            startDate = p.startDate,
                                            endDate = p.deadline,
                                            todayStr = DateUtils.today(),
                                        )
                                    }
                                }
                            },
                        )
                    }
                }

                // 4. Milestones
                item {
                    MomentumSectionHeader(
                        title = "Milestones",
                        action = {
                            MomentumCircleButton(
                                icon = AppIcons.resolve("plus"),
                                onClick = { onNavigateToAddMilestone(p.id, p.unit) },
                                contentDescription = "Add milestone",
                                size = 40.dp,
                            )
                        },
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    if (milestones.isNotEmpty()) {
                        // Vertical padding leaves room for the chips' shadows inside the row.
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                            contentPadding = PaddingValues(vertical = Spacing.sm, horizontal = 2.dp),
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
                        EmptyHint("No milestones yet. Add checkpoints along the way.")
                    }
                }

                // 5. Recent Logs — mini cards, tap to edit, "View all" link
                item {
                    MomentumSectionHeader(
                        title = "Recent logs",
                        action = if (recentLogs.isNotEmpty()) {
                            {
                                MomentumTextButton(
                                    text = "View all",
                                    onClick = { onNavigateToLogs(p.id) },
                                )
                            }
                        } else null,
                    )
                }
                if (recentLogs.isNotEmpty()) {
                    items(recentLogs.take(3), key = { it.id }) { log ->
                        MomentumMiniCard(
                            modifier = Modifier.animateItem(),
                            onClick = { editingLog = log },
                        ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = DateUtils.formatShort(log.date),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(64.dp),
                            )
                            Text(
                                text = formatAmount(log.amount, p.unit),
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
                    }
                } else {
                    item {
                        EmptyHint("No logs yet. Progress you log will show up here.")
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
                        "Goal strength" -> buildString {
                            append("Shows how steadily you have been working on this goal lately.\n\n")
                            append("It grows each day you log and eases off slowly on days you do not.\n\n")
                            append("70 and up is strong, 40 to 69 building, 10 to 39 quiet, under 10 new.\n\n")
                            if (goalStrength != null) append("Last 7 days: ${goalStrength!!.activeLast7} of 7 active\n${goalStrength!!.reason}")
                        }
                        "How often" -> "The share of days you have logged progress since you started."
                        "Best day" -> "The day of the week you tend to log the most."
                        "Daily average" -> "What you log on a typical day you log at all."
                        "Progress" -> "How far along you are towards your total target."
                        "Active days" -> "The number of days you logged anything."
                        "Likely finish" -> "When you would reach your target if you carry on at the pace you have kept since you started, " +
                            "and how far that is from your deadline.\n\nIt moves each time you log."
                        else -> ""
                    })
                },
                containerColor = MaterialTheme.colorScheme.surface,
            )
        }

        // A goal reached or a milestone met: a few seconds of pixel celebration over the page.
        // Debug builds can ask to see it on opening a goal (`--ez celebrate_goal true`).
        var previewing by remember { mutableStateOf(com.momentum.app.ui.theme.DesignPreview.celebrateOnGoal) }
        PixelCelebration(
            visible = previewing,
            onFinish = { previewing = false; com.momentum.app.ui.theme.DesignPreview.celebrateOnGoal = false },
        )
        PixelCelebration(
            visible = showConfetti,
            onFinish = { viewModel.dismissConfetti() },
            onStart = { Sfx.play(SoundEvent.STREAK_MILESTONE) },
        )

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
        onDelete = { id -> Haptics.warn(); Sfx.play(SoundEvent.DELETED); viewModel.deleteLog(id) },
    )

    // Edit milestone dialog
    EditMilestoneSheet(
        milestone = editingMilestone,
        onDismiss = { editingMilestone = null },
        onSave = { updated -> viewModel.updateMilestone(updated) },
        onDelete = { id -> Haptics.warn(); Sfx.play(SoundEvent.DELETED); viewModel.deleteMilestone(id) },
    )

}

@Composable
private fun GoalProjectionCardInline(projection: GoalProjectionInfo, accentColor: Color, onExplain: () -> Unit) {
    val tier = when {
        projection.percentDelta <= 0f -> ProjectionTier.GREEN
        projection.percentDelta <= 0.10f -> ProjectionTier.YELLOW
        projection.percentDelta <= 0.25f -> ProjectionTier.ORANGE
        else -> ProjectionTier.RED
    }

    val chipColor = if (AppLook.classic) when (tier) {
        ProjectionTier.GREEN -> Hue.Leaf
        ProjectionTier.YELLOW, ProjectionTier.ORANGE -> Hue.Sun
        ProjectionTier.RED -> Hue.Coral
    } else when (tier) {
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
            modifier = Modifier.fillMaxWidth().clip(Ui.small).clickable(onClick = onExplain),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(ComponentSize.goalIconSize)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    AppIcons.resolve("calendar"),
                    contentDescription = null,
                    modifier = Modifier.size(IconSize.md),
                    tint = accentColor.asInk,
                )
            }
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                // The badge sits by the title, so the dates below have the whole width.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Likely finish",
                        style = if (AppLook.classic) MaterialTheme.typography.cardTitle else MaterialTheme.typography.titleSmall,
                        fontWeight = if (AppLook.classic) FontWeight.Bold else FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(chipColor.copy(alpha = if (AppLook.classic) 0.24f else 0.14f))
                            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                    ) {
                        Text(
                            chipText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = chipColor.asInk,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "Around ${projection.projectedDateStr} · deadline ${projection.deadlineDateStr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    "Pace: ${String.format("%.1f", projection.ratePerDay)} ${projection.unit} a day",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            Icon(
                AppIcons.resolve("info"),
                contentDescription = "What is likely finish?",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(IconSize.md),
            )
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
        "completed" -> color.asInk
        "missed" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val chipShape = Ui.field
    Surface(
        onClick = onClick,
        modifier = Modifier.widthIn(min = 132.dp).raised(chipShape).bounceOnClick(0.97f),
        shape = chipShape,
        border = cardBorder(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.width(IntrinsicSize.Max).padding(horizontal = Spacing.lg, vertical = Spacing.md)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(Spacing.sm))
            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(if (status == "completed") color else color.copy(alpha = 0.7f), RoundedCornerShape(2.dp)),
                )
            }
            Spacer(Modifier.height(Spacing.sm))
            val subtitle = buildList {
                if (date.isNotBlank()) add(DateUtils.formatShort(date))
                if (status != "completed") add("${(progress * 100).toInt()}%")
                add(status.replaceFirstChar { it.uppercase() })
            }.joinToString(" · ")
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = statusColor)
        }
    }
}

// ---- Edit Milestone Sheet ----

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditMilestoneSheet(
    milestone: MilestoneEntity?,
    onDismiss: () -> Unit,
    onSave: (MilestoneEntity) -> Unit,
    onDelete: (String) -> Unit,
) {
    if (milestone == null) return

    var name by remember(milestone.id) { mutableStateOf(milestone.name) }
    var date by remember(milestone.id) { mutableStateOf(milestone.date) }
    var targetPercent by remember(milestone.id) {
        mutableStateOf(milestone.targetPercent?.toString()?.removeSuffix(".0") ?: "")
    }

    var showMilestoneDatePicker by remember { mutableStateOf(false) }

    MomentumBottomSheet(visible = true, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.sheet, end = Spacing.sheet, top = Spacing.xs, bottom = Spacing.sheet),
            verticalArrangement = Arrangement.spacedBy(Spacing.field),
        ) {
            Text("Edit milestone", style = MaterialTheme.typography.headlineSmall)
            MomentumTextField(
                value = name,
                onValueChange = { name = it },
                label = "Name",
            )
            MomentumPickerField(
                label = "Date",
                value = if (date.isNotBlank()) DateUtils.formatShort(date) else "Optional",
                onClick = { showMilestoneDatePicker = true },
                icon = AppIcons.resolve("calendar"),
                modifier = Modifier.fillMaxWidth(),
            )
            MomentumTextField(
                value = targetPercent,
                onValueChange = { targetPercent = it },
                label = "Target",
                suffix = "%",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            MomentumButton(
                text = "Save",
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        milestone.copy(
                            name = name.trim(),
                            date = date.trim(),
                            targetPercent = targetPercent.toDoubleOrNull(),
                        ),
                    )
                    onDismiss()
                },
            )
            TextButton(
                onClick = { onDelete(milestone.id); onDismiss() },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Delete milestone") }
        }
    }

    if (showMilestoneDatePicker) {
        val dpState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showMilestoneDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let {
                        date = java.time.Instant.ofEpochMilli(it)
                            .atZone(java.time.ZoneOffset.UTC).toLocalDate().toString()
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
            .clip(Ui.field)
            .clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = Spacing.sm, vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (AppLook.classic) accentColor.asInk else MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * The top of a goal's page in the classic look: a big ring on the page itself, then today in a
 * card with the button that logs.
 *
 * @param todayProgress How much of the day's target is logged, or null when it has none.
 */
@Composable
private fun ClassicGoalSummary(
    color: Color,
    progress: Float,
    hasTarget: Boolean,
    amount: String,
    total: String,
    today: String,
    todayProgress: Float?,
    tasks: String,
    onLog: () -> Unit,
    onTasks: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val percent = animateCountUp(progress * 100f)
        ProgressRing(
            progress = progress,
            color = color,
            size = 172.dp,
            strokeWidth = 11.dp,
            centerText = if (hasTarget) "${percent.toInt()}%" else total,
            centerSubtext = amount,
            centerTextStyle = MaterialTheme.typography.displaySmall,
        )
        Spacer(Modifier.height(Spacing.xl))
        MomentumCard(padding = Spacing.lg) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Today", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text(today, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (todayProgress != null) {
                Spacer(Modifier.height(Spacing.md))
                AnimatedProgressBar(progress = todayProgress, color = color)
            }
            Spacer(Modifier.height(Spacing.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Button(
                    onClick = onLog,
                    modifier = Modifier.weight(1f).height(48.dp).bounceOnClick(0.97f),
                    shape = Ui.control,
                    colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = color.content),
                ) { Text("Log progress", style = MaterialTheme.typography.labelLarge) }
                OutlinedButton(
                    onClick = onTasks,
                    modifier = Modifier.height(48.dp).bounceOnClick(0.97f),
                    shape = Ui.control,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) { Text(tasks, style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}
