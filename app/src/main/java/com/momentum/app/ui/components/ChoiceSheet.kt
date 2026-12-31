package com.momentum.app.ui.components

import com.momentum.app.ui.theme.onAccentFill
import com.momentum.app.ui.theme.accentFill
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.Ui

/** One choice in a [ChoiceSheet]: its value, its name, and an optional line saying what it is. */
data class Choice<T>(val value: T, val label: String, val detail: String? = null)

/**
 * A bottom sheet for picking one of a few options. Settings use it so that a choice takes one
 * line on the page (its name and current value) instead of a row of buttons.
 *
 * @param onSelect called with the tapped option; use it to apply the choice and, where there
 *   is something to hear or feel, to play it
 * @param closeOnSelect closes after a pick. Off where options are worth trying one after
 *   another, such as sounds; the sheet then stays open with a Done button.
 */
@Composable
fun <T> ChoiceSheet(
    visible: Boolean,
    title: String,
    options: List<Choice<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    closeOnSelect: Boolean = true,
    hint: String? = null,
) {
    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.sheet, end = Spacing.sheet, top = Spacing.xs, bottom = Spacing.sheet),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            if (hint != null) {
                Spacer(Modifier.height(Spacing.xs))
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(Spacing.md))
            options.forEach { option ->
                val isSelected = option.value == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(Ui.field)
                        .clickable(role = Role.RadioButton) {
                            onSelect(option.value)
                            if (closeOnSelect) onDismiss()
                        }
                        .semantics { this.selected = isSelected }
                        .padding(horizontal = Spacing.sm, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(option.label, style = MaterialTheme.typography.titleMedium)
                        if (option.detail != null) {
                            Text(
                                option.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    // A ring that fills when chosen.
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .then(
                                if (isSelected) Modifier.background(MaterialTheme.colorScheme.accentFill, Ui.round)
                                else Modifier.border(2.dp, MaterialTheme.colorScheme.outline, Ui.round),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.onAccentFill, Ui.round))
                    }
                }
            }
            if (!closeOnSelect) {
                Spacer(Modifier.height(Spacing.md))
                MomentumButton(text = "Done", onClick = onDismiss)
            }
        }
    }
}
