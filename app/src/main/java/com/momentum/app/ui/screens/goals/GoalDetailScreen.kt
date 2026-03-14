package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.momentum.app.data.model.LogEntity
import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.ui.components.ConfettiOverlay
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.screens.logs.EditLogModal
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.util.DateUtils
import com.momentum.app.util.HapticUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToEdit: (String) -> Unit = {},
    onNavigateToLogs: (String) -> Unit = {},
    onNavigateToTasks: (String) -> Unit = {},
    viewModel: GoalDetailViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val project by viewModel.project.collectAsState()
    val todayStats by viewModel.todayStats.collectAsState()
    val totalLogged by viewModel.totalLogged.collectAsState()
    val recentLogs by viewModel.recentLogs.collectAsState()
    val milestones by viewModel.milestones.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val badges by viewModel.badges.collectAsState()
    val timerState by viewModel.timerState.collectAsState()
    val showConfetti by viewModel.showConfetti.collectAsState()
    val lastLogResult by viewModel.lastLogResult.collectAsState()

    var showLogModal by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<LogEntity?>(null) }
    var editingMilestone by remember { mutableStateOf<MilestoneEntity?>(null) }
    var showCreateTaskDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Snackbar + haptic on log result
    LaunchedEffect(lastLogResult) {
        val result = lastLogResult ?: return@LaunchedEffect
        HapticUtils.success(context)
        val msg = if (result.dailyTargetHit) {
            "Daily target hit! Logged %.1f %s".format(result.amount, result.unit)
        } else {
            "Logged %.1f %s".format(result.amount, result.unit)
        }
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        viewModel.clearLogResult()
    }

    val p = project ?: return
    val projectColor = try {
        Color(android.graphics.Color.parseColor(p.color))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val progress = if ((p.totalTarget ?: 0.0) > 0) {
        (totalLogged / p.totalTarget!!).toFloat().coerceIn(0f, 1f)
    } else 0f

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val iconColor = try {
                                Color(android.graphics.Color.parseColor(p.color))
                            } catch (_: Exception) { MaterialTheme.colorScheme.primary }
                            Icon(
                                imageVector = FeatherIcon.resolve(p.icon),
                                contentDescription = null,
                                tint = iconColor,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(p.name, style = MaterialTheme.typography.titleLarge)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { onNavigateToEdit(p.id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                        }
                    },
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                            centerText = "${(progress * 100).toInt()}%",
                            centerSubtext = "%.1f / %.1f %s".format(totalLogged, p.totalTarget ?: 0.0, p.unit),
                        )
                    }
                }

                // 2. Today Card
                item {
                    MomentumCard {
                        Text("Today", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            StatColumn("Required", "%.1f".format(todayStats.required), p.unit)
                            StatColumn("Logged", "%.1f".format(todayStats.logged), p.unit)
                            StatColumn("Remaining", "%.1f".format(todayStats.remaining), p.unit)
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { showLogModal = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = projectColor),
                        ) {
                            Text("Log Progress", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Divider: after Progress Ring + Today card
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }

                // 3. Timer
                item {
                    TimerWidget(
                        state = timerState,
                        projectColor = projectColor,
                        onStart = { viewModel.startTimer(it) },
                        onStop = { viewModel.stopTimer() },
                    )
                }

                // Divider: after Timer
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }

                // 4. Milestones
                item {
                    Text("Milestones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    if (milestones.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        ) {
                            items(milestones) { m ->
                                MilestoneChip(
                                    name = m.name,
                                    status = m.status,
                                    date = m.date,
                                    color = projectColor,
                                    onClick = { editingMilestone = m },
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(FeatherIcon.resolve("flag"), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "No milestones yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Divider: after Milestones
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }

                // 5. Badges
                item {
                    Text("Badges", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) {
                        items(badges.earned) { badge ->
                            BadgeCircle(badge = badge, earned = true)
                        }
                        badges.next?.let { next ->
                            item {
                                BadgeCircle(badge = next.badge, earned = false)
                            }
                        }
                    }
                    if (badges.earned.isEmpty() && badges.next == null) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(FeatherIcon.resolve("award"), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Start logging to earn badges!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Divider: after Badges
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }

                // 6. Recent Logs — mini cards, tap to edit, "View All" link
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Recent Logs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (recentLogs.isNotEmpty()) {
                            TextButton(onClick = { onNavigateToLogs(p.id) }) {
                                Text("View All", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                if (recentLogs.isNotEmpty()) {
                    items(recentLogs) { log ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingLog = log },
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${String.format("%.1f", log.amount)} ${p.unit}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (log.note.isNotBlank()) {
                                        Text(
                                            text = log.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Text(
                                    text = DateUtils.formatDisplay(log.date),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(FeatherIcon.resolve("inbox"), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "No logs yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Divider: before Tasks
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }

                // 7. Tasks — mini cards, with add button
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Tasks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { showCreateTaskDialog = true }) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Add Task",
                                tint = projectColor,
                            )
                        }
                    }
                }
                if (tasks.isNotEmpty()) {
                    items(tasks) { task ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.completeTask(task.id) },
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (task.completedAt != null)
                                        Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (task.completedAt != null) projectColor
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = if (task.completedAt != null)
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (task.dueDate != null) {
                                        Text(
                                            text = "Due ${DateUtils.formatShort(task.dueDate)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (tasks.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(FeatherIcon.resolve("check-circle"), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "No tasks linked to this goal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Confetti overlay
        ConfettiOverlay(
            visible = showConfetti,
            onFinish = { viewModel.dismissConfetti() },
        )
    }

    // Log modal
    SmartLogModal(
        visible = showLogModal,
        onDismiss = { showLogModal = false },
        onSubmit = { amount, note -> viewModel.logProgress(amount, note) },
        unit = p.unit,
        projectName = p.name,
        required = todayStats.required,
        logged = todayStats.logged,
        accentColor = projectColor,
    )

    // Edit log modal
    EditLogModal(
        log = editingLog,
        unit = p.unit,
        onDismiss = { editingLog = null },
        onSave = { id, amount, note ->
            viewModel.editLog(id, amount, note)
        },
    )

    // Edit milestone dialog
    EditMilestoneDialog(
        milestone = editingMilestone,
        onDismiss = { editingMilestone = null },
        onSave = { updated -> viewModel.updateMilestone(updated) },
        onDelete = { id -> viewModel.deleteMilestone(id) },
    )

    // Create task dialog
    CreateTaskDialog(
        visible = showCreateTaskDialog,
        onDismiss = { showCreateTaskDialog = false },
        onCreate = { title, dueDate, notes ->
            viewModel.createTask(title, dueDate, notes)
        },
    )
}

@Composable
private fun StatColumn(label: String, value: String, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text("$label ($unit)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MilestoneChip(
    name: String,
    status: String,
    date: String,
    color: Color,
    onClick: () -> Unit = {},
) {
    val bgColor = when (status) {
        "completed" -> color.copy(alpha = 0.15f)
        "missed" -> MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = bgColor,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(name, style = MaterialTheme.typography.bodyMedium)
            Text(
                DateUtils.formatShort(date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                status.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.labelSmall,
                color = when (status) {
                    "completed" -> color
                    "missed" -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun BadgeCircle(badge: com.momentum.app.data.model.Badge, earned: Boolean) {
    val bgColor = try {
        Color(android.graphics.Color.parseColor(badge.iconBg))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.outlineVariant
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (earned) bgColor else MaterialTheme.colorScheme.outlineVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = FeatherIcon.resolve(badge.icon),
                contentDescription = badge.title,
                tint = if (earned) {
                    try { Color(android.graphics.Color.parseColor(badge.iconColor)) } catch (_: Exception) { MaterialTheme.colorScheme.primary }
                } else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            badge.title,
            style = MaterialTheme.typography.labelSmall,
            color = if (earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ---- Edit Milestone Dialog ----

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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Milestone") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = targetPercent,
                    onValueChange = { targetPercent = it },
                    label = { Text("Target %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    singleLine = true,
                )
                TextButton(
                    onClick = {
                        onDelete(milestone.id)
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("Delete Milestone")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val updated = milestone.copy(
                    name = name.trim(),
                    date = date.trim(),
                    targetPercent = targetPercent.toDoubleOrNull(),
                )
                onSave(updated)
                onDismiss()
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

// ---- Create Task Dialog ----

@Composable
private fun CreateTaskDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, dueDate: String?, notes: String?) -> Unit,
) {
    if (!visible) return

    var title by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Due date (YYYY-MM-DD, optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    maxLines = 3,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank()) {
                        onCreate(
                            title.trim(),
                            dueDate.trim().ifBlank { null },
                            notes.trim().ifBlank { null },
                        )
                        onDismiss()
                    }
                },
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
