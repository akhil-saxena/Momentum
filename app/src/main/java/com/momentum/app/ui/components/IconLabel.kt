package com.momentum.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** How tall capital letters and digits stand, as a share of the font size, in Plus Jakarta Sans. */
private const val CAP_HEIGHT = 0.7f

/**
 * A small icon with a short piece of text after it, for the detail lines on cards: a due date,
 * a streak, a checklist count.
 *
 * Centring an icon against a line of text puts it against the line box, which reaches below
 * the letters, so the icon looks as if it has slipped down. Here the icon is centred on the
 * capitals instead, and sized from the text so the pair reads as one item. Several of these in
 * a row line up with each other and with plain text when the row aligns by baseline.
 *
 * With no [text] the icon stands alone but still sits where it would beside text.
 */
@Composable
fun IconLabel(
    icon: ImageVector,
    text: String?,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    textColor: Color = tint,
    style: TextStyle = MaterialTheme.typography.labelSmall,
    iconDescription: String? = null,
    gap: Dp = 3.dp,
    /** Shifts the icon left by this much, for glyphs drawn with empty space on their left. */
    iconInset: Dp = 0.dp,
) {
    val density = LocalDensity.current
    val fontPx = with(density) { style.fontSize.toPx() }
    val iconSize = with(density) { (fontPx * 1.2f).toDp() }
    val capPx = fontPx * CAP_HEIGHT

    Row(modifier = modifier) {
        Icon(
            imageVector = icon,
            contentDescription = iconDescription,
            tint = tint,
            modifier = Modifier
                .offset(x = -iconInset)
                .size(iconSize)
                // The baseline as the icon sees it: half the capitals' height below its middle.
                .alignBy { ((it.measuredHeight + capPx) / 2f).roundToInt() },
        )
        if (!text.isNullOrEmpty()) Spacer(Modifier.width((gap - iconInset).coerceAtLeast(0.dp)))
        Text(
            text = text.orEmpty(),
            style = style,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.alignByBaseline(),
        )
    }
}
