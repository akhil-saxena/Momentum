package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.momentum.app.data.model.CalendarViewMode
import com.momentum.app.data.model.DayDetail
import com.momentum.app.ui.components.AnimatedProgressBar
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumMiniCard
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import com.momentum.app.util.formatNum

@Composable
fun DayDetailSheet(
    dayDetail: DayDetail?,
    unit: String,
    projectColor: Color,
    viewMode: CalendarViewMode,
    onDismiss: () -> Unit,
    onLogProgress: () -> Unit,
    onNavigateToLogHistory: () -> Unit = {},
) {
    MomentumBottomSheet(visible = dayDetail != null, onDismiss = onDismiss) {
        val detail = dayDetail ?: return@MomentumBottomSheet
        val isFuture = DateUtils.isAfter(detail.date, DateUtils.today())
        val isProjectMode = viewMode == CalendarViewMode.PROJECT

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

            // Progress — only for project mode with actual data
            if (isProjectMode && detail.required > 0) {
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
                            "${formatNum(detail.remaining)} remaining",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val progress = (detail.logged / detail.required).toFloat().coerceIn(0f, 1f)
                AnimatedProgressBar(progress = progress, color = projectColor)
            } else if (isProjectMode && detail.logged > 0) {
                Text(
                    "${formatNum(detail.logged)} $unit logged",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Log entries
            if (detail.logs.isNotEmpty()) {
                detail.logs.forEach { log ->
                    MomentumMiniCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("${formatNum(log.amount)} $unit", style = MaterialTheme.typography.bodyMedium)
                            if (log.note.isNotBlank()) {
                                Text(
                                    log.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                MomentumTextButton(
                    text = "View in Log History",
                    onClick = { onDismiss(); onNavigateToLogHistory() },
                )
            }

            // Tasks
            if (detail.tasks.isNotEmpty()) {
                if (detail.logs.isNotEmpty()) Spacer(Modifier.height(Spacing.xs))
                Text("Tasks", style = MaterialTheme.typography.labelMedium)
                detail.tasks.forEach { task ->
                    MomentumMiniCard {
                        Text(
                            text = "${if (task.completedAt != null) "✓ " else "○ "}${task.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (task.completedAt != null) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Log button — only for project mode, past/today dates
            if (isProjectMode && !isFuture) {
                MomentumButton(
                    text = "Log Progress",
                    onClick = onLogProgress,
                    containerColor = projectColor,
                )
            }

            Spacer(Modifier.height(Spacing.sm))
        }
    }
}
