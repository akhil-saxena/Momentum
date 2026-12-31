package com.momentum.app.ui.components

import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.theme.AppLook
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.Ui

/**
 * The app's marker for "what kind of thing is this": an icon on a soft square tinted with
 * the same color. Used at the start of rows and cards so tasks, goals and other items can
 * be told apart by color and shape before reading.
 *
 * @param color The item's color; the square is a faint tint of it.
 * @param size Outer size; the icon is half of it.
 */
@Composable
fun IconBadge(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    contentDescription: String? = null,
    /**
     * For lists of things to do or set, where the mark names no goal: the classic look draws
     * these as a bare grey line icon, with no circle.
     */
    quiet: Boolean = false,
) {
    if (quiet && AppLook.classic) {
        Box(modifier = modifier.size(size * 0.7f), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                // Red still means what it says; every other colour gives way to grey.
                tint = if (color == MaterialTheme.colorScheme.error) color else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        return
    }
    // Tints need more strength on dark surfaces to stay visible.
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Box(
        modifier = modifier
            .size(size)
            .background(
                color.copy(alpha = color.alpha * when {
                    AppLook.classic -> if (dark) 0.20f else 0.22f
                    else -> if (dark) 0.24f else 0.15f
                }),
                // Keep the same corner proportion at any size.
                if (size > 56.dp && !AppLook.classic) RoundedCornerShape(size * 0.3f) else Ui.badge,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = color.asInk,
            modifier = Modifier.size(size * if (AppLook.classic) 0.48f else 0.52f),
        )
    }
}
