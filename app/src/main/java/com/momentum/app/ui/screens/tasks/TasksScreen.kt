package com.momentum.app.ui.screens.tasks

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
    viewModel: TasksViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView("TasksScreen") }

    val tasks by viewModel.tasks.collectAsState()
    val archivedTasks by viewModel.archivedTasks.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val tipDismissed by viewModel.tipDismissed.collectAsState()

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

    var selectedTask by remember { mutableStateOf<TaskEntity?>(null) }
    var viewArchivedTask by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }
    val hasCompleted = tasks.any { it.task.completedAt != null }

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
        if (tasks.isEmpty() && archivedTasks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "No tasks yet",
                    subtitle = "Add your first task to stay organized",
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
                    itemsIndexed(tasks, key = { _, it -> it.task.id }) { index, twg ->
                        val today = DateUtils.today()
                        val isOverdue = twg.task.dueDate != null && twg.task.completedAt == null &&
                            DateUtils.isBefore(twg.task.dueDate, today)

                        SwipeToDismissTaskCard(
                            twg = twg,
                            isOverdue = isOverdue,
                            onToggle = {
                                if (twg.task.completedAt == null) {
                                    HapticUtils.success(context)
                                    viewModel.soundManager.play(SoundEvent.TASK_COMPLETE)
                                    Toast.makeText(context, "Task completed", Toast.LENGTH_SHORT).show()
                                }
                                viewModel.toggleTask(twg.task.id, twg.task.completedAt != null)
                            },
                            onArchive = { viewModel.archiveTask(twg.task.id) },
                            onClick = { selectedTask = twg.task },
                            modifier = Modifier.padding(horizontal = Spacing.lg).staggeredFadeIn(index).animateItem(),
                        )
                    }

                    // Archive completed button
                    if (hasCompleted) {
                        item {
                            TextButton(
                                onClick = { viewModel.archiveCompleted() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                            ) {
                                Text(
                                    "Archive completed tasks",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }

                    // Archived expanded list (inside scroll)
                    if (showArchived && archivedTasks.isNotEmpty()) {
                        items(archivedTasks, key = { "archived_${it.task.id}" }) { twg ->
                            ArchivedTaskCard(
                                twg = twg,
                                onRestore = { viewModel.unarchiveTask(twg.task.id) },
                                onDelete = { viewModel.deleteTask(twg.task.id) },
                                onClick = { selectedTask = twg.task; viewArchivedTask = true },
                                modifier = Modifier.padding(horizontal = Spacing.lg).animateItem(),
                            )
                        }
                    }
                }

                // Sticky footer — Archived button
                if (archivedTasks.isNotEmpty()) {
                    TextButton(
                        onClick = { showArchived = !showArchived },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                    ) {
                        Text(
                            "${if (showArchived) "Hide archived" else "Archived"} (${archivedTasks.size})",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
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
    modifier: Modifier = Modifier,
) {
    // key() forces full recreation of swipe state when completion changes
    var swipeKey by remember { mutableIntStateOf(0) }

    key(swipeKey) {
    val density = LocalDensity.current
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { with(density) { 48.dp.toPx() } },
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
