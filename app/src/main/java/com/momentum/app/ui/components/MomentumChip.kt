package com.momentum.app.ui.components

import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.Ui
import androidx.compose.ui.platform.LocalContext
import com.momentum.app.ui.animation.bounceOnClick
import androidx.compose.foundation.layout.height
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
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius

/**
 * Rounded filter chip used for toggling categories or filters.
 *
 * @param selected Whether the chip is currently active.
 * @param label Display text inside the chip.
 * @param leadingIcon Optional icon shown before the label.
 * @param accentColor Optional goal color: tints the selected container and icon. Without it the
 *   selected chip is filled with the text color, so filters stay neutral.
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
    val context = LocalContext.current
    FilterChip(
        selected = selected,
        onClick = { Sfx.play(SoundEvent.TOGGLE); onClick() },
        label = {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
        },
        modifier = modifier.height(ComponentSize.chipHeight).bounceOnClick(),
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(IconSize.sm),
                )
            }
        },
        colors = if (AppLook.classic) {
            // Only a goal's own colour changes the chip; the theme's accent and its greys mean
            // no more than "chosen", which has a look already.
            val scheme = MaterialTheme.colorScheme
            val goalColor = accentColor?.takeIf { it != scheme.primary && it != scheme.outline }
            FilterChipDefaults.filterChipColors(
                selectedContainerColor = goalColor?.copy(alpha = 0.24f) ?: MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = if (goalColor != null) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                selectedLeadingIconColor = goalColor?.asInk ?: MaterialTheme.colorScheme.onPrimaryContainer,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (accentColor != null) {
            FilterChipDefaults.filterChipColors(
                selectedContainerColor = accentColor.copy(alpha = 0.18f),
                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                selectedLeadingIconColor = accentColor,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.onSurface,
                selectedLabelColor = MaterialTheme.colorScheme.surface,
                selectedLeadingIconColor = MaterialTheme.colorScheme.surface,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        shape = Ui.chip,
        border = null,
    )
}

/**
 * A caption with one row of choices under it, used in sheets and forms so each group of
 * chips says what it is for.
 */
@Composable
fun ChoiceGroup(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}
