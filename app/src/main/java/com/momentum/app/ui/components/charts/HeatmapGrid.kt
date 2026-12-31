package com.momentum.app.ui.components.charts

import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.theme.cardTitle
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import java.time.temporal.TemporalAdjusters
import com.momentum.app.ui.theme.LocalWeekStart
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
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = labelColor)
    val textMeasurer = rememberTextMeasurer()

    val lookup = dailyTotals.associate { it.date to it.total }
    val maxVal = dailyTotals.maxOfOrNull { it.total }?.coerceAtLeast(0.01) ?: 1.0

    val weekStart = LocalWeekStart.current
    val today = LocalDate.parse(todayStr)
    val firstDay: LocalDate = startDate?.let { LocalDate.parse(it) } ?: today.minusWeeks(11)
    // Never past today: weeks that have not happened yet carry no activity.
    val lastDay: LocalDate = minOf(endDate?.let { LocalDate.parse(it) } ?: today, today)
    if (lastDay.isBefore(firstDay)) return

    // One fade-in sweep across the columns when the card first appears
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        animProgress.animateTo(1f, animationSpec = tween(durationMillis = 600))
    }

    MomentumCard(modifier = modifier) {
        Text("Activity", style = MaterialTheme.typography.cardTitle)
        // No count here: the grid shows only the weeks that fit, so a total could disagree
        // with what is on screen.
        Text(
            text = "Each square is a day; stronger means more logged",
            style = MaterialTheme.typography.bodySmall,
            color = labelColor,
        )
        Spacer(Modifier.height(Spacing.lg))
        val gapDp = 2.dp
        val labelsDp = 16.dp

        // The grid shows as many of the most recent weeks as fit the card, so it never
        // scrolls sideways (it sits in a swipeable pager on the goal screen).
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val classic = AppLook.classic
            val maxCols = ((maxWidth - labelsDp) / (12.dp + gapDp)).toInt().coerceAtLeast(4)
            // The classic look fills the card from side to side: squares grow by the little that
            // is left over, and weeks from before it all began are there but fainter.
            val cellDp = if (classic) (maxWidth - labelsDp + gapDp) / maxCols - gapDp else 12.dp
            val earliest = lastDay.with(TemporalAdjusters.previousOrSame(weekStart))
                .minusWeeks((maxCols - 1).toLong())
            val gridStart = if (classic) earliest else maxOf(firstDay.with(TemporalAdjusters.previousOrSame(weekStart)), earliest)
            val totalDays = ChronoUnit.DAYS.between(gridStart, lastDay).toInt() + 1
            val cols = (totalDays + 6) / 7

            Canvas(modifier = // Same height as the bar chart beside it in the pager
            Modifier.fillMaxWidth().height(if (classic) 18.dp + (cellDp + gapDp) * 7 else 132.dp)) {
                val dayLabelWidth = labelsDp.toPx()
                val monthLabelHeight = 18.dp.toPx()
                val cellSize = cellDp.toPx()
                val gap = gapDp.toPx()

                // Only Monday, Wednesday and Friday are labelled; seven letters in a column
                // is noise. Rows follow the chosen first day of the week.
                for (row in 0 until 7) {
                    val label = when (weekStart.plus(row.toLong())) {
                        DayOfWeek.MONDAY -> "M"
                        DayOfWeek.WEDNESDAY -> "W"
                        DayOfWeek.FRIDAY -> "F"
                        else -> continue
                    }
                    val y = monthLabelHeight + row * (cellSize + gap) + cellSize * 0.5f
                    drawText(
                        textMeasurer = textMeasurer,
                        text = label,
                        style = labelStyle,
                        topLeft = Offset(0f, y - 7.sp.toPx()),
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
                        drawText(
                            textMeasurer = textMeasurer,
                            text = monthName,
                            style = labelStyle,
                            topLeft = Offset(dayLabelWidth + col * (cellSize + gap), 0f),
                        )
                    }
                }

                // Heatmap cells
                for (day in 0 until totalDays) {
                    val date = gridStart.plusDays(day.toLong())
                    val col = day / 7
                    val row = (date.dayOfWeek.value - weekStart.value + 7) % 7
                    val x = dayLabelWidth + col * (cellSize + gap)
                    val y = monthLabelHeight + row * (cellSize + gap)

                    val logged = lookup[date.toString()] ?: 0.0
                    val intensity = (logged / maxVal).toFloat().coerceIn(0f, 1f)
                    val alpha = (animProgress.value * cols - col).coerceIn(0f, 1f)
                    val color = if (intensity > 0) {
                        accentColor.copy(alpha = (0.2f + intensity * 0.8f) * alpha)
                    } else {
                        emptyColor.copy(alpha = if (date < firstDay) alpha * 0.45f else alpha)
                    }

                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(cellSize, cellSize),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                    )
                }
            }
        }
    }
}
