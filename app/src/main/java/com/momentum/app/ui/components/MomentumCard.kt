package com.momentum.app.ui.components

import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.momentum.app.ui.theme.Ui
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.raised
import com.momentum.app.ui.theme.cardBorder
import com.momentum.app.ui.animation.bounceOnClick

/**
 * Standard full-width card: a borderless, softly shadowed surface with generous corners.
 *
 * @param padding Inner padding applied to the content column.
 * @param onClick When set, the whole card is tappable with a ripple clipped to its shape.
 * @param onLongClick Optional long-press action; only used together with [onClick].
 * @param content Composable content laid out in a vertical [Column].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MomentumCard(
    modifier: Modifier = Modifier,
    padding: Dp = ComponentSize.cardPadding,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    /** Washes the card with a colour, as a coloured note has. */
    tint: androidx.compose.ui.graphics.Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = Ui.card
    val surface = MaterialTheme.colorScheme.surface
    val container = tint?.copy(alpha = 0.13f)?.compositeOver(surface) ?: surface
    val cardModifier = modifier.fillMaxWidth().raised(shape)
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(padding), content = content)
    }
    if (onClick != null) {
        Surface(
            modifier = cardModifier.bounceOnClick(0.98f),
            shape = shape,
            color = container,
            border = cardBorder(),
        ) {
            // The surface clips to the card shape, so the ripple follows the corners.
            Column(
                modifier = Modifier
                    .combinedClickable(
                        onClick = { Sfx.play(SoundEvent.TAP); onClick() },
                        onLongClick = onLongClick?.let { action -> { Sfx.play(SoundEvent.SHEET_OPEN); action() } },
                    )
                    .padding(padding),
                content = content,
            )
        }
    } else {
        Surface(
            modifier = cardModifier,
            shape = shape,
            color = container,
            border = cardBorder(),
            content = body,
        )
    }
}
