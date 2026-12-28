package com.momentum.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.Ui

/**
 * Small label that says which goal or tag an item belongs to: the name on a soft tint of
 * its color. Text stays in the normal ink color so it is readable on any tint.
 */
@Composable
fun TagPill(text: String, color: Color, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .widthIn(max = 112.dp)
            .background(color.copy(alpha = if (dark) 0.30f else 0.20f), Ui.chip)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
