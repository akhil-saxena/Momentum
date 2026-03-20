package com.momentum.app.ui.components.charts

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.Spacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun HeatmapGrid(
    dailyTotals: List<DailyTotal>,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    todayStr: String,
    modifier: Modifier = Modifier,
) {
    if (dailyTotals.isEmpty()) return

    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val lookup = dailyTotals.associate { it.date to it.total }
    val maxVal = dailyTotals.maxOfOrNull { it.total }?.coerceAtLeast(0.01) ?: 1.0

    val today = LocalDate.parse(todayStr)
    // Go back 12 weeks, align to Monday
    val startDate = today.minusWeeks(11).with(DayOfWeek.MONDAY)
    val totalDays = ChronoUnit.DAYS.between(startDate, today).toInt() + 1

    MomentumCard(modifier = modifier) {
        Text(
            "Activity",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(Spacing.md))
        Canvas(modifier = Modifier.fillMaxWidth().height(80.dp)) {
            val cols = (totalDays + 6) / 7 // weeks
            val cellSize = minOf(size.width / cols, size.height / 7) * 0.85f
            val gap = cellSize * 0.15f

            for (day in 0 until totalDays) {
                val date = startDate.plusDays(day.toLong())
                val col = day / 7
                val row = date.dayOfWeek.value - 1 // 0=Mon, 6=Sun
                val x = col * (cellSize + gap)
                val y = row * (cellSize + gap)

                val logged = lookup[date.toString()] ?: 0.0
                val intensity = (logged / maxVal).toFloat().coerceIn(0f, 1f)
                val color = if (intensity > 0) {
                    accentColor.copy(alpha = 0.2f + intensity * 0.8f)
                } else {
                    emptyColor
                }

                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(cellSize, cellSize),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
            }
        }
    }
}
