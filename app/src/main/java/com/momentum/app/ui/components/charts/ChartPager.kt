package com.momentum.app.ui.components.charts

import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.theme.accentFill
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.Spacing

/**
 * Shows several chart cards in the space of one: swipe sideways to move between them, with
 * dots underneath saying how many there are and which one is showing.
 *
 * Pages must not scroll horizontally themselves, or the two gestures compete.
 *
 * @param pages One composable per chart card, in order. With a single page the dots are hidden.
 */
@Composable
fun ChartPager(
    pages: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
) {
    if (pages.isEmpty()) return
    if (pages.size == 1) {
        Box(modifier) { pages[0]() }
        return
    }
    // The first version simply listed its charts, and so does its look.
    if (AppLook.classic) {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.md)) { pages.forEach { it() } }
        return
    }
    val pagerState = rememberPagerState { pages.size }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = Spacing.md,
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            pages[page]()
        }
        Spacer(Modifier.height(Spacing.md))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.semantics {
                contentDescription = "Chart ${pagerState.currentPage + 1} of ${pages.size}"
            },
        ) {
            repeat(pages.size) { index ->
                val active = pagerState.currentPage == index
                val width by animateDpAsState(if (active) 18.dp else 6.dp, label = "dotWidth")
                val color by animateColorAsState(
                    if (active) MaterialTheme.colorScheme.accentFill else MaterialTheme.colorScheme.outline,
                    label = "dotColor",
                )
                Box(Modifier.size(width = width, height = 6.dp).background(color, CircleShape))
            }
        }
    }
}
