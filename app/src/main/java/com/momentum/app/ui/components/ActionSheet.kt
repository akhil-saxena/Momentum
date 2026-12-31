package com.momentum.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.Ui

/**
 * One row in an [ActionSheet].
 *
 * @param color Tint of the row's icon badge; ignored when [destructive].
 * @param destructive Shows the row in the error color (delete, discard).
 */
data class SheetAction(
    val label: String,
    val icon: ImageVector,
    val color: Color? = null,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Bottom sheet listing the things that can be done to one item, opened by a long press.
 * It names the item in its title, so it is clear what the actions apply to, and it sits
 * where the thumb is instead of hanging off a corner of the card.
 *
 * @param title Usually the item's name.
 * @param actions Rows in display order; tapping one runs it and closes the sheet.
 */
@Composable
fun ActionSheet(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    actions: List<SheetAction>,
) {
    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.sheet, end = Spacing.sheet, top = Spacing.xs, bottom = Spacing.lg),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.md))
            actions.forEach { action ->
                val tint = when {
                    action.destructive -> MaterialTheme.colorScheme.error
                    else -> action.color ?: MaterialTheme.colorScheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(Ui.field)
                        .clickable(role = Role.Button) { onDismiss(); action.onClick() }
                        .padding(vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBadge(icon = action.icon, color = tint, size = 40.dp, quiet = true)
                    Spacer(Modifier.width(Spacing.md))
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (action.destructive) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
