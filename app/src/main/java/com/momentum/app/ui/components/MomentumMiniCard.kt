package com.momentum.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.Elevation
import com.momentum.app.ui.theme.Radius

/**
 * Compact card variant with reduced padding and elevation, used for inline list items.
 *
 * @param onClick Optional click handler; when provided the card becomes tappable.
 */
@Composable
fun MomentumMiniCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick)
                else Modifier
            ),
        shape = RoundedCornerShape(Radius.md),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = Elevation.miniCard),
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = ComponentSize.miniCardPaddingH,
                vertical = ComponentSize.miniCardPaddingV,
            ),
        ) {
            content()
        }
    }
}
