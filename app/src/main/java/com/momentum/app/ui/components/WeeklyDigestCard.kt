package com.momentum.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.WeeklyDigestData
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.theme.MomentumColors
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.formatNum

@Composable
fun WeeklyDigestCard(
    data: WeeklyDigestData,
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Radius.lg),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                // Title
                Text(
                    "Your Week in Review",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )

                Spacer(Modifier.height(Spacing.xs))

                // Stats grid — 2 columns
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    DigestStatCell("Logged", formatNum(data.totalLogged) + " " + data.totalUnit, Modifier.weight(1f))
                    if (data.bestDayName != null) {
                        DigestStatCell("Best Day", "${data.bestDayName} · ${formatNum(data.bestDayAmount)}", Modifier.weight(1f))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    DigestStatCell("Active Goals", "${data.activeGoals}", Modifier.weight(1f))

                    val changeText = when {
                        data.weekOverWeekChange > 0.02f -> "Up ${(data.weekOverWeekChange * 100).toInt()}%"
                        data.weekOverWeekChange < -0.02f -> "Down ${(-data.weekOverWeekChange * 100).toInt()}%"
                        else -> "Same"
                    }
                    val changeColor = when {
                        data.weekOverWeekChange > 0.02f -> MomentumColors.Success
                        data.weekOverWeekChange < -0.02f -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    DigestStatCell("vs Last Week", changeText, Modifier.weight(1f), valueColor = changeColor)
                }

                // Streak + encouragement
                if (data.streakCallout != null) {
                    Text(data.streakCallout, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }

                Text(data.encouragement, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                // Dismiss
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End).bounceOnClick(),
                ) { Text("Got it") }
            }
        }
    }
}

@Composable
private fun DigestStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.sm))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
    ) {
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = valueColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
