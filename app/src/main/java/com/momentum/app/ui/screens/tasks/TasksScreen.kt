package com.momentum.app.ui.screens.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.TaskCard
import com.momentum.app.ui.components.TaskDisplayData
import com.momentum.app.ui.theme.FeatherIcon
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
    var showCompleted by remember { mutableStateOf(false) }
    var showUpcoming by remember { mutableStateOf(false) }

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
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(FeatherIcon.resolve("settings"), contentDescription = "Settings")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showQuickTask = true },
                containerColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Task")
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
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                // Active tasks
                if (activeTasks.isNotEmpty()) {
                    item {
                        Text(
                            "Active",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                        )
                    }
                    items(activeTasks, key = { it.task.id }) { twg ->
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
                            onToggle = { viewModel.completeTask(twg.task.id) },
                            onClick = { selectedTask = twg.task },
                            modifier = Modifier.padding(horizontal = Spacing.lg),
                        )
                    }
                }

                // Completed (collapsible)
                if (completedTasks.isNotEmpty()) {
                    item {
                        CollapsibleHeader(
                            title = "Completed (${completedTasks.size})",
                            expanded = showCompleted,
                            onToggle = { showCompleted = !showCompleted },
                        )
                    }
                    if (showCompleted) {
                        items(completedTasks, key = { it.task.id }) { twg ->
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
                                onToggle = { viewModel.uncompleteTask(twg.task.id) },
                                onClick = { selectedTask = twg.task },
                                modifier = Modifier.padding(horizontal = Spacing.lg),
                            )
                        }
                    }
                }

                // Upcoming (collapsible)
                if (upcomingTasks.isNotEmpty()) {
                    item {
                        CollapsibleHeader(
                            title = "Upcoming (${upcomingTasks.size})",
                            expanded = showUpcoming,
                            onToggle = { showUpcoming = !showUpcoming },
                        )
                    }
                    if (showUpcoming) {
                        items(upcomingTasks, key = { it.task.id }) { twg ->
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
                                onToggle = { viewModel.completeTask(twg.task.id) },
                                onClick = { selectedTask = twg.task },
                                modifier = Modifier.padding(horizontal = Spacing.lg),
                            )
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

@Composable
private fun CollapsibleHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = if (expanded) Icons.Default.KeyboardArrowUp
            else Icons.Default.KeyboardArrowDown,
            contentDescription = if (expanded) "Collapse" else "Expand",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
