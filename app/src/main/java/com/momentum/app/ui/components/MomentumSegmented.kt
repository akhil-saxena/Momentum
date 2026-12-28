package com.momentum.app.ui.components

import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.raised
import com.momentum.app.util.HapticUtils

/**
 * Pick-one control: a recessed track with the chosen option on a raised white pill.
 * Use for two to four short, mutually exclusive options (theme, lead time).
 *
 * @param options Value and label for each segment, in display order.
 * @param selected The currently chosen value.
 * @param onSelect Called with the tapped value when it differs from [selected].
 */
@Composable
fun <T> MomentumSegmented(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, Ui.control)
            .padding(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val container by animateColorAsState(
                // The chosen pill must be the lighter of the two: card color on light themes,
                // a lifted tint on dark ones, where the card color is darker than the track.
                when {
                    !isSelected -> Color.Transparent
                    dark -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                    else -> MaterialTheme.colorScheme.surface
                },
                label = "segment",
            )
            Surface(
                onClick = { if (!isSelected) { HapticUtils.light(context); Sfx.play(SoundEvent.TOGGLE); onSelect(value) } },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics { this.selected = isSelected; role = Role.RadioButton },
                shape = Ui.control,
                color = container,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
