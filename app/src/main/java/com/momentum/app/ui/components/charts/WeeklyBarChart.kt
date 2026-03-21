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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.WeeklyTrendPoint
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.formatNum

@Composable
fun WeeklyBarChart(data: List<WeeklyTrendPoint>, modifier: Modifier = Modifier) {
    if (data.isEmpty()) return

    val accentColor = MaterialTheme.colorScheme.primary
    val accentHalf = accentColor.copy(alpha = 0.5f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val maxVal = data.maxOf { it.totalLogged }.coerceAtLeast(1.0)

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        animProgress.animateTo(1f, animationSpec = tween(500))
    }

    MomentumCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Weekly Trend",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                formatNum(maxVal),
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
            )
        }
        Spacer(Modifier.height(Spacing.md))

        // Value labels
        Row(modifier = Modifier.fillMaxWidth()) {
            data.forEach { point ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(formatNum(point.totalLogged), style = MaterialTheme.typography.labelSmall, color = labelColor, textAlign = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.height(2.dp))

        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val n = data.size
            val segmentWidth = size.width / n
            val barWidth = segmentWidth * 0.5f

            data.forEachIndexed { i, point ->
                val cx = segmentWidth * i + segmentWidth / 2
                val fullBarHeight = ((point.totalLogged / maxVal) * size.height * 0.85f).toFloat()
                val barHeight = fullBarHeight * animProgress.value
                val barBrush = Brush.verticalGradient(
                    colors = listOf(accentColor, accentHalf),
                    startY = size.height - barHeight,
                    endY = size.height,
                )
                drawRoundRect(
                    brush = barBrush,
                    topLeft = Offset(cx - barWidth / 2, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(2.dp))

        // Week labels
        Row(modifier = Modifier.fillMaxWidth()) {
            data.forEachIndexed { i, point ->
                val isCurrent = i == data.lastIndex
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        point.weekLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCurrent) accentColor else labelColor,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
