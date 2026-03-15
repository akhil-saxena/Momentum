package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.background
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
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumMiniCard
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import com.momentum.app.util.formatNum

@Composable
fun DayDetailSheet(
    dayDetail: DayDetail?,
    onDismiss: () -> Unit,
    onLogProgress: (projectId: String, date: String, amount: Double, note: String, unit: String) -> Unit,
    onNavigateToLogHistory: (String) -> Unit = {},
) {
    MomentumBottomSheet(visible = dayDetail != null, onDismiss = onDismiss) {
        val detail = dayDetail ?: return@MomentumBottomSheet
        val isFuture = DateUtils.isAfter(detail.date, DateUtils.today())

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

            // Progress info for selected goal
            if (detail.required > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "${formatNum(detail.logged)} / ${formatNum(detail.required)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (detail.remaining > 0) {
                        Text(
                            "${formatNum(detail.remaining)} remaining",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val progress = (detail.logged / detail.required).toFloat().coerceIn(0f, 1f)
                AnimatedProgressBar(progress = progress, color = MaterialTheme.colorScheme.primary)
            } else if (detail.logged > 0 && detail.goalSummaries.isEmpty()) {
                Text(
                    "${formatNum(detail.logged)} logged",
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

                    MomentumMiniCard {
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
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Log entries
            if (detail.logs.isNotEmpty()) {
                MomentumTextButton(
                    text = "View in Log History",
                    onClick = { onDismiss(); detail.logs.firstOrNull()?.projectId?.let { onNavigateToLogHistory(it) } },
                )
            }

            // Tasks
            if (detail.tasks.isNotEmpty()) {
                Text("Tasks", style = MaterialTheme.typography.labelMedium)
                detail.tasks.forEach { task ->
                    MomentumMiniCard {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (task.completedAt != null) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (task.completedAt != null)
                                androidx.compose.ui.text.style.TextDecoration.LineThrough
                            else null,
                        )
                    }
                }
            }

            // Empty state
            if (detail.goalSummaries.isEmpty() && detail.tasks.isEmpty() && detail.logs.isEmpty()) {
                Text(
                    if (isFuture) "No activity scheduled" else "No activity recorded",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(Spacing.sm))
        }
    }
}
