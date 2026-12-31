package com.momentum.app.ui.animation

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private val EdgeFade = 16.dp

/**
 * Fades a scrolling page out at its top and bottom edges, by as much as there is scrolled out
 * of view beyond each: at rest nothing is washed out, so the first card keeps its crisp top
 * and the last one its bottom.
 */
fun Modifier.fadingEdges(state: ScrollState): Modifier = fade(
    above = { state.value.toFloat() },
    below = { (state.maxValue - state.value).toFloat() },
)

fun Modifier.fadingEdges(state: LazyListState): Modifier = fade(
    above = { if (state.firstVisibleItemIndex > 0) FAR else state.firstVisibleItemScrollOffset.toFloat() },
    below = {
        val info = state.layoutInfo
        val last = info.visibleItemsInfo.lastOrNull()
        when {
            last == null || !state.canScrollForward -> 0f
            last.index < info.totalItemsCount - 1 -> FAR
            else -> (last.offset + last.size - (info.viewportEndOffset - info.afterContentPadding)).toFloat()
        }
    },
)

fun Modifier.fadingEdges(state: LazyStaggeredGridState): Modifier = fade(
    above = { if (state.firstVisibleItemIndex > 0) FAR else state.firstVisibleItemScrollOffset.toFloat() },
    below = {
        val info = state.layoutInfo
        val items = info.visibleItemsInfo
        when {
            items.isEmpty() || !state.canScrollForward -> 0f
            items.none { it.index == info.totalItemsCount - 1 } -> FAR
            // Columns end at different heights; the longest one is what is left to scroll.
            else -> (items.maxOf { it.offset.y + it.size.height } - (info.viewportEndOffset - info.afterContentPadding)).toFloat()
        }
    },
)

/** More is out of view than the fade is tall. */
private const val FAR = Float.MAX_VALUE

/** Masks the content's own alpha, off screen, so whatever is behind the page shows through. */
private fun Modifier.fade(above: () -> Float, below: () -> Float): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val top = above().coerceIn(0f, EdgeFade.toPx())
        if (top > 0f) {
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), 0f, top), blendMode = BlendMode.DstIn)
        }
        val bottom = below().coerceIn(0f, EdgeFade.toPx())
        if (bottom > 0f) {
            drawRect(
                Brush.verticalGradient(listOf(Color.Black, Color.Transparent), size.height - bottom, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
    }
