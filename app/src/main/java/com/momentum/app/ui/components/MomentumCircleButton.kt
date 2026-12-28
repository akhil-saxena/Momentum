package com.momentum.app.ui.components

import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.pillBorder
import com.momentum.app.ui.theme.raised
import com.momentum.app.util.HapticUtils

/**
 * Outlined circular icon button: back and actions in a screen header, "+" beside a section title.
 *
 * @param size Diameter; the default suits headers, in-content buttons pass 40dp.
 * @param filled When true the circle is filled with [containerColor] instead of outlined.
 */
@Composable
fun MomentumCircleButton(
    icon: ImageVector,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    filled: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    tint: Color = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
) {
    val context = LocalContext.current
    Surface(
        onClick = { HapticUtils.light(context); Sfx.play(SoundEvent.TAP); onClick() },
        modifier = modifier.size(size).bounceOnClick(0.9f)
            .raised(Ui.round, if (size < 44.dp) 2.dp else 4.dp),
        shape = Ui.round,
        color = if (filled) containerColor else MaterialTheme.colorScheme.surface,
        contentColor = tint,
        border = if (filled) null else pillBorder(),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(IconSize.md))
        }
    }
}
