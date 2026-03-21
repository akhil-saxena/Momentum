package com.momentum.app.ui.components.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.Spacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun HeatmapGrid(
    dailyTotals: List<DailyTotal>,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    startDate: String? = null,
    endDate: String? = null,
    todayStr: String,
    modifier: Modifier = Modifier,
) {
    if (dailyTotals.isEmpty()) return

    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelStyle = TextStyle(fontSize = 9.sp, color = labelColor)
    val textMeasurer = rememberTextMeasurer()

    val lookup = dailyTotals.associate { it.date to it.total }
    val maxVal = dailyTotals.maxOfOrNull { it.total }?.coerceAtLeast(0.01) ?: 1.0

    val today = LocalDate.parse(todayStr)
    val gridStart: LocalDate = if (startDate != null) {
        LocalDate.parse(startDate).with(DayOfWeek.MONDAY)
    } else {
        today.minusWeeks(11).with(DayOfWeek.MONDAY)
    }
    val gridEnd: LocalDate = if (endDate != null) {
        LocalDate.parse(endDate)
    } else {
        today
    }
    val totalDays = ChronoUnit.DAYS.between(gridStart, gridEnd).toInt() + 1
    if (totalDays <= 0) return

    val cols = (totalDays + 6) / 7

    // Single animation for the whole grid – wave effect via per-column alpha
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(cols) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(durationMillis = 600))
    }

    MomentumCard(modifier = modifier) {
        Text(
            "Activity",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(Spacing.md))
        val fixedCellDp = 12.dp
        val fixedGapDp = 2.dp
        val canvasWidthDp = 20.dp + (fixedCellDp + fixedGapDp) * cols

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        Canvas(modifier = Modifier.width(canvasWidthDp).height(110.dp)) {
            val dayLabelWidth = 16.dp.toPx()
            val monthLabelHeight = 12.dp.toPx()
            val cellSize = fixedCellDp.toPx()
            val gap = fixedGapDp.toPx()

            // Day-of-week labels: M, T, W, T, F, S, S
            val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
            for ((row, label) in dayLabels.withIndex()) {
                val y = monthLabelHeight + row * (cellSize + gap) + cellSize * 0.5f
                drawText(
                    textMeasurer = textMeasurer,
                    text = label,
                    style = labelStyle,
                    topLeft = Offset(0f, y - 4.sp.toPx()),
                )
            }

            // Month labels at top
            var lastMonth = -1
            for (day in 0 until totalDays) {
                val date = gridStart.plusDays(day.toLong())
                val col = day / 7
                val month = date.monthValue
                if (month != lastMonth && date.dayOfMonth <= 7) {
                    lastMonth = month
                    val monthName = date.month.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
                    val x = dayLabelWidth + col * (cellSize + gap)
                    drawText(
                        textMeasurer = textMeasurer,
                        text = monthName,
                        style = labelStyle,
                        topLeft = Offset(x, 0f),
                    )
                }
            }

            // Heatmap cells
            for (day in 0 until totalDays) {
                val date = gridStart.plusDays(day.toLong())
                val col = day / 7
                val row = date.dayOfWeek.value - 1 // 0=Mon, 6=Sun
                val x = dayLabelWidth + col * (cellSize + gap)
                val y = monthLabelHeight + row * (cellSize + gap)

                val logged = lookup[date.toString()] ?: 0.0
                val intensity = (logged / maxVal).toFloat().coerceIn(0f, 1f)
                val alpha = (animProgress.value * cols - col).coerceIn(0f, 1f)
                val color = if (intensity > 0) {
                    accentColor.copy(alpha = (0.2f + intensity * 0.8f) * alpha)
                } else {
                    emptyColor.copy(alpha = alpha)
                }

                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(cellSize, cellSize),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
            }
        }
        } // end Row scroll wrapper

        Spacer(Modifier.height(Spacing.sm))

        // Legend row: "Less" [4 gradient cells] "More"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Less", style = MaterialTheme.typography.labelSmall, color = labelColor)
            Spacer(Modifier.width(4.dp))
            val legendAlphas = listOf(0f, 0.3f, 0.6f, 1.0f)
            legendAlphas.forEach { a ->
                val color = if (a == 0f) emptyColor else accentColor.copy(alpha = 0.2f + a * 0.8f)
                Canvas(modifier = Modifier.size(10.dp)) {
                    drawRoundRect(
                        color = color,
                        cornerRadius = CornerRadius(1.dp.toPx()),
                    )
                }
                Spacer(Modifier.width(2.dp))
            }
            Text("More", style = MaterialTheme.typography.labelSmall, color = labelColor)
        }
    }
}
