package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.DayDetail
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.util.DateUtils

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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = DateUtils.formatDisplay(detail.date),
                style = MaterialTheme.typography.titleMedium,
            )

            // Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                StatItem("Required", "%.1f".format(detail.required), unit)
                StatItem("Logged", "%.1f".format(detail.logged), unit)
                StatItem("Remaining", "%.1f".format(detail.remaining), unit)
            }

            // Log entries
            if (detail.logs.isNotEmpty()) {
                Text("Logs", style = MaterialTheme.typography.titleSmall)
                detail.logs.forEach { log ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("%.1f %s".format(log.amount, unit), style = MaterialTheme.typography.bodyMedium)
                        if (log.note.isNotBlank()) {
                            Text(
                                log.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                TextButton(onClick = {
                    onDismiss()
                    onNavigateToLogHistory()
                }) {
                    Text(
                        "Edit in Log History \u2192",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            // Tasks
            if (detail.tasks.isNotEmpty()) {
                Text("Tasks", style = MaterialTheme.typography.titleSmall)
                detail.tasks.forEach { task ->
                    Text(
                        text = "${if (task.completedAt != null) "✓ " else "○ "}${task.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (task.completedAt != null) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Button(
                onClick = onLogProgress,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = projectColor),
            ) {
                Text("Log Progress", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatItem(label: String, value: String, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text("$label ($unit)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
