package com.momentum.app.ui.screens.journal

import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.theme.asInk
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.components.IconBadge
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.sound.Sfx
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.Ui

/** How a day felt, as the journal offers it: five steps from rough to great. */
enum class Mood(val value: Int, val label: String, val iconName: String, private val hue: () -> Color) {
    ROUGH(1, "Rough", "mood-1", { Hue.Coral }),
    LOW(2, "Low", "mood-2", { Hue.Sun }),
    OKAY(3, "Okay", "mood-3", { Hue.Slate }),
    GOOD(4, "Good", "mood-4", { Hue.Leaf }),
    GREAT(5, "Great", "mood-5", { Hue.Sky });

    val color: Color get() = hue()
    val icon: ImageVector get() = AppIcons.resolve(iconName)

    companion object {
        fun of(value: Int?): Mood? = entries.firstOrNull { it.value == value }
    }
}

/**
 * Five faces to choose how the day felt. Tapping the chosen one again clears it, since a
 * mood is optional.
 */
@Composable
fun MoodPicker(selected: Mood?, onSelect: (Mood?) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Mood.entries.forEach { mood ->
            val on = mood == selected
            val container by animateColorAsState(
                if (on) mood.color.copy(alpha = if (AppLook.classic) 0.28f else 0.18f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                label = "moodContainer",
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    onClick = { Sfx.play(SoundEvent.TOGGLE); onSelect(if (on) null else mood) },
                    modifier = Modifier
                        .size(52.dp)
                        .bounceOnClick(0.88f)
                        .semantics { this.selected = on; role = Role.RadioButton; contentDescription = mood.label },
                    shape = Ui.round,
                    color = container,
                    contentColor = if (on) mood.color.asInk else MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(mood.icon, contentDescription = null, modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = mood.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * The journal's place in a day: the entry's mood and first lines if there is one, or an
 * invitation to write if there is not.
 *
 * @param prompt What to say when the day has no entry yet.
 * @param flat Draws it as a tinted block for use inside a sheet, instead of a raised card.
 * @param onLongClick Press and hold, for the row's menu; only the card form uses it.
 */
@Composable
fun JournalRow(
    entry: JournalEntryEntity?,
    prompt: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    flat: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    // While the journal is locked the row says only that an entry exists, not what it holds.
    val locked = LocalJournalLocked.current && entry != null
    val mood = Mood.of(entry?.mood).takeUnless { locked }
    val row: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = mood?.icon ?: AppIcons.resolve(if (locked) "lock" else "journal"),
                color = mood?.color ?: Hue.Journal,
            )
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (entry == null) prompt else "Journal" + (mood?.let { " \u00B7 ${it.label}" } ?: ""),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        locked -> "Locked \u00B7 tap to open"
                        entry == null -> "A few lines is plenty"
                        else -> entry.body.ifBlank { "No words, just the mood" }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            Icon(
                AppIcons.resolve(if (entry == null) "edit-3" else "chevron-right"),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
    if (flat) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(Ui.field)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { Sfx.play(SoundEvent.TAP); onClick() }
                .padding(horizontal = Spacing.md, vertical = Spacing.md),
        ) { row() }
    } else {
        MomentumCard(modifier = modifier, padding = Spacing.lg, onClick = onClick, onLongClick = onLongClick) { row() }
    }
}
