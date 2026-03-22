package com.momentum.app.ui.components.charts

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
    val n = visibleData.size
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = TextStyle(fontSize = 9.sp, color = labelColor)

    val animProgress = remember(days, showLine) { Animatable(0f) }
    LaunchedEffect(days, showLine) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(500))
    }

    MomentumCard(modifier = modifier) {
        // Header + compact toggles
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (days == 7) "This Week" else "Last 2 Weeks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(selected = days == 7, onClick = { days = 7 }, label = { Text("7d", style = MaterialTheme.typography.labelSmall) }, modifier = Modifier.height(28.dp))
                FilterChip(selected = days == 14, onClick = { days = 14 }, label = { Text("14d", style = MaterialTheme.typography.labelSmall) }, modifier = Modifier.height(28.dp))
            }
        }
        if (targetPace != null && targetPace > 0) {
            Text("Target: ${formatNum(targetPace)}/day", style = MaterialTheme.typography.labelSmall, color = labelColor)
        }
        Spacer(Modifier.height(Spacing.md))

        // Chart with Y-axis
        val leftPad = 30.dp
        val bottomPad = if (days > 7) 48.dp else 24.dp
        val chartTotalHeight = if (days > 7) 155.dp else 125.dp

        Canvas(modifier = Modifier.fillMaxWidth().height(chartTotalHeight)) {
            val leftPadPx = leftPad.toPx()
            val bottomPadPx = bottomPad.toPx()
            val chartWidth = size.width - leftPadPx
            val chartHeight = size.height - bottomPadPx
            val segmentWidth = chartWidth / n

            // Y-axis: 0 at bottom, max at top, mid in middle
            val zeroLayout = textMeasurer.measure("0", axisStyle)
            drawText(zeroLayout, topLeft = Offset(0f, chartHeight - zeroLayout.size.height))
            val maxLayout = textMeasurer.measure(formatNum(maxVal), axisStyle)
            drawText(maxLayout, topLeft = Offset(0f, 0f))
            val midVal = maxVal / 2
            val midY = chartHeight * 0.5f
            val midLayout = textMeasurer.measure(formatNum(midVal), axisStyle)
            drawText(midLayout, topLeft = Offset(0f, midY - midLayout.size.height / 2))

            // Grid lines
            drawLine(labelColor.copy(alpha = 0.1f), Offset(leftPadPx, midY), Offset(size.width, midY), 0.5.dp.toPx())
            drawLine(labelColor.copy(alpha = 0.1f), Offset(leftPadPx, chartHeight), Offset(size.width, chartHeight), 0.5.dp.toPx())

            // Target pace dashed line
            if (targetPace != null && targetPace > 0) {
                val y = chartHeight - ((targetPace / maxVal) * chartHeight).toFloat()
                drawLine(targetColor, Offset(leftPadPx, y), Offset(size.width, y), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 3.dp.toPx())))
            }

            if (showLine) {
                val visibleCount = (n * animProgress.value).toInt().coerceAtLeast(1)
                val path = Path()
                for (i in 0 until visibleCount) {
                    val cx = leftPadPx + segmentWidth * i + segmentWidth / 2
                    val y = chartHeight - ((visibleData[i].logged / maxVal) * chartHeight).toFloat()
                    if (i == 0) path.moveTo(cx, y) else path.lineTo(cx, y)
                }
                drawPath(path, accentColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                for (i in 0 until visibleCount) {
                    if (visibleData[i].logged > 0) {
                        val cx = leftPadPx + segmentWidth * i + segmentWidth / 2
                        val y = chartHeight - ((visibleData[i].logged / maxVal) * chartHeight).toFloat()
                        drawCircle(accentColor, 3.dp.toPx(), Offset(cx, y))
                    }
                }
            } else {
                val barWidth = segmentWidth * 0.5f
                visibleData.forEachIndexed { i, point ->
                    val cx = leftPadPx + segmentWidth * i + segmentWidth / 2
                    val fullHeight = ((point.logged / maxVal) * chartHeight).toFloat()
                    val barHeight = fullHeight * animProgress.value
                    val barColor = if (point.logged > 0) accentColor else accentColor.copy(alpha = 0.15f)
                    val h = if (point.logged == 0.0) 2.dp.toPx() else barHeight
                    drawRoundRect(barColor, Offset(cx - barWidth / 2, chartHeight - h), Size(barWidth, h), CornerRadius(3.dp.toPx()))
                }
            }

            // X-axis labels
            val dateFormat = DateTimeFormatter.ofPattern("d", Locale.getDefault())
            val monthFormat = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
            visibleData.forEachIndexed { i, point ->
                val cx = leftPadPx + segmentWidth * i + segmentWidth / 2
                val isToday = point.date == LocalDate.now().toString()
                val parsed = try { LocalDate.parse(point.date) } catch (_: Exception) { null }
                val label = if (days <= 7) {
                    parsed?.dayOfWeek?.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault()) ?: ""
                } else {
                    parsed?.format(monthFormat) ?: ""
                }
                val style = axisStyle.copy(
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (isToday) accentColor else labelColor,
                )
                val measured = textMeasurer.measure(label, style)
                if (days > 7) {
                    val labelY = chartHeight + 12.dp.toPx()
                    rotate(-45f, pivot = Offset(cx, labelY)) {
                        drawText(measured, topLeft = Offset(cx - measured.size.width / 2, labelY))
                    }
                } else {
                    drawText(measured, topLeft = Offset(cx - measured.size.width / 2, chartHeight + 8.dp.toPx()))
                }
            }
        }

        Spacer(Modifier.height(Spacing.xs))

        // Compact Bar/Line toggle
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = !showLine, onClick = { showLine = false }, label = { Text("Bar", style = MaterialTheme.typography.labelSmall) }, modifier = Modifier.height(28.dp))
            Spacer(Modifier.padding(horizontal = 2.dp))
            FilterChip(selected = showLine, onClick = { showLine = true }, label = { Text("Line", style = MaterialTheme.typography.labelSmall) }, modifier = Modifier.height(28.dp))
        }
    }
}
