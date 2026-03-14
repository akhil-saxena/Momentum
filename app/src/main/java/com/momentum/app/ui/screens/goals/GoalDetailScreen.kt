package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToEdit: (String) -> Unit = {},
    viewModel: GoalDetailViewModel = hiltViewModel(),
) {
    val project by viewModel.project.collectAsState()
    val todayStats by viewModel.todayStats.collectAsState()
    val totalLogged by viewModel.totalLogged.collectAsState()
    val recentLogs by viewModel.recentLogs.collectAsState()
    val milestones by viewModel.milestones.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val badges by viewModel.badges.collectAsState()
    val timerState by viewModel.timerState.collectAsState()

    var showLogModal by remember { mutableStateOf(false) }

    val p = project ?: return
    val projectColor = try {
        Color(android.graphics.Color.parseColor(p.color))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val progress = if ((p.totalTarget ?: 0.0) > 0) {
        (totalLogged / p.totalTarget!!).toFloat().coerceIn(0f, 1f)
    } else 0f

    Scaffold(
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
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
                    Text("Today", style = MaterialTheme.typography.titleMedium)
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
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = projectColor),
                    ) {
                        Text("Log Progress")
                    }
                }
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

            // 4. Milestones
            if (milestones.isNotEmpty()) {
                item {
                    Text("Milestones", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(milestones) { m ->
                            MilestoneChip(
                                name = m.name,
                                status = m.status,
                                date = m.date,
                                color = projectColor,
                            )
                        }
                    }
                }
            }

            // 5. Badges
            item {
                Text("Badges", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                    Text(
                        "Start logging to earn badges!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 6. Recent Logs
            if (recentLogs.isNotEmpty()) {
                item {
                    Text("Recent Logs", style = MaterialTheme.typography.titleMedium)
                }
                items(recentLogs) { log ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                "%.1f %s".format(log.amount, p.unit),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (log.note.isNotBlank()) {
                                Text(
                                    log.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            DateUtils.formatShort(log.date),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 7. Tasks
            if (tasks.isNotEmpty()) {
                item {
                    Text("Tasks", style = MaterialTheme.typography.titleMedium)
                }
                items(tasks) { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.completeTask(task.id) }
                            .padding(vertical = 4.dp),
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
                        Spacer(Modifier.width(8.dp))
                        Text(
                            task.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (task.completedAt != null)
                                MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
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
}

@Composable
private fun StatColumn(label: String, value: String, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text("$label ($unit)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MilestoneChip(name: String, status: String, date: String, color: Color) {
    val bgColor = when (status) {
        "completed" -> color.copy(alpha = 0.15f)
        "missed" -> MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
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
            Text(
                text = badge.icon.take(2).uppercase(),
                style = MaterialTheme.typography.bodySmall,
                color = if (earned) {
                    try { Color(android.graphics.Color.parseColor(badge.iconColor)) } catch (_: Exception) { MaterialTheme.colorScheme.primary }
                } else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            badge.title,
            style = MaterialTheme.typography.labelSmall,
            color = if (earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
