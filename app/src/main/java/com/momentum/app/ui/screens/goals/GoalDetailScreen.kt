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
import com.momentum.app.ui.components.MomentumDivider
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumMiniCard
import com.momentum.app.ui.components.MomentumSectionHeader
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.screens.logs.EditLogModal
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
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
    // showCreateTaskDialog removed — navigates to Tasks tab instead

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
                            contentDescription = "Back",
                        )
                    },
                    actions = {
                        MomentumIconButton(
                            icon = Icons.Outlined.Edit,
                            onClick = { onNavigateToEdit(p.id) },
                            contentDescription = "Edit",
                        )
                    },
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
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

                // 2. Today Card — compact with progress bar
                item {
                    MomentumCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Today", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "%.1f / %.1f %s".format(todayStats.logged, todayStats.required, p.unit),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(Spacing.sm))
                        val todayProgress = if (todayStats.required > 0)
                            (todayStats.logged / todayStats.required).toFloat().coerceIn(0f, 1f)
                        else 0f
                        LinearProgressIndicator(
                            progress = { todayProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = projectColor,
                            trackColor = projectColor.copy(alpha = 0.15f),
                        )
                        if (todayStats.remaining > 0) {
                            Spacer(Modifier.height(Spacing.xs))
                            Text(
                                "%.1f %s remaining".format(todayStats.remaining, p.unit),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(Spacing.md))
                        Button(
                            onClick = { showLogModal = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ComponentSize.buttonHeight),
                            shape = RoundedCornerShape(Radius.xxl),
                            colors = ButtonDefaults.buttonColors(containerColor = projectColor),
                        ) {
                            Text("Log Progress", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Divider: after Progress Ring + Today card
                item {
                    MomentumDivider()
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
                    MomentumDivider()
                }

                // 4. Milestones
                item {
                    MomentumSectionHeader(title = "Milestones")
                    Spacer(Modifier.height(Spacing.sm))
                    if (milestones.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            contentPadding = PaddingValues(horizontal = Spacing.lg),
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
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Icon(FeatherIcon.resolve("flag"), null, Modifier.size(IconSize.md), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    MomentumDivider()
                }

                // 5. Badges
                item {
                    MomentumSectionHeader(title = "Badges")
                    Spacer(Modifier.height(Spacing.sm))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        contentPadding = PaddingValues(horizontal = Spacing.lg),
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
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Icon(FeatherIcon.resolve("award"), null, Modifier.size(IconSize.md), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    MomentumDivider()
                }

                // 6. Recent Logs — mini cards, tap to edit, "View All" link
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
                    items(recentLogs) { log ->
                        MomentumMiniCard(
                            modifier = Modifier.animateItem(),
                            onClick = { editingLog = log },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                                Spacer(Modifier.width(Spacing.xs))
                                Icon(
                                    imageVector = FeatherIcon.resolve("edit-2"),
                                    contentDescription = "Edit",
                                    modifier = Modifier.size(IconSize.sm),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Icon(FeatherIcon.resolve("inbox"), null, Modifier.size(IconSize.md), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    MomentumDivider()
                }

                // 7. Tasks — mini cards, with add button
                item {
                    MomentumSectionHeader(
                        title = "Tasks",
                        action = {
                            MomentumIconButton(
                                icon = Icons.Default.Add,
                                onClick = { showCreateTaskDialog = true },
                                contentDescription = "Add Task",
                                tint = projectColor,
                            )
                        },
                    )
                }
                if (tasks.isNotEmpty()) {
                    items(tasks) { task ->
                        MomentumMiniCard(
                            modifier = Modifier.animateItem(),
                            onClick = { viewModel.completeTask(task.id) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (task.completedAt != null)
                                        Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (task.completedAt != null) projectColor
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(IconSize.md),
                                )
                                Spacer(Modifier.width(Spacing.md))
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
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Icon(FeatherIcon.resolve("check-circle"), null, Modifier.size(IconSize.md), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
        Column(modifier = Modifier.padding(Spacing.md)) {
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

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(56.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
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
                modifier = Modifier.size(IconSize.sm),
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            badge.title,
            style = MaterialTheme.typography.labelSmall,
            color = if (earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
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
                MomentumTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = "Date (YYYY-MM-DD)",
                )
                MomentumTextField(
                    value = targetPercent,
                    onValueChange = { targetPercent = it },
                    label = "Target %",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                MomentumTextButton(
                    text = "Delete Milestone",
                    onClick = {
                        onDelete(milestone.id)
                        onDismiss()
                    },
                    color = MaterialTheme.colorScheme.error,
                )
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
        shape = RoundedCornerShape(Radius.lg),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("New Task", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                MomentumTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                )
                MomentumTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = "Due date (YYYY-MM-DD, optional)",
                )
                MomentumTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes (optional)",
                    singleLine = false,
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
