package com.momentum.app.ui.components.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.WeeklyTrendPoint
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.Spacing

@Composable
fun WeeklyBarChart(data: List<WeeklyTrendPoint>, modifier: Modifier = Modifier) {
    if (data.isEmpty()) return
    val barColor = MaterialTheme.colorScheme.primary
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    MomentumCard(modifier = modifier) {
        Text(
            "Weekly Trend",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(Spacing.md))
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val max = data.maxOf { it.totalLogged }.coerceAtLeast(1.0)
            val barWidth = size.width / (data.size * 2f)
            val gap = barWidth

            data.forEachIndexed { i, point ->
                val barHeight = ((point.totalLogged / max) * size.height * 0.85f).toFloat()
                val x = i * (barWidth + gap) + gap / 2
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            data.forEach {
                Text(
                    it.weekLabel.takeLast(6),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                )
            }
        }
    }
}
