package com.momentum.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius

/**
 * Rounded filter chip used for toggling categories or filters.
 *
 * @param selected Whether the chip is currently active.
 * @param label Display text inside the chip.
 * @param leadingIcon Optional icon shown before the label.
 * @param accentColor Optional custom color for selected state (container + label). Defaults to theme primary.
 */
@Composable
fun MomentumChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accentColor: Color? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        },
        modifier = modifier,
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(IconSize.sm),
                )
            }
        },
        colors = if (accentColor != null) {
            FilterChipDefaults.filterChipColors(
                selectedContainerColor = accentColor.copy(alpha = 0.15f),
                selectedLabelColor = accentColor,
                selectedLeadingIconColor = accentColor,
                containerColor = MaterialTheme.colorScheme.outlineVariant,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.outlineVariant,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        shape = RoundedCornerShape(Radius.xl),
    )
}
