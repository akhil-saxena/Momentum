package com.momentum.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.Spacing

/**
 * Thin horizontal divider line for separating content sections.
 *
 * @param withPadding When true (default), adds vertical spacing around the divider.
 */
@Composable
fun MomentumDivider(
    modifier: Modifier = Modifier,
    withPadding: Boolean = true,
) {
    HorizontalDivider(
        modifier = modifier.then(
            if (withPadding) Modifier.padding(vertical = Spacing.sm)
            else Modifier
        ),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}
