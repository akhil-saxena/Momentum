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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.DailyTrendPoint
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.formatNum
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrendLineChart(
    data: List<DailyTrendPoint>,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    if (data.isEmpty()) return

    var days by remember { mutableIntStateOf(7) }
    var showLine by remember { mutableStateOf(false) }

    val visibleData = data.takeLast(days)
    if (visibleData.isEmpty()) return

    val maxVal = visibleData.maxOf { maxOf(it.logged, it.targetPace ?: 0.0) }.coerceAtLeast(0.01)
    val targetPace = visibleData.firstOrNull()?.targetPace
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val targetColor = MaterialTheme.colorScheme.outlineVariant

    val animProgress = remember(days, showLine) { Animatable(0f) }
    LaunchedEffect(days, showLine) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(500))
    }

    MomentumCard(modifier = modifier) {
        // Header: title + day toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (days == 7) "This Week" else "Last 2 Weeks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            SingleChoiceSegmentedButtonRow {
                SegmentedButton(selected = days == 7, onClick = { days = 7 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                    Text("7d", style = MaterialTheme.typography.labelSmall)
                }
                SegmentedButton(selected = days == 14, onClick = { days = 14 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                    Text("14d", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (targetPace != null && targetPace > 0) {
            Text("Target: ${formatNum(targetPace)}/day", style = MaterialTheme.typography.labelSmall, color = labelColor)
        }
        Spacer(Modifier.height(Spacing.sm))

        // Value labels row (only for bar mode)
        if (!showLine) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                visibleData.forEach { point ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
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
        }

        Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
            val barWidth = size.width / (visibleData.size * 2f)
            val gap = barWidth

            // Target pace dashed line
            if (targetPace != null && targetPace > 0) {
                val y = size.height - ((targetPace / maxVal) * size.height * 0.85f).toFloat()
                drawLine(targetColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 3.dp.toPx())))
            }

            if (showLine) {
                // Line mode
                val visibleCount = (visibleData.size * animProgress.value).toInt().coerceAtLeast(1)
                val stepX = size.width / (visibleData.size - 1).coerceAtLeast(1)
                val path = Path()
                for (i in 0 until visibleCount) {
                    val x = i * stepX.toFloat()
                    val y = size.height - ((visibleData[i].logged / maxVal) * size.height * 0.85f).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, accentColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                for (i in 0 until visibleCount) {
                    if (visibleData[i].logged > 0) {
                        val x = i * stepX.toFloat()
                        val y = size.height - ((visibleData[i].logged / maxVal) * size.height * 0.85f).toFloat()
                        drawCircle(accentColor, 3.dp.toPx(), Offset(x, y))
                    }
                }
            } else {
                // Bar mode
                visibleData.forEachIndexed { i, point ->
                    val fullHeight = ((point.logged / maxVal) * size.height * 0.85f).toFloat()
                    val barHeight = fullHeight * animProgress.value
                    val x = i * (barWidth + gap) + gap / 2
                    val barColor = if (point.logged > 0) accentColor else accentColor.copy(alpha = 0.15f)
                    val minHeight = if (point.logged == 0.0) 2.dp.toPx() else barHeight
                    drawRoundRect(barColor, Offset(x, size.height - minHeight), Size(barWidth, minHeight), CornerRadius(3.dp.toPx()))
                }
            }
        }
        Spacer(Modifier.height(Spacing.xs))

        // Day labels
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            visibleData.forEachIndexed { i, point ->
                val dayName = try {
                    LocalDate.parse(point.date).dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                } catch (_: Exception) { "" }
                val isToday = point.date == LocalDate.now().toString()
                // For 14-day, show every other label to avoid crowding
                val show = days <= 7 || i % 2 == 0 || isToday
                Text(
                    if (show) dayName else "",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (isToday) accentColor else labelColor,
                )
            }
        }

        Spacer(Modifier.height(Spacing.sm))

        // Bar / Line toggle at bottom
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            SingleChoiceSegmentedButtonRow {
                SegmentedButton(selected = !showLine, onClick = { showLine = false }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                    Text("Bar", style = MaterialTheme.typography.labelSmall)
                }
                SegmentedButton(selected = showLine, onClick = { showLine = true }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                    Text("Line", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
