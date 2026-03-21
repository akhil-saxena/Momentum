package com.momentum.app.ui.components.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.app.data.model.DailyTrendPoint
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.formatNum
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TrendLineChart(
    data: List<DailyTrendPoint>,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    if (data.size < 2) return

    val maxVal = data.maxOf { maxOf(it.logged, it.targetPace ?: 0.0) }.coerceAtLeast(0.01)
    val targetColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelStyle = TextStyle(fontSize = 10.sp, color = labelColor)
    val targetLabelStyle = TextStyle(fontSize = 9.sp, color = targetColor)
    val textMeasurer = rememberTextMeasurer()

    // Animated line draw progress 0 -> 1
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(data) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(800))
    }

    // Pre-measure axis labels
    val maxLabel = formatNum(maxVal)
    val readableDateFormat = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    val firstDate = LocalDate.parse(data.first().date).format(readableDateFormat)
    val lastDate = LocalDate.parse(data.last().date).format(readableDateFormat)
    val firstTarget = data.firstOrNull()?.targetPace
    val targetLabel = if (firstTarget != null && firstTarget > 0) "Target: ${formatNum(firstTarget)}/day" else null

    MomentumCard(modifier = modifier) {
        Text(
            "30-Day Trend",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(Spacing.md))
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            val leftPad = 36.dp.toPx()
            val bottomPad = 18.dp.toPx()
            val topPad = 4.dp.toPx()
            val chartWidth = size.width - leftPad
            val chartHeight = size.height - bottomPad - topPad
            val stepX = chartWidth / (data.size - 1).coerceAtLeast(1)

            // Y-axis labels: "0" at bottom-left, max at top-left
            drawText(
                textMeasurer = textMeasurer,
                text = "0",
                style = labelStyle,
                topLeft = Offset(0f, topPad + chartHeight - 6.sp.toPx()),
            )
            drawText(
                textMeasurer = textMeasurer,
                text = maxLabel,
                style = labelStyle,
                topLeft = Offset(0f, topPad),
            )

            // X-axis labels: first date at left, last date at right
            drawText(
                textMeasurer = textMeasurer,
                text = firstDate,
                style = labelStyle,
                topLeft = Offset(leftPad, topPad + chartHeight + 2.dp.toPx()),
            )
            val lastMeasured = textMeasurer.measure(lastDate, labelStyle)
            drawText(
                textMeasurer = textMeasurer,
                text = lastDate,
                style = labelStyle,
                topLeft = Offset(
                    size.width - lastMeasured.size.width,
                    topPad + chartHeight + 2.dp.toPx(),
                ),
            )

            // Target pace dashed line
            if (firstTarget != null && firstTarget > 0) {
                val targetY = topPad + chartHeight - ((firstTarget / maxVal) * chartHeight).toFloat()
                drawLine(
                    color = targetColor,
                    start = Offset(leftPad, targetY),
                    end = Offset(size.width, targetY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(8.dp.toPx(), 4.dp.toPx()),
                    ),
                )
                // Target label next to the dashed line
                if (targetLabel != null) {
                    val tMeasured = textMeasurer.measure(targetLabel, targetLabelStyle)
                    drawText(
                        textMeasurer = textMeasurer,
                        text = targetLabel,
                        style = targetLabelStyle,
                        topLeft = Offset(
                            size.width - tMeasured.size.width - 4.dp.toPx(),
                            targetY - tMeasured.size.height - 2.dp.toPx(),
                        ),
                    )
                }
            }

            // Determine how many points to draw based on animation progress
            val visibleCount = (data.size * animProgress.value).toInt().coerceAtLeast(1)

            // Build line path
            val linePath = Path()
            for (i in 0 until visibleCount) {
                val point = data[i]
                val x = leftPad + i * stepX
                val y = topPad + chartHeight - ((point.logged / maxVal) * chartHeight).toFloat()
                if (i == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
            }

            // Fill under the line (semi-transparent accent at 10% alpha)
            val fillPath = Path().apply {
                addPath(linePath)
                val lastVisibleX = leftPad + (visibleCount - 1) * stepX
                lineTo(lastVisibleX, topPad + chartHeight)
                lineTo(leftPad, topPad + chartHeight)
                close()
            }
            drawPath(
                fillPath,
                color = accentColor.copy(alpha = 0.10f),
            )

            // Logged line
            drawPath(
                linePath,
                color = accentColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )

            // Dots on non-zero days
            for (i in 0 until visibleCount) {
                val point = data[i]
                if (point.logged > 0) {
                    val x = leftPad + i * stepX
                    val y = topPad + chartHeight - ((point.logged / maxVal) * chartHeight).toFloat()
                    drawCircle(color = accentColor, radius = 3.dp.toPx(), center = Offset(x, y))
                }
            }
        }
    }
}
