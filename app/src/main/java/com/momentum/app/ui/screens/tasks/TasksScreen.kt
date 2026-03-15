package com.momentum.app.ui.screens.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.data.model.TaskWithGoal
import com.momentum.app.ui.components.CollapsibleSection
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumSectionHeader
import com.momentum.app.ui.components.TaskCard
import com.momentum.app.ui.components.TaskDisplayData
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.MomentumColors
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    onNavigateToSettings: () -> Unit = {},
    viewModel: TasksViewModel = hiltViewModel(),
) {
    val activeTasks by viewModel.activeTasks.collectAsState()
    val completedTasks by viewModel.completedTasks.collectAsState()
    val upcomingTasks by viewModel.upcomingTasks.collectAsState()
    val goals by viewModel.goals.collectAsState()

    var showQuickTask by remember { mutableStateOf(false) }
    var selectedTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var taskToDelete by remember { mutableStateOf<TaskEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = DateUtils.formatDisplay(DateUtils.today()),
                        style = MaterialTheme.typography.headlineLarge,
                    )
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
            ) {
                Icon(FeatherIcon.resolve("plus"), contentDescription = "New Task")
            }
        },
    ) { padding ->
        val isEmpty = activeTasks.isEmpty() && completedTasks.isEmpty() && upcomingTasks.isEmpty()

        if (isEmpty) {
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(vertical = Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                // Active tasks
                if (activeTasks.isNotEmpty()) {
                    item {
                        MomentumSectionHeader(
                            title = "Active",
                            modifier = Modifier.padding(horizontal = Spacing.lg),
                        )
                    }
                    items(activeTasks, key = { it.task.id }) { twg ->
                        SwipeToDismissTaskCard(
                            twg = twg,
                            onComplete = { viewModel.completeTask(twg.task.id) },
                            onRequestDelete = {
                                taskToDelete = twg.task
                                showDeleteDialog = true
                            },
                            onClick = { selectedTask = twg.task },
                            modifier = Modifier
                                .padding(horizontal = Spacing.lg)
                                .animateItem(),
                        )
                    }
                }

                // Completed (collapsible)
                if (completedTasks.isNotEmpty()) {
                    item {
                        CollapsibleSection(
                            title = "Completed",
                            count = completedTasks.size,
                            modifier = Modifier.padding(horizontal = Spacing.lg),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                completedTasks.forEach { twg ->
                                    SwipeToDismissTaskCard(
                                        twg = twg,
                                        onComplete = { viewModel.uncompleteTask(twg.task.id) },
                                        onRequestDelete = {
                                            taskToDelete = twg.task
                                            showDeleteDialog = true
                                        },
                                        onClick = { selectedTask = twg.task },
                                    )
                                }
                            }
                        }
                    }
                }

                // Upcoming (collapsible)
                if (upcomingTasks.isNotEmpty()) {
                    item {
                        CollapsibleSection(
                            title = "Upcoming",
                            count = upcomingTasks.size,
                            modifier = Modifier.padding(horizontal = Spacing.lg),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                upcomingTasks.forEach { twg ->
                                    SwipeToDismissTaskCard(
                                        twg = twg,
                                        onComplete = { viewModel.completeTask(twg.task.id) },
                                        onRequestDelete = {
                                            taskToDelete = twg.task
                                            showDeleteDialog = true
                                        },
                                        onClick = { selectedTask = twg.task },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    if (showDeleteDialog && taskToDelete != null) {
        MomentumDialog(
            title = "Delete task?",
            text = "\"${taskToDelete!!.title}\" will be permanently deleted.",
            confirmText = "Delete",
            dismissText = "Cancel",
            onConfirm = {
                viewModel.deleteTask(taskToDelete!!.id)
                showDeleteDialog = false
                taskToDelete = null
            },
            onDismiss = { showDeleteDialog = false },
            isDanger = true,
        )
    }

    // Quick task bottom sheet
    QuickTaskSheet(
        visible = showQuickTask,
        onDismiss = { showQuickTask = false },
        onSubmit = { title, dueDate, dueTime, goalId, notes, recurring ->
            viewModel.createTask(title, dueDate, dueTime, goalId, notes, recurring)
        },
        goals = goals,
    )

    // Task detail bottom sheet
    TaskDetailSheet(
        task = selectedTask,
        goals = goals,
        onDismiss = { selectedTask = null },
        onSave = { viewModel.updateTask(it) },
        onDelete = { viewModel.deleteTask(it) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDismissTaskCard(
    twg: TaskWithGoal,
    onComplete: () -> Unit,
    onRequestDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onComplete()
                    true
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onRequestDelete()
                    false
                }
                else -> false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val color = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> if (MaterialTheme.colorScheme.background == MomentumColors.DarkBackground) MomentumColors.SuccessBright else MomentumColors.Success
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error
                else -> Color.Transparent
            }
            val icon = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> FeatherIcon.resolve("check")
                SwipeToDismissBoxValue.EndToStart -> FeatherIcon.resolve("trash-2")
                else -> FeatherIcon.resolve("circle")
            }
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color, RoundedCornerShape(Radius.md))
                    .padding(horizontal = Spacing.xl),
                contentAlignment = alignment,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White)
            }
        },
    ) {
        TaskCard(
            task = TaskDisplayData(
                id = twg.task.id,
                title = twg.task.title,
                isCompleted = twg.task.completedAt != null,
                dueDate = twg.task.dueDate?.let { d -> DateUtils.formatDisplay(d) },
                dueTime = twg.task.dueTime,
                goalName = twg.goalName,
                goalColor = twg.goalColor,
                recurring = twg.task.recurring,
            ),
            onToggle = onComplete,
            onClick = onClick,
            modifier = modifier,
        )
    }
}

