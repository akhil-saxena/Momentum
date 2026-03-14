package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.ProjectDashboardItem
import com.momentum.app.ui.components.AnimatedProgressBar
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.util.DateUtils

enum class ProjectAction { ARCHIVE, DELETE, DUPLICATE }

@Composable
fun ProjectCard(
    item: ProjectDashboardItem,
    onClick: () -> Unit,
    onMenuAction: (ProjectAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val project = item.project
    val projectColor = try {
        Color(android.graphics.Color.parseColor(project.color))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val progress = if ((project.totalTarget ?: 0.0) > 0) {
        (item.totalLogged / project.totalTarget!!).toFloat().coerceIn(0f, 1f)
    } else 0f

    val percentText = "${(progress * 100).toInt()}% complete"

    val daysText = if (project.deadline != null) {
        val days = DateUtils.daysFromNow(project.deadline)
        when {
            days > 0 -> "$days days left"
            days == 0L -> "Due today"
            else -> "${-days} days overdue"
        }
    } else null

    MomentumCard(modifier = modifier.clickable(onClick = onClick)) {
        // Header: colored dot + name + menu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(projectColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = FeatherIcon.resolve(project.icon),
                    contentDescription = null,
                    tint = projectColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = project.name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            ProjectMenu(onMenuAction)
        }

        Spacer(Modifier.height(12.dp))

        // Progress bar
        AnimatedProgressBar(
            progress = progress,
            color = projectColor,
        )

        Spacer(Modifier.height(8.dp))

        // Stats row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = percentText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (daysText != null) {
                Text(
                    text = daysText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (daysText.contains("overdue"))
                        MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Nudge text
        if (item.requiredMessage.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = item.requiredMessage,
                style = MaterialTheme.typography.bodySmall,
                color = projectColor,
            )
        }
    }
}

@Composable
private fun ProjectMenu(onAction: (ProjectAction) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Default.MoreVert,
                contentDescription = "Menu",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Duplicate") },
                onClick = { expanded = false; onAction(ProjectAction.DUPLICATE) },
            )
            DropdownMenuItem(
                text = { Text("Archive") },
                onClick = { expanded = false; onAction(ProjectAction.ARCHIVE) },
            )
            DropdownMenuItem(
                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                onClick = { expanded = false; onAction(ProjectAction.DELETE) },
            )
        }
    }
}
