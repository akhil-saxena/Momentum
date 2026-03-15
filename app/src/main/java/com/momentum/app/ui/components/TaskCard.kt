package com.momentum.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.Elevation
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing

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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskCard(
    task: TaskDisplayData,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strikethroughProgress = remember { Animatable(if (task.isCompleted) 1f else 0f) }
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant

    LaunchedEffect(task.isCompleted) {
        strikethroughProgress.animateTo(
            targetValue = if (task.isCompleted) 1f else 0f,
            animationSpec = tween(durationMillis = 300),
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onToggle,
                onLongClick = onClick,
            ),
        shape = RoundedCornerShape(Radius.lg),
        elevation = CardDefaults.cardElevation(defaultElevation = Elevation.card),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.sm, end = Spacing.lg, top = Spacing.sm, bottom = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Custom round checkbox
            val checkColor = if (task.isCompleted) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant
            Box(
                modifier = Modifier
                    .padding(Spacing.sm)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (task.isCompleted) checkColor else Color.Transparent)
                    .then(
                        if (!task.isCompleted) Modifier.background(Color.Transparent)
                            .clip(CircleShape)
                        else Modifier
                    )
                    .let { mod ->
                        if (!task.isCompleted) mod.background(Color.Transparent)
                        else mod
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (task.isCompleted) {
                    Text("✓", color = Color.White, style = MaterialTheme.typography.labelSmall)
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.Transparent)
                            .padding(1.5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(1.5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                        )
                    }
                }
            }
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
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
                            val displayDate = if (task.dueTime != null) "$date · ${task.dueTime}" else date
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
        }
    }
}
