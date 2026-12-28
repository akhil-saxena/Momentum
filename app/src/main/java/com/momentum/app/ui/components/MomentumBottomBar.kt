package com.momentum.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import com.momentum.app.ui.theme.cardBorder
import com.momentum.app.ui.theme.Ui
import androidx.compose.ui.platform.LocalContext
import com.momentum.app.util.HapticUtils
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.raised

/** One destination in the [MomentumBottomBar]. */
data class BottomBarItem(
    val label: String,
    val icon: ImageVector,
    /** Shown instead of [icon] while selected; usually the filled version. */
    val selectedIcon: ImageVector = icon,
    val selected: Boolean,
    val onClick: () -> Unit,
)

/**
 * Floating pill navigation bar with a round "add" button in the middle.
 * Destinations are split evenly either side of the add button.
 *
 * @param items Destinations in display order; an even count keeps the add button centered.
 * @param onAdd Called when the center add button is tapped.
 * @param addLabel Accessibility label for the add button.
 * @param vertical Stands the bar on end as a rail for the side of a short window.
 */
@Composable
fun MomentumBottomBar(
    items: List<BottomBarItem>,
    onAdd: () -> Unit,
    addLabel: String,
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
) {
    val context = LocalContext.current
    val shape = Ui.control
    val half = (items.size + 1) / 2
    val addButton: @Composable () -> Unit = {
        Surface(
            onClick = { HapticUtils.medium(context); Sfx.play(SoundEvent.SHEET_OPEN); onAdd() },
            modifier = Modifier.size(if (vertical) 48.dp else 54.dp).bounceOnClick(0.88f)
                .raised(Ui.round, 6.dp),
            shape = Ui.round,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    AppIcons.resolve("plus"),
                    contentDescription = addLabel,
                    modifier = Modifier.size(IconSize.lg),
                )
            }
        }
    }
    if (vertical) {
        Box(
            modifier = modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = Spacing.xs, end = Spacing.md)
                .padding(vertical = Spacing.sm),
        ) {
            Surface(
                modifier = Modifier
                    .width(ComponentSize.bottomBarHeight)
                    .fillMaxHeight()
                    .raised(shape),
                shape = shape,
                color = MaterialTheme.colorScheme.surface,
                border = cardBorder(),
            ) {
                Column(
                    modifier = Modifier.padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    items.take(half).forEach { BarItem(it, Modifier.weight(1f).fillMaxWidth()) }
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { addButton() }
                    items.drop(half).forEach { BarItem(it, Modifier.weight(1f).fillMaxWidth()) }
                }
            }
        }
        return
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = Spacing.screen)
            .padding(top = Spacing.xs, bottom = Spacing.sm),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(ComponentSize.bottomBarHeight)
                .raised(shape),
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = cardBorder(),
        ) {
            Row(
                modifier = Modifier.padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.take(half).forEach { BarItem(it, Modifier.weight(1f)) }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { addButton() }
                items.drop(half).forEach { BarItem(it, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BarItem(item: BottomBarItem, modifier: Modifier = Modifier) {
    val container by animateColorAsState(
        if (item.selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
        label = "barItemContainer",
    )
    val tint by animateColorAsState(
        if (item.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        label = "barItemTint",
    )
    val context = LocalContext.current
    val iconScale by animateFloatAsState(
        if (item.selected) 1.12f else 1f,
        spring(dampingRatio = 0.4f, stiffness = 400f),
        label = "barItemScale",
    )
    Surface(
        onClick = {
            if (!item.selected) { HapticUtils.light(context); Sfx.play(SoundEvent.NAV) }
            item.onClick()
        },
        modifier = modifier
            .fillMaxHeight()
            .bounceOnClick(0.92f)
            .semantics { selected = item.selected; role = Role.Tab },
        shape = Ui.control,
        color = container,
        contentColor = tint,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                if (item.selected) item.selectedIcon else item.icon,
                contentDescription = item.label,
                modifier = Modifier.size(IconSize.lg).graphicsLayer { scaleX = iconScale; scaleY = iconScale },
            )
        }
    }
}
