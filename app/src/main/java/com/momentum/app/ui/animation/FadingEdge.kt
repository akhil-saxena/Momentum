package com.momentum.app.ui.animation

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Adds a soft fade-out gradient at the top and bottom edges of a scrollable container.
 * Uses alpha masking via CompositingStrategy.Offscreen for clean transparency.
 */
fun Modifier.fadingEdges(
    topFade: Dp = 16.dp,
    bottomFade: Dp = 16.dp,
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        if (topFade > 0.dp) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black),
                    startY = 0f,
                    endY = topFade.toPx(),
                ),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
            )
        }
        if (bottomFade > 0.dp) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startY = size.height - bottomFade.toPx(),
                    endY = size.height,
                ),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
            )
        }
    }
