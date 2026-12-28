package com.momentum.app.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * How much room the window gives the app, decided once at the top and read by screens.
 *
 * @property wide the window is wide enough for two columns of cards: a tablet, or a foldable
 *   opened out.
 * @property twoPane the window is wide and not much taller than it is wide (landscape or
 *   squarish), so a screen can put two things side by side instead of stacking them.
 * @property listDetail the window is wide enough to keep a list on screen with the chosen
 *   item open beside it, rather than opening the item over the list.
 * @property compactHeight the window is short, as a phone on its side: navigation moves to a
 *   rail at the side and headers tighten, leaving the height to the content.
 */
data class WindowLayout(
    val wide: Boolean = false,
    val twoPane: Boolean = false,
    val compactHeight: Boolean = false,
    val listDetail: Boolean = false,
) {
    /** Columns for a grid of cards. */
    val columns: Int get() = if (wide) 2 else 1

    companion object {
        /** Narrower than this and the app is laid out as on a phone. */
        val WIDE_FROM = 700.dp

        /** From this width a list and its open item fit side by side. */
        val LIST_DETAIL_FROM = 840.dp

        /** Shorter than this and the window counts as short. */
        val COMPACT_HEIGHT_BELOW = 480.dp

        /** Width of a single column of content, as on a phone. */
        val READING_WIDTH = 640.dp

        /** Widest the home tabs grow before they are centred with space either side. */
        val MAX_WIDTH = 1080.dp

        /** Below this width-to-height ratio a wide window is still treated as a tall page. */
        private const val TWO_PANE_ASPECT = 0.8f

        fun of(width: Dp, height: Dp): WindowLayout {
            val wide = width >= WIDE_FROM
            return WindowLayout(
                wide = wide,
                twoPane = wide && width.value / height.value >= TWO_PANE_ASPECT,
                compactHeight = height < COMPACT_HEIGHT_BELOW,
                listDetail = wide && width >= LIST_DETAIL_FROM && width.value / height.value >= TWO_PANE_ASPECT,
            )
        }
    }
}

val LocalWindowLayout = staticCompositionLocalOf { WindowLayout() }

/** Keeps a screen at phone width in the middle of a wide window. On a phone it changes nothing. */
@Composable
fun ReadingWidth(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(modifier = Modifier.widthIn(max = WindowLayout.READING_WIDTH).fillMaxHeight()) { content() }
    }
}

/** The same as [ReadingWidth], as a modifier for a screen's root. */
fun Modifier.readingWidth(): Modifier =
    fillMaxSize().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = WindowLayout.READING_WIDTH)
