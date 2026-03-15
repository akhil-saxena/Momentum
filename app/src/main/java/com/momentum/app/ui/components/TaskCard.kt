package com.momentum.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.Elevation
import com.momentum.app.ui.theme.FeatherIcon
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
)

@Composable
fun TaskCard(
    task: TaskDisplayData,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val cardAlpha = if (task.isCompleted) 0.6f else 1f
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
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(Radius.lg),
        elevation = CardDefaults.cardElevation(defaultElevation = Elevation.card),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = cardAlpha),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    } else {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    }
                    onToggle()
                },
                modifier = Modifier.size(IconSize.xl),
            ) {
                Icon(
                    imageVector = if (task.isCompleted) FeatherIcon.resolve("check-circle")
                                  else FeatherIcon.resolve("circle"),
                    contentDescription = if (task.isCompleted) "Completed" else "Mark complete",
                    tint = if (task.isCompleted) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(IconSize.md),
                )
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
                                strokeWidth = 1.5f.dp.toPx(),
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
                    Spacer(Modifier.height(Spacing.xs))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        task.dueDate?.let { date ->
                            val displayDate = if (task.dueTime != null) "$date at ${task.dueTime}" else date
                            Text(displayDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            Icon(FeatherIcon.resolve("refresh-cw"), contentDescription = "Recurring: ${task.recurring}", modifier = Modifier.size(IconSize.xs), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
