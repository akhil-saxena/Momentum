package com.momentum.app.ui.components

import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.pillBorder
import com.momentum.app.util.HapticUtils

/**
 * The foot of a list: one bar that opens and closes the archived items below it and, at its
 * right end, a small action that archives whatever is finished.
 *
 * Both parts are optional so one component serves goals, tasks and habits. With nothing
 * archived yet the bar only offers the action; when neither applies, call sites do not show it.
 *
 * @param archivedCount How many archived items there are; at zero the bar cannot be opened.
 * @param expanded Whether the archived items are currently shown.
 * @param onArchiveCompleted When set, shows the action that archives everything finished.
 */
@Composable
fun ArchiveBar(
    archivedCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onArchiveCompleted: (() -> Unit)? = null,
) {
    if (archivedCount <= 0 && onArchiveCompleted == null) return
    val context = LocalContext.current
    val canOpen = archivedCount > 0
    val turn by animateFloatAsState(if (expanded) 90f else 0f, label = "archiveChevron")
    val bar: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(start = Spacing.lg, end = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(AppIcons.resolve("archive"), contentDescription = null, modifier = Modifier.size(IconSize.sm))
            Spacer(Modifier.width(Spacing.md))
            Text(if (canOpen) "Archived" else "Nothing archived yet", style = MaterialTheme.typography.labelLarge)
            if (canOpen) {
                Spacer(Modifier.width(Spacing.sm))
                Box(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface, Ui.chip)
                        .padding(horizontal = Spacing.sm, vertical = 2.dp),
                ) {
                    Text(archivedCount.toString(), style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.weight(1f))
            if (onArchiveCompleted != null) {
                // Its own tap target inside the bar: tidies away what is finished.
                Surface(
                    onClick = { HapticUtils.medium(context); Sfx.play(SoundEvent.ARCHIVED); onArchiveCompleted() },
                    modifier = Modifier.height(32.dp).bounceOnClick(),
                    shape = Ui.chip,
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = pillBorder(),
                ) {
                    Box(modifier = Modifier.padding(horizontal = Spacing.md), contentAlignment = Alignment.Center) {
                        Text("Archive completed", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (canOpen) {
                Spacer(Modifier.width(Spacing.xs))
                Icon(
                    AppIcons.resolve("chevron-right"), contentDescription = null,
                    modifier = Modifier.size(IconSize.md).rotate(turn),
                )
            } else {
                Spacer(Modifier.width(Spacing.sm))
            }
        }
    }
    val shape = Ui.field
    val color = MaterialTheme.colorScheme.surfaceContainerHighest
    val content = MaterialTheme.colorScheme.onSurfaceVariant
    if (canOpen) {
        Surface(
            onClick = { HapticUtils.light(context); Sfx.play(SoundEvent.TOGGLE); onToggle() },
            modifier = modifier
                .fillMaxWidth()
                .height(48.dp)
                .semantics {
                    contentDescription = "Archived, $archivedCount"
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                },
            shape = shape, color = color, contentColor = content,
        ) { bar() }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth().height(48.dp),
            shape = shape, color = color, contentColor = content,
        ) { bar() }
    }
}
