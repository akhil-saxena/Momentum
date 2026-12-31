package com.momentum.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.theme.AppLook
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.LocalWindowLayout
import com.momentum.app.ui.theme.Spacing

/**
 * Header for pushed screens: a way back, the screen's title and trailing actions.
 *
 * @param subtitle Optional second line under the title.
 * @param titleIcon Optional icon shown in a badge before the title, tinted with [titleIconTint].
 * @param actions Trailing content; one [MomentumCircleButton] per action.
 */
@Composable
fun MomentumTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleIcon: ImageVector? = null,
    titleIconTint: Color = MaterialTheme.colorScheme.primary,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            // Bare icons have empty space around them; pulled out by that much, the glyphs
            // themselves line up with the page's margins.
            .padding(horizontal = if (AppLook.classic) Spacing.screen - 11.dp else Spacing.screen, vertical = Spacing.sm)
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MomentumCircleButton(
            icon = AppIcons.resolve("arrow-left"), onClick = onBack, contentDescription = "Back",
            tint = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.width(if (AppLook.classic) Spacing.xs else Spacing.md))
        if (titleIcon != null && AppLook.classic) {
            Icon(titleIcon, contentDescription = null, tint = titleIconTint.asInk, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(Spacing.sm))
        } else if (titleIcon != null) {
            // A tinted badge, as on cards: a bare icon floats when the title has a second line.
            IconBadge(icon = titleIcon, color = titleIconTint, size = 36.dp)
            Spacer(Modifier.width(Spacing.md))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(Spacing.sm))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (AppLook.classic) 0.dp else Spacing.sm),
            content = actions,
        )
    }
}

/**
 * Header for the main tabs: a large bold title with an optional line under it for a count
 * or status. The title always sits at the same height, with or without the second line.
 *
 * @param subtitle Short status under the title, such as "3 tasks to do".
 */
@Composable
fun MomentumLargeTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    // In a short window the title drops to one line with its status beside it.
    if (LocalWindowLayout.current.compactHeight) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = Spacing.screen, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(
                    text = title, style = MaterialTheme.typography.headlineSmall, maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(
                start = Spacing.screen,
                end = if (AppLook.classic) Spacing.screen - 11.dp else Spacing.screen,
                top = Spacing.xl, bottom = Spacing.md,
            ),
        // A bare icon centres on the title; a ringed one hangs from the top beside both lines.
        verticalAlignment = if (AppLook.classic && subtitle == null) Alignment.CenterVertically else Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}
