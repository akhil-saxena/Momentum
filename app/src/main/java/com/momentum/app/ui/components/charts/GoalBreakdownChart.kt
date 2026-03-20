package com.momentum.app.ui.components.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.GoalDistributionItem
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.Spacing

@Composable
fun GoalBreakdownChart(data: List<GoalDistributionItem>, modifier: Modifier = Modifier) {
    if (data.isEmpty()) return

    MomentumCard(modifier = modifier) {
        Text(
            "Goal Breakdown",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(Spacing.md))

        // Stacked horizontal bar
        Canvas(modifier = Modifier.fillMaxWidth().height(24.dp)) {
            var x = 0f
            data.forEach { item ->
                val width = item.percentage * size.width
                val color = try {
                    Color(android.graphics.Color.parseColor(item.color))
                } catch (_: Exception) {
                    Color(0xFFE88D9B)
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, 0f),
                    size = Size(width, size.height),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
                x += width
            }
        }

        Spacer(Modifier.height(Spacing.md))

        // Legend
        data.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val dotColor = try {
                    Color(android.graphics.Color.parseColor(item.color))
                } catch (_: Exception) {
                    MaterialTheme.colorScheme.primary
                }
                Surface(
                    modifier = Modifier.size(8.dp),
                    shape = CircleShape,
                    color = dotColor,
                ) {}
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    item.name,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${(item.percentage * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
