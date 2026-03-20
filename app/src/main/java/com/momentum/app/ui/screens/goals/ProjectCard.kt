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
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import com.momentum.app.util.formatNum

enum class ProjectAction { ARCHIVE, DELETE }

/**
 * Card composable displaying a goal's name, icon, progress bar, logged/target stats,
 * and deadline countdown. Used on the Goals dashboard in a scrollable list.
 *
 * @param item dashboard data including the project entity, total logged, and daily required message
 * @param onClick called when the card body is tapped to navigate to goal detail
 * @param onMenuAction called with [ProjectAction.ARCHIVE] or [ProjectAction.DELETE] from the overflow menu
 */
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

    val percentText = "${(progress * 100).toInt()}%"
    val loggedText = if ((project.totalTarget ?: 0.0) > 0) {
        "${formatNum(item.totalLogged)} / ${formatNum(project.totalTarget!!)} ${project.unit}"
    } else if (item.totalLogged > 0) {
        "${formatNum(item.totalLogged)} ${project.unit}"
    } else null

    val isCompleted = (project.totalTarget ?: 0.0) > 0 && item.totalLogged >= project.totalTarget!!
    val daysText = if (project.deadline != null) {
        if (isCompleted) {
            "Completed"
        } else {
            val days = DateUtils.daysFromNow(project.deadline)
            when {
                days == 1L -> "1 day left"
                days > 1 -> "$days days left"
                days == 0L -> "Due today"
                days == -1L -> "1 day overdue"
                else -> "${-days} days overdue"
            }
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
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(projectColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = FeatherIcon.resolve(project.icon),
                    contentDescription = null,
                    tint = projectColor,
                    modifier = Modifier.size(IconSize.md),
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            Text(
                text = project.name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            ProjectMenu(onMenuAction)
        }

        Spacer(Modifier.height(Spacing.md))

        // Info row above progress bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = loggedText ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (daysText != null) {
                Text(
                    text = daysText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (daysText.contains("overdue"))
                        MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(Spacing.sm))

        // Progress bar
        AnimatedProgressBar(
            progress = progress,
            color = projectColor,
        )

        // Today nudge — hide "not started" if there's actual progress
        if (item.requiredMessage.isNotBlank() && !(progress > 0f && item.requiredMessage.contains("not started", ignoreCase = true))) {
            Spacer(Modifier.height(Spacing.xs))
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
        MomentumIconButton(
            icon = Icons.Default.MoreVert,
            onClick = { expanded = true },
            contentDescription = "Menu",
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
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
