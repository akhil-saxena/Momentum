package com.momentum.app.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

/**
 * Upright bands of colour side by side, one per goal worked on: the first version's way of
 * showing what a day held. Edges are hard and land on whole pixels, so bands neither blur
 * into each other nor leave hairlines between them.
 */
fun Modifier.stripes(colors: List<Color>): Modifier = if (colors.isEmpty()) this else drawBehind {
    val n = colors.size
    var left = 0f
    colors.forEachIndexed { i, color ->
        val right = kotlin.math.round(size.width * (i + 1) / n)
        drawRect(color, Offset(left, 0f), Size(right - left, size.height))
        left = right
    }
}

/** How strongly a goal's colour is laid behind a day's number: more once the day's target was met. */
fun stripeAlpha(dark: Boolean, full: Boolean): Float = when {
    dark -> if (full) 0.38f else 0.22f
    else -> if (full) 0.40f else 0.20f
}
