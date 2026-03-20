package com.momentum.app.ui.components.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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

@Composable
fun TrendLineChart(
    data: List<DailyTrendPoint>,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    if (data.size < 2) return

    val maxVal = data.maxOf { maxOf(it.logged, it.targetPace ?: 0.0) }.coerceAtLeast(0.01)
    val targetColor = MaterialTheme.colorScheme.outlineVariant

    MomentumCard(modifier = modifier) {
        Text(
            "30-Day Trend",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(Spacing.md))
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val stepX = size.width / (data.size - 1)

            // Target pace dashed line
            val firstTarget = data.firstOrNull()?.targetPace
            if (firstTarget != null && firstTarget > 0) {
                val y = size.height - ((firstTarget / maxVal) * size.height * 0.9f).toFloat()
                drawLine(
                    color = targetColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(8.dp.toPx(), 4.dp.toPx()),
                    ),
                )
            }

            // Logged line
            val path = Path()
            data.forEachIndexed { i, point ->
                val x = i * stepX
                val y = size.height - ((point.logged / maxVal) * size.height * 0.9f).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path,
                color = accentColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )

            // Dots
            data.forEachIndexed { i, point ->
                if (point.logged > 0) {
                    val x = i * stepX
                    val y = size.height - ((point.logged / maxVal) * size.height * 0.9f).toFloat()
                    drawCircle(color = accentColor, radius = 3.dp.toPx(), center = Offset(x, y))
                }
            }
        }
    }
}
