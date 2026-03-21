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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.WeeklyDigestData
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.MomentumColors
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.formatNum

/**
 * A visually distinct card that summarises the previous week's activity.
 *
 * Shown at the top of the Goals tab once per week until the user taps "Got it".
 * Displays total logged, best day, active-goal count, week-over-week change,
 * an optional streak callout, and a contextual encouragement message.
 */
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
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                                Color.Transparent,
                            )
                        )
                    )
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                // Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        FeatherIcon.resolve("calendar"),
                        contentDescription = null,
                        modifier = Modifier.size(IconSize.lg),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        "Your Week in Review",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                // Stats row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    DigestStat("Logged", formatNum(data.totalLogged) + " " + data.totalUnit)
                    if (data.bestDayName != null) {
                        DigestStat("Best Day", "${data.bestDayName}\n${formatNum(data.bestDayAmount)}")
                    }
                    DigestStat("Goals", "${data.activeGoals} active")
                }

                // Week-over-week comparison
                val changeText = when {
                    data.weekOverWeekChange > 0.02f ->
                        "\u2191 ${(data.weekOverWeekChange * 100).toInt()}% vs last week"
                    data.weekOverWeekChange < -0.02f ->
                        "\u2193 ${(-data.weekOverWeekChange * 100).toInt()}% vs last week"
                    else -> "Same as last week"
                }
                val changeColor = when {
                    data.weekOverWeekChange > 0.02f -> MomentumColors.Success
                    data.weekOverWeekChange < -0.02f -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(changeText, style = MaterialTheme.typography.bodyMedium, color = changeColor)

                // Streak callout
                if (data.streakCallout != null) {
                    Text(
                        data.streakCallout,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }

                // Encouragement
                Text(
                    data.encouragement,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Dismiss
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End).bounceOnClick(),
                ) {
                    Text("Got it")
                }
            }
        }
    }
}

@Composable
private fun DigestStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
