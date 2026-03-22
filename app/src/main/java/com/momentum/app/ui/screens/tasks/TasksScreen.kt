package com.momentum.app.ui.screens.tasks

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.momentum.app.ui.animation.staggeredFadeIn
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.sound.SoundEvent
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.data.model.TaskWithGoal
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.OnboardingTip
import com.momentum.app.ui.components.TaskCard
import com.momentum.app.ui.components.TaskDisplayData
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.MomentumColors
import com.momentum.app.ui.theme.momentumTopAppBarColors
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.HapticUtils

/**
 * Main tasks tab displaying active and archived tasks with swipe-to-complete and
 * swipe-to-archive gestures. Provides a FAB for creating new tasks and supports
 * deep-linking to open the new-task sheet from goal detail.
 *
 * @param onNavigateToSettings called when the settings icon is tapped
 * @param openNewTask when true, auto-opens the quick-task creation sheet
 * @param onNewTaskConsumed called after the [openNewTask] flag has been consumed
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    onNavigateToSettings: () -> Unit = {},
    openNewTask: Boolean = false,
    onNewTaskConsumed: () -> Unit = {},
    pendingGoalFilter: String? = null,
    onGoalFilterConsumed: () -> Unit = {},
    pendingDateFilter: String? = null,
    onDateFilterConsumed: () -> Unit = {},
    onActiveTaskCountChanged: (Int) -> Unit = {},
    viewModel: TasksViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView("TasksScreen") }

    val tasks by viewModel.tasks.collectAsState()
    val archivedTasks by viewModel.archivedTasks.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val tipDismissed by viewModel.tipDismissed.collectAsState()
    var selectedGoalFilter by remember { mutableStateOf<String?>(null) }
    var selectedDateFilter by remember { mutableStateOf<String?>(null) }
    var showArchived by remember { mutableStateOf(false) }

    // Handle deep-link goal filter
    LaunchedEffect(pendingGoalFilter) {
        val goalId = pendingGoalFilter ?: return@LaunchedEffect
        selectedGoalFilter = goalId
        onGoalFilterConsumed()
    }

    // Handle deep-link date filter from calendar
    LaunchedEffect(pendingDateFilter) {
        val date = pendingDateFilter ?: return@LaunchedEffect
        selectedDateFilter = date
        selectedGoalFilter = null // clear goal filter when date filter is set
        onDateFilterConsumed()
    }

    // Report active task count to parent for badge
    val activeCount = tasks.count { it.task.completedAt == null }
    LaunchedEffect(activeCount) { onActiveTaskCountChanged(activeCount) }

    // Tasks for a specific date (includes completed/past tasks not in main list)
    val tasksForDate by viewModel.tasksForDate.collectAsState()
    LaunchedEffect(selectedDateFilter) {
        viewModel.loadTasksForDate(selectedDateFilter)
    }

    // Filter active tasks by selected goal and/or date
    val filteredTasks = if (selectedDateFilter != null) {
        var result = tasksForDate
        if (selectedGoalFilter != null) result = result.filter { it.task.goalId == selectedGoalFilter }
        result
    } else {
        var result = tasks
        if (selectedGoalFilter != null) result = result.filter { it.task.goalId == selectedGoalFilter }
        result
    }
    val filteredArchivedTasks = if (selectedGoalFilter != null) {
        archivedTasks.filter { it.task.goalId == selectedGoalFilter }
    } else archivedTasks

    // Refresh on resume
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showQuickTask by remember { mutableStateOf(false) }
    LaunchedEffect(openNewTask) {
        if (openNewTask) { showQuickTask = true; onNewTaskConsumed() }
    }

    // Show toast after DB toggle completes
    LaunchedEffect(Unit) {
        viewModel.toggleEvent.collect { result ->
            if (result.completed) {
                HapticUtils.success(context)
                viewModel.soundManager.play(SoundEvent.TASK_COMPLETE)
                Toast.makeText(context, "Task completed", Toast.LENGTH_SHORT).show()
            } else {
                HapticUtils.light(context)
                Toast.makeText(context, "Task restored", Toast.LENGTH_SHORT).show()
            }
        }
    }
    // Show toast after archive
    LaunchedEffect(Unit) {
        viewModel.archiveEvent.collect {
            HapticUtils.light(context)
            Toast.makeText(context, "Task archived", Toast.LENGTH_SHORT).show()
        }
    }

    var selectedTask by remember { mutableStateOf<TaskEntity?>(null) }
    var viewArchivedTask by remember { mutableStateOf(false) }
    var longPressedTask by remember { mutableStateOf<TaskEntity?>(null) }
    // Only count completed tasks that are NOT archived
    val completedNotArchived = tasks.filter { it.task.completedAt != null && it.task.archivedAt == null }
    val hasCompletedToArchive = if (selectedGoalFilter != null) {
        completedNotArchived.any { it.task.goalId == selectedGoalFilter }
    } else completedNotArchived.isNotEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = momentumTopAppBarColors(),
                title = {
                    Text("Tasks", style = MaterialTheme.typography.headlineSmall)
                },
                actions = {
                    MomentumIconButton(
                        icon = FeatherIcon.resolve("settings"),
                        onClick = onNavigateToSettings,
                        contentDescription = "Settings",
                    )
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showQuickTask = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.bounceOnClick(),
            ) {
                Icon(FeatherIcon.resolve("plus"), contentDescription = "New Task")
            }
        },
    ) { padding ->
        if (tasks.isEmpty() && selectedGoalFilter == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "No tasks yet",
                    subtitle = "Add your first task to stay organized",
                    ctaText = "Add Task",
                    onCta = { showQuickTask = true },
                    icon = FeatherIcon.resolve("check-circle"),
                )
            }
        } else if (filteredTasks.isEmpty() && filteredArchivedTasks.isEmpty() && selectedGoalFilter != null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "No tasks for this goal",
                    subtitle = "Add a task or select a different goal",
                    ctaText = "Add Task",
                    onCta = { showQuickTask = true },
                    icon = FeatherIcon.resolve("check-circle"),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                // Active date filter banner
                if (selectedDateFilter != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val dateLabel = try {
                            java.time.LocalDate.parse(selectedDateFilter).format(
                                java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.getDefault())
                            )
                        } catch (_: Exception) { selectedDateFilter ?: "" }
                        Text("Tasks for $dateLabel", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        TextButton(onClick = { selectedDateFilter = null }) { Text("Clear", style = MaterialTheme.typography.labelSmall) }
                    }
                }

                // Goal filter chips
                if (goals.isNotEmpty()) {
                    val chipListState = rememberLazyListState()
                    val selectedChipIndex = if (selectedGoalFilter == null) 0
                        else goals.indexOfFirst { it.id == selectedGoalFilter } + 1
                    LaunchedEffect(selectedChipIndex) {
                        chipListState.animateScrollToItem(selectedChipIndex.coerceAtLeast(0))
                    }
                    LazyRow(
                        state = chipListState,
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        item {
                            MomentumChip(
                                selected = selectedGoalFilter == null,
                                onClick = { selectedGoalFilter = null },
                                label = "All",
                            )
                        }
                        items(goals, key = { it.id }) { goal ->
                            val chipColor = try {
                                androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(goal.color))
                            } catch (_: Exception) { null }
                            MomentumChip(
                                selected = selectedGoalFilter == goal.id,
                                onClick = { selectedGoalFilter = if (selectedGoalFilter == goal.id) null else goal.id },
                                label = goal.name,
                                leadingIcon = FeatherIcon.resolve(goal.icon),
                                accentColor = chipColor,
                            )
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    item {
                        OnboardingTip(
                            text = "Swipe right to complete, left to archive",
                            settingsKey = "tip_tasks_shown",
                            dismissed = tipDismissed,
                            onDismiss = { viewModel.dismissTip() },
                        )
                    }
                    itemsIndexed(filteredTasks, key = { _, it -> it.task.id }) { index, twg ->
                        val today = DateUtils.today()
                        val isOverdue = twg.task.dueDate != null && twg.task.completedAt == null &&
                            DateUtils.isBefore(twg.task.dueDate, today)

                        Box {
                            SwipeToDismissTaskCard(
                                twg = twg,
                                isOverdue = isOverdue,
                                onToggle = {
                                    viewModel.toggleTask(twg.task.id, twg.task.completedAt != null)
                                },
                                onArchive = { viewModel.archiveTask(twg.task.id) },
                                onClick = { selectedTask = twg.task },
                                onLongPress = { HapticUtils.medium(context); longPressedTask = twg.task },
                                modifier = Modifier.padding(horizontal = Spacing.lg).staggeredFadeIn(index).animateItem(),
                            )
                            // Long-press context menu
                            DropdownMenu(
                                expanded = longPressedTask?.id == twg.task.id,
                                onDismissRequest = { longPressedTask = null },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Edit") },
                                    onClick = {
                                        longPressedTask = null
                                        selectedTask = twg.task
                                    },
                                    leadingIcon = { Icon(FeatherIcon.resolve("edit-3"), contentDescription = null, modifier = Modifier.size(16.dp)) },
                                )
                                DropdownMenuItem(
                                    text = { Text("Archive") },
                                    onClick = {
                                        longPressedTask = null
                                        viewModel.archiveTask(twg.task.id)
                                    },
                                    leadingIcon = { Icon(FeatherIcon.resolve("inbox"), contentDescription = null, modifier = Modifier.size(16.dp)) },
                                )
                                // Move to goal submenu
                                if (goals.isNotEmpty()) {
                                    HorizontalDivider()
                                    goals.forEach { goal ->
                                        val isLinked = twg.task.goalId == goal.id
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    goal.name,
                                                    fontWeight = if (isLinked) FontWeight.Bold else FontWeight.Normal,
                                                )
                                            },
                                            onClick = {
                                                longPressedTask = null
                                                viewModel.moveTaskToGoal(twg.task.id, if (isLinked) null else goal.id)
                                            },
                                            leadingIcon = {
                                                val dotColor = try {
                                                    androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(goal.color))
                                                } catch (_: Exception) { MaterialTheme.colorScheme.primary }
                                                Box(
                                                    Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                )
                                            },
                                        )
                                    }
                                    // Unlink option if currently linked
                                    if (twg.task.goalId != null) {
                                        DropdownMenuItem(
                                            text = { Text("Unlink from goal", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                            onClick = {
                                                longPressedTask = null
                                                viewModel.moveTaskToGoal(twg.task.id, null)
                                            },
                                            leadingIcon = { Icon(FeatherIcon.resolve("x"), contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Archive completed button — only when there are completed non-archived tasks
                    if (hasCompletedToArchive) {
                        item {
                            TextButton(
                                onClick = { viewModel.archiveCompleted(selectedGoalFilter) },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                            ) {
                                Text("Archive completed tasks", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    // Archived toggle — show when archived tasks exist
                    if (filteredArchivedTasks.isNotEmpty()) {
                        item {
                            TextButton(
                                onClick = { showArchived = !showArchived },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                            ) {
                                Text(
                                    "${if (showArchived) "Hide archived" else "Archived"} (${filteredArchivedTasks.size})",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                    if (showArchived) {
                        items(filteredArchivedTasks, key = { "archived_${it.task.id}" }) { twg ->
                            ArchivedTaskCard(
                                twg = twg,
                                onRestore = { viewModel.unarchiveTask(twg.task.id) },
                                onDelete = { viewModel.deleteTask(twg.task.id) },
                                onClick = { selectedTask = twg.task; viewArchivedTask = true },
                                modifier = Modifier.padding(horizontal = Spacing.lg).animateItem(),
                            )
                        }
                        // Repeat hide button at end of archived list
                        item {
                            TextButton(
                                onClick = { showArchived = false },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                            ) {
                                Text("Hide archived", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

            }
        }
    }

    // Quick task bottom sheet
    QuickTaskSheet(
        visible = showQuickTask,
        onDismiss = { showQuickTask = false },
        onSubmit = { title, dueDate, dueTime, goalId, notes, recurring ->
            HapticUtils.success(context)
            viewModel.createTask(title, dueDate, dueTime, goalId, notes, recurring)
            Toast.makeText(context, "Task added", Toast.LENGTH_SHORT).show()
        },
        goals = goals,
    )

    // Task detail bottom sheet (edit or read-only)
    if (viewArchivedTask) {
        TaskDetailSheet(
            task = selectedTask,
            goals = goals,
            onDismiss = { selectedTask = null; viewArchivedTask = false },
            onSave = {},
            onDelete = {},
            readOnly = true,
        )
    } else {
        TaskDetailSheet(
            task = selectedTask,
            goals = goals,
            onDismiss = { selectedTask = null },
            onSave = { viewModel.updateTask(it) },
            onDelete = {
                HapticUtils.error(context)
                viewModel.deleteTask(it)
                Toast.makeText(context, "Task deleted", Toast.LENGTH_SHORT).show()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDismissTaskCard(
    twg: TaskWithGoal,
    isOverdue: Boolean,
    onToggle: () -> Unit,
    onArchive: () -> Unit,
    onClick: () -> Unit,
    onLongPress: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // key() forces full recreation of swipe state when completion changes
    var swipeKey by remember { mutableIntStateOf(0) }

    key(swipeKey) {
    val density = LocalDensity.current
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { it * 0.5f },
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd) {
                onToggle()
                swipeKey++ // force recreate
            } else if (value == SwipeToDismissBoxValue.EndToStart) {
                onArchive()
                swipeKey++
            }
            false
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
                val direction = dismissState.dismissDirection
                val color = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> MomentumColors.Success
                    SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> Color.Transparent
                }
                val label = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> if (twg.task.completedAt != null) "Undo" else "Done"
                    SwipeToDismissBoxValue.EndToStart -> "Archive"
                    else -> ""
                }
                val alignment = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                    else -> Alignment.CenterEnd
                }
                Box(
                    modifier = modifier
                        .fillMaxHeight()
                        .fillMaxWidth()
                        .background(color, RoundedCornerShape(Radius.lg))
                        .padding(horizontal = Spacing.xl),
                    contentAlignment = alignment,
                ) {
                    Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
            },
        ) {
            TaskCard(
                task = TaskDisplayData(
                    id = twg.task.id,
                    title = twg.task.title,
                    isCompleted = twg.task.completedAt != null,
                    dueDate = twg.task.dueDate?.let { DateUtils.formatFriendly(it) },
                    dueTime = twg.task.dueTime,
                    goalName = twg.goalName,
                    goalColor = twg.goalColor,
                    recurring = twg.task.recurring,
                    isOverdue = isOverdue,
                ),
                onToggle = onToggle,
                onClick = onClick,
                onLongPress = onLongPress,
                modifier = modifier,
            )
        }
    } // end key(swipeKey)
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArchivedTaskCard(
    twg: TaskWithGoal,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { with(density) { 80.dp.toPx() } },
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> { onRestore(); false }
                SwipeToDismissBoxValue.EndToStart -> { onDelete(); false }
                else -> false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val color = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primary
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error
                else -> Color.Transparent
            }
            val label = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> "Restore"
                SwipeToDismissBoxValue.EndToStart -> "Delete"
                else -> ""
            }
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .background(color, RoundedCornerShape(Radius.lg))
                    .padding(horizontal = Spacing.xl),
                contentAlignment = alignment,
            ) {
                Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
        },
    ) {
        TaskCard(
            task = TaskDisplayData(
                id = twg.task.id,
                title = twg.task.title,
                isCompleted = true,
                dueDate = twg.task.dueDate?.let { DateUtils.formatFriendly(it) },
                dueTime = twg.task.dueTime,
                goalName = twg.goalName,
                goalColor = twg.goalColor,
                recurring = twg.task.recurring,
            ),
            onToggle = onRestore,
            onClick = onClick,
            modifier = modifier,
            dimmed = true,
        )
    }
}
