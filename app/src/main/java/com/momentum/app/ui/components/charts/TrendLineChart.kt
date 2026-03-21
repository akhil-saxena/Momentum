package com.momentum.app.ui.components.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.DailyTrendPoint
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.formatNum
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * 7-day bar chart showing daily logged amounts with optional target pace line.
 */
@Composable
fun TrendLineChart(
    data: List<DailyTrendPoint>,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    // Use last 7 days
    val last7 = data.takeLast(7)
    if (last7.isEmpty()) return

    val maxVal = last7.maxOf { maxOf(it.logged, it.targetPace ?: 0.0) }.coerceAtLeast(0.01)
    val targetPace = last7.firstOrNull()?.targetPace
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val targetColor = MaterialTheme.colorScheme.outlineVariant

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(data) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(500))
    }

    MomentumCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("This Week", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (targetPace != null && targetPace > 0) {
                Text("Target: ${formatNum(targetPace)}/day", style = MaterialTheme.typography.labelSmall, color = labelColor)
            }
        }
        Spacer(Modifier.height(Spacing.sm))

        // Value labels row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            last7.forEach { point ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        if (point.logged > 0) formatNum(point.logged) else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (point.logged > 0) accentColor else labelColor,
                        fontWeight = if (point.logged > 0) FontWeight.Medium else FontWeight.Normal,
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.xs))

        Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
            val barWidth = size.width / (last7.size * 2f)
            val gap = barWidth

            // Target pace dashed line
            if (targetPace != null && targetPace > 0) {
                val y = size.height - ((targetPace / maxVal) * size.height * 0.85f).toFloat()
                drawLine(
                    color = targetColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 3.dp.toPx())),
                )
            }

            // Bars
            last7.forEachIndexed { i, point ->
                val fullHeight = ((point.logged / maxVal) * size.height * 0.85f).toFloat()
                val barHeight = fullHeight * animProgress.value
                val x = i * (barWidth + gap) + gap / 2

                // Bar color: bright if logged > 0, muted if zero
                val barColor = if (point.logged > 0) accentColor else accentColor.copy(alpha = 0.15f)
                val minHeight = if (point.logged == 0.0) 2.dp.toPx() else barHeight

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, size.height - minHeight),
                    size = Size(barWidth, minHeight),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))

        // Day labels (Mon, Tue, etc.)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            last7.forEach { point ->
                val dayName = try {
                    LocalDate.parse(point.date).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                } catch (_: Exception) { "" }
                val isToday = point.date == java.time.LocalDate.now().toString()
                Text(
                    dayName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (isToday) accentColor else labelColor,
                )
            }
        }
    }
}
