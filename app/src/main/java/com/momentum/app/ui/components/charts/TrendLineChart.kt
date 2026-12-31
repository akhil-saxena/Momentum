package com.momentum.app.ui.components.charts

import com.momentum.app.ui.theme.cardTitle
import com.momentum.app.ui.theme.asInk
import com.momentum.app.util.formatAmount
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import com.momentum.app.ui.components.MomentumChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.app.data.model.DailyTrendPoint
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.formatNum
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

/**
 * Bar chart of what was logged each day over the last one or two weeks.
 *
 * Deliberately sparse: the total is stated in words above the bars, so the chart carries no
 * axis numbers or grid, only a baseline, the bars, and day labels. Today's label is
 * highlighted, and a dashed line marks the daily target when the goal has one.
 *
 * @param data Daily totals, oldest first; the most recent 7 or 14 are shown.
 * @param unit The goal's unit, used in the summary line ("2 hours").
 */
@Composable
fun TrendLineChart(
    data: List<DailyTrendPoint>,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    unit: String = "",
) {
    if (data.isEmpty()) return

    var days by remember { mutableIntStateOf(7) }

    val visibleData = data.takeLast(days)
    if (visibleData.isEmpty()) return

    val maxVal = visibleData.maxOf { maxOf(it.logged, it.targetPace ?: 0.0) }.coerceAtLeast(0.01)
    val targetPace = visibleData.firstOrNull()?.targetPace
    val total = visibleData.sumOf { it.logged }
    // A target that rounds to zero, or would sit on the baseline, is noise rather than a guide
    val showTarget = targetPace != null && targetPace >= 0.1 && targetPace / maxVal >= 0.08
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val baselineColor = MaterialTheme.colorScheme.outlineVariant
    val emptyBarColor = MaterialTheme.colorScheme.outlineVariant
    val todayColor = accentColor.asInk
    val n = visibleData.size
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = labelColor)
    val today = remember { LocalDate.now().toString() }

    val animProgress = remember(days) { Animatable(0f) }
    LaunchedEffect(days) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(500))
    }

    MomentumCard(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (days == 7) "Last 7 days" else "Last 14 days",
                    style = MaterialTheme.typography.cardTitle,
                )
                Text(
                    text = buildString {
                        append(if (total > 0) "${formatAmount(total, unit)} logged" else "Nothing logged")
                        if (showTarget) append(" \u00B7 target ${formatNum(targetPace!!)} a day")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = labelColor,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MomentumChip(selected = days == 7, onClick = { days = 7 }, label = "7d", modifier = Modifier.height(30.dp))
                MomentumChip(selected = days == 14, onClick = { days = 14 }, label = "14d", modifier = Modifier.height(30.dp))
            }
        }
        Spacer(Modifier.height(Spacing.lg))

        // Same height in both ranges, so the card does not resize inside the pager
        Canvas(modifier = Modifier.fillMaxWidth().height(132.dp)) {
            val labelBand = 22.dp.toPx()
            val chartHeight = size.height - labelBand
            val segmentWidth = size.width / n
            // Bars fill most of their slot in both ranges, so each one visibly sits on its label
            val barWidth = kotlin.math.round((segmentWidth * 0.62f).coerceAtMost(30.dp.toPx()))
            val radius = CornerRadius(barWidth / 3)

            // Baseline
            drawLine(baselineColor, Offset(0f, chartHeight), Offset(size.width, chartHeight), 1.dp.toPx())

            // Daily target, when there is one
            if (showTarget && targetPace != null) {
                val y = chartHeight - ((targetPace / maxVal) * chartHeight).toFloat()
                drawLine(
                    labelColor.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx())),
                )
            }

            visibleData.forEachIndexed { i, point ->
                // Whole pixels, so bars and labels share exactly the same centre
                val cx = kotlin.math.round(segmentWidth * i + segmentWidth / 2)

                // Bar: a short stub on empty days so the row of days still reads as a row
                if (point.logged > 0) {
                    val h = (((point.logged / maxVal) * (chartHeight - 4.dp.toPx())).toFloat() * animProgress.value)
                        .coerceAtLeast(4.dp.toPx())
                    drawRoundRect(accentColor, Offset(cx - barWidth / 2, chartHeight - h), Size(barWidth, h), radius)
                } else {
                    val h = 4.dp.toPx()
                    drawRoundRect(emptyBarColor, Offset(cx - barWidth / 2, chartHeight - h), Size(barWidth, h), CornerRadius(h / 2))
                }

                // Day label: weekday initial for a week, day of month for two weeks
                val parsed = try { LocalDate.parse(point.date) } catch (_: Exception) { null }
                val label = when {
                    parsed == null -> ""
                    days <= 7 -> parsed.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
                    // Two weeks: label every other day, counting back from today, so the
                    // row of numbers has room to breathe and today is always labelled.
                    (n - 1 - i) % 2 == 0 -> parsed.dayOfMonth.toString()
                    else -> ""
                }
                val isToday = point.date == today
                val measured = textMeasurer.measure(
                    label,
                    axisStyle.copy(
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isToday) todayColor else labelColor,
                    ),
                )
                drawText(measured, topLeft = Offset(kotlin.math.round(cx - measured.size.width / 2f), chartHeight + 7.dp.toPx()))
            }
        }
    }
}
