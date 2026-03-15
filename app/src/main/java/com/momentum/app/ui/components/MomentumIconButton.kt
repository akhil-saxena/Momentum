package com.momentum.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.IconSize

/**
 * Icon-only button with a fixed touch target size and optional haptic feedback.
 *
 * @param icon Vector icon to display.
 * @param contentDescription Accessibility label for the button.
 * @param iconSize Size of the rendered icon; defaults to [IconSize.lg].
 * @param tint Icon color.
 * @param haptic When true, triggers haptic feedback on click.
 */
@Composable
fun MomentumIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = IconSize.lg,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    haptic: Boolean = false,
) {
    val view = LocalView.current
    IconButton(
        onClick = {
            if (haptic) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
            }
            onClick()
        },
        modifier = modifier.size(ComponentSize.iconButtonSize),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = tint,
        )
    }
}
