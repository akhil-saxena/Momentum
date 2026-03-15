package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.DayDetail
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
    onDismiss: () -> Unit,
    onLogProgress: () -> Unit,
    onNavigateToLogHistory: () -> Unit = {},
) {
    MomentumBottomSheet(visible = dayDetail != null, onDismiss = onDismiss) {
        val detail = dayDetail ?: return@MomentumBottomSheet

        val todayProgress = if (detail.required > 0)
            (detail.logged / detail.required).toFloat().coerceIn(0f, 1f)
        else 0f

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xxl, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = DateUtils.formatDisplay(detail.date),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            // Progress bar with stats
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
            LinearProgressIndicator(
                progress = { todayProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = projectColor,
                trackColor = projectColor.copy(alpha = 0.15f),
            )

            // Log entries
            if (detail.logs.isNotEmpty()) {
                Text("Logs", style = MaterialTheme.typography.labelMedium)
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
                    text = "Edit in Log History \u2192",
                    onClick = {
                        onDismiss()
                        onNavigateToLogHistory()
                    },
                )
            }

            // Tasks
            if (detail.tasks.isNotEmpty()) {
                Text("Tasks", style = MaterialTheme.typography.labelMedium)
                detail.tasks.forEach { task ->
                    MomentumMiniCard {
                        Text(
                            text = "${if (task.completedAt != null) "\u2713 " else "\u25CB "}${task.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (task.completedAt != null) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            MomentumButton(
                text = "Log Progress",
                onClick = onLogProgress,
                containerColor = projectColor,
            )

            Spacer(Modifier.height(Spacing.sm))
        }
    }
}
