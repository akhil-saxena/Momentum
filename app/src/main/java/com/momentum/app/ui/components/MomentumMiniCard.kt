package com.momentum.app.ui.components

import com.momentum.app.ui.theme.Ui
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.raised
import com.momentum.app.ui.theme.cardBorder
import com.momentum.app.ui.animation.bounceOnClick

/**
 * Compact card variant with reduced padding, used for inline list items.
 *
 * @param onClick Optional click handler; when provided the card becomes tappable.
 */
@Composable
fun MomentumMiniCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = Ui.field
    val cardModifier = modifier.fillMaxWidth().raised(shape)
    val body: @Composable () -> Unit = {
        Box(
            modifier = Modifier.padding(
                horizontal = ComponentSize.miniCardPaddingH,
                vertical = ComponentSize.miniCardPaddingV,
            ),
        ) { content() }
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = cardModifier.bounceOnClick(0.98f), shape = shape, color = MaterialTheme.colorScheme.surface, border = cardBorder(), content = body)
    } else {
        Surface(modifier = cardModifier, shape = shape, color = MaterialTheme.colorScheme.surface, border = cardBorder(), content = body)
    }
}
