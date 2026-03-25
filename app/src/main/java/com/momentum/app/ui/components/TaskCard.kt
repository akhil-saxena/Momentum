package com.momentum.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.animation.MomentumMotion
import com.momentum.app.ui.theme.Elevation
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing

/**
 * Presentation model for a task rendered by [TaskCard].
 *
 * @property goalColor Hex color string (e.g. "#E88D9B") for the goal indicator dot.
 * @property recurring Recurrence label such as "daily" or "weekly"; "none" means non-recurring.
 * @property isOverdue When true and the task is incomplete, the due date is shown in the error color.
 */
data class TaskDisplayData(
    val id: String,
    val title: String,
    val isCompleted: Boolean,
    val dueDate: String?,
    val dueTime: String?,
    val goalName: String?,
    val goalColor: String?,
    val recurring: String?,
    val isOverdue: Boolean = false,
)

/**
 * Task list item card with a circular checkbox, animated strikethrough, and metadata row
 * (due date, goal dot, recurrence badge). The checkbox and content areas have independent
 * click targets.
 *
 * @param task Data to display.
 * @param onToggle Called when the checkbox area is tapped.
 * @param onClick Called when the content area is tapped (opens task details).
 * @param dimmed When true, reduces elevation and applies a translucent background.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun TaskCard(
    task: TaskDisplayData,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    onLongPress: () -> Unit = {},
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
) {
    val strikethroughProgress = remember { Animatable(if (task.isCompleted) 1f else 0f) }
    val checkScale = remember { Animatable(if (task.isCompleted) 1f else 0f) }
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant

    LaunchedEffect(task.isCompleted) {
        strikethroughProgress.animateTo(
            targetValue = if (task.isCompleted) 1f else 0f,
            animationSpec = tween(durationMillis = 300),
        )
    }

    LaunchedEffect(task.isCompleted) {
        if (task.isCompleted) {
            checkScale.snapTo(0f)
            checkScale.animateTo(1f, animationSpec = MomentumMotion.bounce)
        } else {
            checkScale.snapTo(1f)
        }
    }

    // Card is clickable for full-card ripple; long press opens context menu
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress,
            ),
        shape = RoundedCornerShape(Radius.lg),
        elevation = CardDefaults.cardElevation(defaultElevation = Elevation.none),
        border = androidx.compose.foundation.BorderStroke(
            0.5.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (dimmed) 0.3f else 0.5f),
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (dimmed) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.lg, top = Spacing.xs, bottom = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Content area
            Column(
                modifier = Modifier
                    .weight(1f),
            ) {
                Text(
                    text = task.title,
                    modifier = Modifier.drawWithContent {
                        drawContent()
                        if (strikethroughProgress.value > 0f) {
                            val y = size.height / 2
                            drawLine(
                                color = onSurfaceVariantColor,
                                start = Offset(0f, y),
                                end = Offset(size.width * strikethroughProgress.value, y),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val hasSubtitle = task.dueDate != null || task.goalName != null
                if (hasSubtitle) {
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        task.dueDate?.let { date ->
                            val formattedTime = task.dueTime?.let { t ->
                                val parts = t.split(":")
                                if (parts.size == 2) {
                                    val h = parts[0].toIntOrNull() ?: 0
                                    val m = parts[1].toIntOrNull() ?: 0
                                    val h12 = if (h % 12 == 0) 12 else h % 12
                                    val amPm = if (h < 12) "AM" else "PM"
                                    "%d:%02d %s".format(h12, m, amPm)
                                } else t
                            }
                            val displayDate = if (formattedTime != null) "$date · $formattedTime" else date
                            val dateColor = if (task.isOverdue && !task.isCompleted) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            Text(displayDate, style = MaterialTheme.typography.labelSmall, color = dateColor)
                        }
                        task.goalName?.let { name ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                val dotColor = try {
                                    task.goalColor?.let { Color(android.graphics.Color.parseColor(it)) }
                                } catch (_: Exception) { null } ?: MaterialTheme.colorScheme.primary
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                                Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (task.recurring != null && task.recurring != "none") {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(task.recurring.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Checkbox — tap to toggle
            Box(
                modifier = Modifier
                    .clickable(onClick = onToggle)
                    .padding(Spacing.md)
                    .size(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (task.isCompleted) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = if (task.isCompleted) "Task completed" else "Mark task complete",
                            tint = Color.White,
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer {
                                    scaleX = checkScale.value
                                    scaleY = checkScale.value
                                },
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outline),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                        )
                    }
                }
            }
        }
    }
}
