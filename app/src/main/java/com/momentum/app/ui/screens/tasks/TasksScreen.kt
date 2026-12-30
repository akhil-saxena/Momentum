package com.momentum.app.ui.screens.tasks

import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import com.momentum.app.ui.components.rememberReorderState
import com.momentum.app.ui.components.reorderable
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import com.momentum.app.ui.theme.LocalWindowLayout
import com.momentum.app.util.Checklist
import com.momentum.app.ui.sound.Sfx
import com.momentum.app.ui.components.ARCHIVED_BELOW
import com.momentum.app.ui.components.ArchiveBar
import androidx.compose.ui.platform.LocalConfiguration
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.ui.components.ActionSheet
import com.momentum.app.ui.theme.Ui
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.animation.staggeredFadeIn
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
import com.momentum.app.ui.components.MomentumLargeTopBar
import com.momentum.app.ui.components.OnboardingTip
import com.momentum.app.ui.components.TaskCard
import com.momentum.app.ui.components.TaskDisplayData
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.MomentumColors
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.Haptics
import com.momentum.app.util.TaskReschedule
import com.momentum.app.ui.components.OverdueRow

/**
 * Main tasks tab displaying active and archived tasks with swipe-to-complete and
 * swipe-to-archive gestures. Provides a FAB for creating new tasks and supports
 * deep-linking to open the new-task sheet from goal detail.
 *
 * @param openNewTask when true, auto-opens the quick-task creation sheet
 * @param onNewTaskConsumed called after the [openNewTask] flag has been consumed
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    openNewTask: Boolean = false,
    onNewTaskConsumed: () -> Unit = {},
    pendingGoalFilter: String? = null,
    onGoalFilterConsumed: () -> Unit = {},
    pendingDateFilter: String? = null,
    onDateFilterConsumed: () -> Unit = {},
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

    // Open tasks, shown in the header
    val activeCount = tasks.count { it.task.completedAt == null }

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
                Haptics.done()
                Sfx.play(SoundEvent.TASK_COMPLETE)
                Toast.makeText(context, "Task done", Toast.LENGTH_SHORT).show()
            } else {
                Haptics.tick()
                Sfx.play(SoundEvent.TASK_UNDO)
                Toast.makeText(context, "Marked not done", Toast.LENGTH_SHORT).show()
            }
        }
    }
    // Show toast after archive
    LaunchedEffect(Unit) {
        viewModel.archiveEvent.collect {
            Haptics.tick()
            Sfx.play(SoundEvent.ARCHIVED)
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
        // The app shell insets for the nav bar and each header insets for the status bar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                MomentumLargeTopBar(
                    title = "Tasks",
                    subtitle = when (activeCount) {
                        0 -> "Nothing left to do"
                        1 -> "1 task to do"
                        else -> "$activeCount tasks to do"
                    },
                )
            }
        },
    ) { padding ->
        // Only when there is nothing at all: archived tasks need the list, for the bar that opens them.
        if (tasks.isEmpty() && archivedTasks.isEmpty() && selectedGoalFilter == null && selectedDateFilter == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "No tasks yet",
                    subtitle = "Things to do, with a date or without",
                    ctaText = "Add task",
                    onCta = { showQuickTask = true },
                    icon = AppIcons.resolve("check-circle"),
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
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.xs),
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

                // Goal filter chips — always visible so user can switch goals
                if (goals.isNotEmpty()) {
                    val chipListState = rememberLazyListState()
                    val selectedChipIndex = if (selectedGoalFilter == null) 0
                        else goals.indexOfFirst { it.id == selectedGoalFilter } + 1
                    LaunchedEffect(selectedChipIndex) {
                        chipListState.animateScrollToItem(selectedChipIndex.coerceAtLeast(0))
                    }
                    LazyRow(
                        state = chipListState,
                        modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs),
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
                                leadingIcon = AppIcons.resolve(goal.icon),
                                accentColor = chipColor,
                            )
                        }
                    }
                }

                if (filteredTasks.isEmpty() && filteredArchivedTasks.isEmpty() && selectedGoalFilter != null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            title = "No tasks for this goal",
                            subtitle = "Tap another goal or add a task",
                            ctaText = "Add task",
                            onCta = { showQuickTask = true },
                            icon = AppIcons.resolve("check-circle"),
                        )
                    }
                } else {
                val gridState = rememberLazyStaggeredGridState()
                val overdueIds = remember(filteredTasks) {
                    TaskReschedule.overdue(filteredTasks.map { it.task }, DateUtils.today()).map { it.id }
                }
                val openIds = remember(filteredTasks) {
                    filteredTasks.filter { it.task.completedAt == null }.map { it.task.id }.toSet()
                }
                // Hold a task and drag it to rearrange the list; a hold let go in place opens
                // the task's menu. A list narrowed to one day is not rearranged.
                val reorder = rememberReorderState(
                    grid = gridState,
                    canDrag = { selectedDateFilter == null && it in openIds },
                    onMove = { from, to -> Haptics.tick(); viewModel.moveTask(from as String, to as String) },
                    onDrop = { Sfx.play(SoundEvent.TAP); viewModel.saveOrder() },
                    onHold = { id -> longPressedTask = filteredTasks.firstOrNull { it.task.id == id }?.task },
                )
                LazyVerticalStaggeredGrid(
                    state = gridState,
                    // One column on a phone, two on a tablet or an opened foldable.
                    columns = StaggeredGridCells.Fixed(LocalWindowLayout.current.columns),
                    modifier = Modifier.weight(1f).fadingEdges().reorderable(reorder),
                    contentPadding = PaddingValues(top = Spacing.sm, bottom = Spacing.lg),
                    verticalItemSpacing = Spacing.md,
                    // Cards pad themselves at the screen edge, so pull the two columns back together.
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md - Spacing.screen * 2),
                ) {
                    if (filteredTasks.isNotEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            OnboardingTip(
                                text = "Swipe right when it is done, left to archive",
                                settingsKey = "tip_tasks_shown",
                                dismissed = tipDismissed,
                                onDismiss = { viewModel.dismissTip() },
                            )
                        }
                    } else {
                        item(key = "empty", span = StaggeredGridItemSpan.FullLine) {
                            Box(
                                modifier = Modifier
                                    .height((LocalConfiguration.current.screenHeightDp * 0.55f).dp)
                                    .padding(horizontal = Spacing.screen),
                                contentAlignment = Alignment.Center,
                            ) {
                                EmptyState(
                                    title = when {
                                        selectedDateFilter != null -> "No tasks on this day"
                                        selectedGoalFilter != null -> "All tasks for this goal are archived"
                                        else -> "All tasks are archived"
                                    },
                                    subtitle = if (selectedDateFilter != null) "Clear the date to see the rest" else ARCHIVED_BELOW,
                                    ctaText = "Add task",
                                    onCta = { showQuickTask = true },
                                    icon = AppIcons.resolve(if (selectedDateFilter != null) "check-circle" else "archive"),
                                )
                            }
                        }
                    }
                    // Late tasks, counted among what is listed, with one tap to bring them to today.
                    // A list narrowed to one day has no use for it.
                    if (overdueIds.isNotEmpty() && selectedDateFilter == null) {
                        item(key = "overdue_row", span = StaggeredGridItemSpan.FullLine) {
                            OverdueRow(
                                count = overdueIds.size,
                                onMoveToToday = {
                                    Haptics.done(); Sfx.play(SoundEvent.TAP)
                                    viewModel.rescheduleTasks(overdueIds)
                                },
                                modifier = Modifier.animateItem().padding(horizontal = Spacing.screen),
                            )
                        }
                    }
                    itemsIndexed(filteredTasks, key = { _, it -> it.task.id }) { index, twg ->
                        val today = DateUtils.today()
                        val isOverdue = twg.task.dueDate != null && twg.task.completedAt == null &&
                            DateUtils.isBefore(twg.task.dueDate, today)

                        val dragging = reorder.draggingKey == twg.task.id
                        val canReorder = selectedDateFilter == null && twg.task.completedAt == null
                        // animateItem only works on the item's own root, which is this Box. The
                        // card being dragged follows the finger instead, drawn above the rest.
                        Box(
                            modifier = if (dragging) {
                                Modifier.zIndex(1f).graphicsLayer {
                                    translationX = reorder.translation.x
                                    translationY = reorder.translation.y
                                    scaleX = 1.03f
                                    scaleY = 1.03f
                                }
                            } else {
                                Modifier.animateItem()
                            },
                        ) {
                            SwipeToDismissTaskCard(
                                twg = twg,
                                isOverdue = isOverdue,
                                onToggle = {
                                    viewModel.toggleTask(twg.task.id, twg.task.completedAt != null)
                                },
                                onArchive = { viewModel.archiveTask(twg.task.id) },
                                onClick = { selectedTask = twg.task },
                                // A task that can be dragged opens its menu when the hold ends.
                                onLongPress = {
                                    Haptics.pickup()
                                    if (!canReorder) longPressedTask = twg.task
                                },
                                swipeEnabled = reorder.draggingKey == null,
                                modifier = Modifier.padding(horizontal = Spacing.screen).staggeredFadeIn(index),
                            )
                        }
                    }

                    // Foot of the list: archive what is finished, and open the archived tasks
                    if (hasCompletedToArchive || filteredArchivedTasks.isNotEmpty()) {
                        // Keyed and animated like the cards, so it moves down or up with them instead of
                        // jumping to its new place while they are still on the way.
                        item(key = "archive_bar", span = StaggeredGridItemSpan.FullLine) {
                            ArchiveBar(
                                archivedCount = filteredArchivedTasks.size,
                                expanded = showArchived,
                                onToggle = { showArchived = !showArchived },
                                modifier = Modifier.animateItem().padding(horizontal = Spacing.screen, vertical = Spacing.xs),
                                onArchiveCompleted = if (hasCompletedToArchive) {
                                    { viewModel.archiveCompleted(selectedGoalFilter) }
                                } else null,
                            )
                        }
                    }
                    if (showArchived) {
                        items(filteredArchivedTasks, key = { "archived_${it.task.id}" }) { twg ->
                            ArchivedTaskCard(
                                twg = twg,
                                onRestore = { viewModel.unarchiveTask(twg.task.id) },
                                onDelete = {
                                    Haptics.warn(); Sfx.play(SoundEvent.DELETED)
                                    viewModel.deleteTask(twg.task.id)
                                },
                                onClick = { selectedTask = twg.task; viewArchivedTask = true },
                                modifier = Modifier.padding(horizontal = Spacing.screen).animateItem(),
                            )
                        }
                    }
                }
                } // end else (has tasks)

            }
        }
    }

    // Long-press actions for a task
    longPressedTask?.let { task ->
        val linkedGoal = goals.firstOrNull { it.id == task.goalId }
        ActionSheet(
            visible = true,
            title = task.title,
            onDismiss = { longPressedTask = null },
            actions = buildList {
                add(SheetAction("Edit", AppIcons.resolve("edit-3")) { selectedTask = task })
                // Re-dating without opening the task: offered for any day the task is not already on.
                val todayDate = DateUtils.today()
                if (TaskReschedule.canMoveTo(task, todayDate)) {
                    add(SheetAction("Move to today", AppIcons.resolve("sun")) {
                        Haptics.done(); Sfx.play(SoundEvent.TAP)
                        viewModel.rescheduleTasks(listOf(task.id))
                    })
                }
                if (TaskReschedule.canMoveTo(task, TaskReschedule.tomorrow(todayDate))) {
                    add(SheetAction("Move to tomorrow", AppIcons.resolve("calendar")) {
                        Haptics.done(); Sfx.play(SoundEvent.TAP)
                        viewModel.rescheduleTasks(listOf(task.id), toTomorrow = true)
                    })
                }
                add(SheetAction("Archive", AppIcons.resolve("archive")) { viewModel.archiveTask(task.id) })
                // The same reordering as dragging, one place at a time, for anyone who
                // cannot drag. Offered only where there is somewhere to move to.
                if (selectedDateFilter == null) {
                    if (viewModel.neighbourOf(task.id, up = true) != null) {
                        add(SheetAction("Move up", AppIcons.resolve("arrow-up")) { viewModel.moveTaskBy(task.id, up = true) })
                    }
                    if (viewModel.neighbourOf(task.id, up = false) != null) {
                        add(SheetAction("Move down", AppIcons.resolve("arrow-down")) { viewModel.moveTaskBy(task.id, up = false) })
                    }
                }
                if (linkedGoal != null) {
                    add(SheetAction("Unlink from ${linkedGoal.name}", AppIcons.resolve("link-off")) {
                        viewModel.moveTaskToGoal(task.id, null)
                    })
                }
                goals.filter { it.id != task.goalId }.forEach { goal ->
                    add(
                        SheetAction(
                            label = "Link to ${goal.name}",
                            icon = AppIcons.resolve(goal.icon),
                            color = parseHexColor(goal.color),
                        ) { viewModel.moveTaskToGoal(task.id, goal.id) }
                    )
                }
            },
        )
    }

    // Quick task bottom sheet
    QuickTaskSheet(
        visible = showQuickTask,
        onDismiss = { showQuickTask = false },
        onSubmit = { title, dueDate, dueTime, goalId, notes, recurring, important, checklist ->
            Haptics.done(); Sfx.play(SoundEvent.CREATED)
            viewModel.createTask(title, dueDate, dueTime, goalId, notes, recurring, important, checklist)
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
                Haptics.warn(); Sfx.play(SoundEvent.DELETED)
                // The undo bar says "Task deleted" and offers to put it back.
                viewModel.deleteTask(it)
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
    swipeEnabled: Boolean = true,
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
        gesturesEnabled = swipeEnabled,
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
                        .background(color, Ui.card)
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
                    important = twg.task.priority > 0,
                    checklistDone = Checklist.parse(twg.task.checklist).count { it.done },
                    checklistTotal = Checklist.parse(twg.task.checklist).size,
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
                SwipeToDismissBoxValue.StartToEnd -> "Bring back"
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
                    .background(color, Ui.card)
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
                important = twg.task.priority > 0,
                checklistDone = Checklist.parse(twg.task.checklist).count { it.done },
                checklistTotal = Checklist.parse(twg.task.checklist).size,
            ),
            onToggle = onRestore,
            onClick = onClick,
            modifier = modifier,
            dimmed = true,
        )
    }
}
