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

                // Per-unit breakdown — the core of the digest
                if (data.perUnitBreakdown.isNotEmpty()) {
                    data.perUnitBreakdown.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            row.forEach { (unit, amount) ->
                                DigestStatCell(unit, amount, Modifier.weight(1f))
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // Bottom row: Best Day + Goals
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (data.bestDayName != null) {
                        DigestStatCell("Best Day", data.bestDayName, Modifier.weight(1f))
                    }
                    DigestStatCell("Goals", "${data.activeGoals} active", Modifier.weight(1f))
                }

                if (data.streakCallout != null) {
                    Text(data.streakCallout, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }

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
