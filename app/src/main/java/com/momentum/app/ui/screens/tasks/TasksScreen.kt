package com.momentum.app.ui.screens.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.data.model.TaskWithGoal
import com.momentum.app.ui.components.EmptyState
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
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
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
            ) {
                // Active tasks
                if (activeTasks.isNotEmpty()) {
                    item {
                        Text(
                            "Active",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    items(activeTasks, key = { it.task.id }) { twg ->
                        TaskRow(
                            twg = twg,
                            onToggle = { viewModel.completeTask(twg.task.id) },
                            onClick = { selectedTask = twg.task },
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
                            TaskRow(
                                twg = twg,
                                onToggle = { viewModel.uncompleteTask(twg.task.id) },
                                onClick = { selectedTask = twg.task },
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
                            TaskRow(
                                twg = twg,
                                onToggle = { viewModel.completeTask(twg.task.id) },
                                onClick = { selectedTask = twg.task },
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
        onSubmit = { title, dueDate, dueTime, goalId, notes ->
            viewModel.createTask(title, dueDate, dueTime, goalId, notes)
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
private fun TaskRow(
    twg: TaskWithGoal,
    onToggle: () -> Unit,
    onClick: () -> Unit,
) {
    val task = twg.task
    val isCompleted = task.completedAt != null
    val goalColor = twg.goalColor?.let {
        try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { null }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggle, modifier = Modifier.size(24.dp)) {
            Icon(
                imageVector = if (isCompleted) Icons.Outlined.CheckCircle
                else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = if (isCompleted) "Uncomplete" else "Complete",
                tint = if (isCompleted) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = if (isCompleted) TextDecoration.LineThrough else null,
                color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (task.dueDate != null) {
                    Text(
                        DateUtils.formatShort(task.dueDate),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (twg.goalName != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (goalColor != null) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(goalColor)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            twg.goalName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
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
