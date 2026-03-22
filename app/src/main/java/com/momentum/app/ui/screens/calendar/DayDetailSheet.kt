package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.DayDetail
import com.momentum.app.ui.components.AnimatedProgressBar
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumMiniCard
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import com.momentum.app.util.formatNum

/**
 * Bottom sheet displaying detailed activity for a selected calendar day.
 * Shows progress vs. required for the selected goal, per-goal breakdowns,
 * and tasks due on that day.
 *
 * @param dayDetail the day's computed detail data; null hides the sheet
 * @param selectedGoalUnit the currently selected goal's unit label
 * @param selectedGoalColor the currently selected goal's accent color
 * @param onDismiss called when the sheet should close
 */
@Composable
fun DayDetailSheet(
    dayDetail: DayDetail?,
    selectedGoalUnit: String?,
    selectedGoalColor: Color,
    selectedGoalId: String? = null,
    goalColorMap: Map<String, String> = emptyMap(),
    onDismiss: () -> Unit,
    onViewTasksForDate: ((String) -> Unit)? = null,
    onToggleTask: ((String) -> Unit)? = null,
) {
    MomentumBottomSheet(visible = dayDetail != null, onDismiss = onDismiss) {
        val detail = dayDetail ?: return@MomentumBottomSheet
        val isFuture = DateUtils.isAfter(detail.date, DateUtils.today())
        val unit = selectedGoalUnit ?: "units"

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xxl, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = DateUtils.formatFriendly(detail.date),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            // Progress for selected goal
            if (detail.required > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "${formatNum(detail.logged)} / ${formatNum(detail.required)} $unit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (detail.remaining > 0) {
                        Text(
                            "${formatNum(detail.remaining)} $unit remaining",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val progress = (detail.logged / detail.required).toFloat().coerceIn(0f, 1f)
                AnimatedProgressBar(progress = progress, color = selectedGoalColor)
            } else if (detail.logged > 0 && detail.goalSummaries.isEmpty()) {
                Text(
                    "${formatNum(detail.logged)} $unit logged",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Per-goal breakdown
            if (detail.goalSummaries.isNotEmpty()) {
                detail.goalSummaries.forEach { summary ->
                    val goalColor = try {
                        Color(android.graphics.Color.parseColor(summary.goalColor))
                    } catch (_: Exception) { MaterialTheme.colorScheme.primary }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(goalColor),
                        )
                        Spacer(Modifier.width(Spacing.sm))
                        Text(
                            summary.goalName,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${formatNum(summary.logged)} ${summary.goalUnit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Tasks — filtered by selected goal if one is active
            val filteredTasks = if (selectedGoalId != null) {
                detail.tasks.filter { it.goalId == selectedGoalId }
            } else detail.tasks

            if (filteredTasks.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Tasks", style = MaterialTheme.typography.labelMedium)
                    if (onViewTasksForDate != null) {
                        TextButton(onClick = { onViewTasksForDate(detail.date) }) {
                            Text("View All", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                filteredTasks.forEach { task ->
                    val isCompleted = task.completedAt != null
                    val isOverdue = !isCompleted && task.dueDate != null && task.dueDate < DateUtils.today()
                    val dotColor = task.goalId?.let { gid ->
                        goalColorMap[gid]?.let { hex ->
                            try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { null }
                        }
                    } ?: MaterialTheme.colorScheme.onSurface
                    val textColor = when {
                        isCompleted -> Color(0xFF4CAF50)
                        isOverdue -> Color(0xFFE05252)
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    val checkboxColor = if (isCompleted) Color(0xFF4CAF50) else MaterialTheme.colorScheme.outline
                    MomentumMiniCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Checkbox
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(checkboxColor)
                                    .clickable { onToggleTask?.invoke(task.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isCompleted) {
                                    Text("\u2713", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Spacer(Modifier.width(Spacing.sm))
                            // Goal color dot
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                            Spacer(Modifier.width(Spacing.xs))
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColor,
                                textDecoration = if (isCompleted)
                                    androidx.compose.ui.text.style.TextDecoration.LineThrough
                                else null,
                            )
                        }
                    }
                }
            }

            // Empty state
            if (detail.goalSummaries.isEmpty() && detail.tasks.isEmpty() && detail.logged == 0.0) {
                EmptyState(
                    title = "Nothing logged this day",
                    icon = FeatherIcon.resolve("calendar"),
                )
            }

            Spacer(Modifier.height(Spacing.sm))
        }
    }
}
