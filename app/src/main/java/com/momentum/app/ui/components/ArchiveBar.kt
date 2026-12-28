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
 * The foot of a list that has archived items: an optional "archive what is finished" action,
 * and a bar that opens and closes the archived items below it.
 *
 * Both parts are optional so one component serves goals, tasks and habits; when neither
 * applies, call sites simply do not show it.
 *
 * @param archivedCount How many archived items there are; the bar is hidden at zero.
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
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        if (onArchiveCompleted != null) {
            Surface(
                onClick = { HapticUtils.medium(context); Sfx.play(SoundEvent.ARCHIVED); onArchiveCompleted() },
                modifier = Modifier.height(40.dp).bounceOnClick(),
                shape = Ui.control,
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = pillBorder(),
            ) {
                Row(
                    modifier = Modifier.padding(start = Spacing.md, end = Spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Icon(AppIcons.resolve("archive"), contentDescription = null, modifier = Modifier.size(IconSize.sm))
                    Text("Archive completed", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        if (archivedCount > 0) {
            val turn by animateFloatAsState(if (expanded) 90f else 0f, label = "archiveChevron")
            Surface(
                onClick = { HapticUtils.light(context); Sfx.play(SoundEvent.TOGGLE); onToggle() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .semantics {
                        contentDescription = "Archived, $archivedCount"
                        stateDescription = if (expanded) "Expanded" else "Collapsed"
                    },
                shape = Ui.field,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(AppIcons.resolve("archive"), contentDescription = null, modifier = Modifier.size(IconSize.sm))
                    Spacer(Modifier.width(Spacing.md))
                    Text("Archived", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(Spacing.sm))
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surface, Ui.chip)
                            .padding(horizontal = Spacing.sm, vertical = 2.dp),
                    ) {
                        Text(archivedCount.toString(), style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(
                        AppIcons.resolve("chevron-right"), contentDescription = null,
                        modifier = Modifier.size(IconSize.md).rotate(turn),
                    )
                }
            }
        }
    }
}
