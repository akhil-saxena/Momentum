package com.momentum.app.ui.components

import com.momentum.app.ui.theme.checkRing
import com.momentum.app.ui.theme.onAccentFill
import com.momentum.app.ui.theme.accentFill
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.components.ChoiceGroup
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.sound.Sfx
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.Ui
import com.momentum.app.util.Checklist
import com.momentum.app.util.ChecklistItem

/**
 * A checklist that can be ticked and edited in place: each step with its own check and a way
 * to remove it, then a field to add another. Tasks and notes both use it.
 *
 * @param checklist the steps, in order
 * @param onChange called with the whole list whenever a step is ticked, removed or added
 * @param newItem text typed into the "add a step" field but not yet added
 * @param readOnly shows the steps without the checks, remove buttons or the add field working
 */
@Composable
fun ChecklistEditor(
    checklist: List<ChecklistItem>,
    onChange: (List<ChecklistItem>) -> Unit,
    newItem: String,
    onNewItemChange: (String) -> Unit,
    readOnly: Boolean = false,
) {
    ChoiceGroup(label = if (checklist.isEmpty()) "Checklist" else "Checklist \u00B7 ${checklist.count { it.done }} of ${checklist.size}") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            checklist.forEachIndexed { index, item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(Ui.check)
                            .toggleable(
                                value = item.done,
                                enabled = !readOnly,
                                role = Role.Checkbox,
                                onValueChange = { done ->
                                    Sfx.play(if (done) SoundEvent.HABIT_STEP else SoundEvent.TASK_UNDO)
                                    onChange(checklist.toMutableList().also { it[index] = item.copy(done = done) })
                                },
                            )
                            .semantics { contentDescription = "Done: ${item.text}" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .then(
                                    if (item.done) Modifier.background(MaterialTheme.colorScheme.accentFill, Ui.check)
                                    else Modifier.border(2.dp, MaterialTheme.colorScheme.checkRing, Ui.check),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (item.done) {
                                Icon(
                                    AppIcons.resolve("check"), contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onAccentFill, modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (item.done) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f).padding(horizontal = Spacing.xs),
                    )
                    if (!readOnly) {
                        IconButton(onClick = { onChange(checklist.filterIndexed { i, _ -> i != index }) }) {
                            Icon(
                                AppIcons.resolve("x"), contentDescription = "Remove ${item.text}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
            if (!readOnly) {
                val addItem = {
                    if (newItem.isNotBlank()) {
                        onChange(checklist + ChecklistItem(newItem.trim(), false))
                        onNewItemChange("")
                    }
                }
                MomentumTextField(
                    value = newItem,
                    onValueChange = onNewItemChange,
                    label = "Add a step",
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions.Default.copy(
                        imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Sentences,
                    ),
                    keyboardActions = KeyboardActions(onDone = { addItem() }),
                    trailingIcon = {
                        IconButton(onClick = addItem, enabled = newItem.isNotBlank()) {
                            Icon(AppIcons.resolve("plus"), contentDescription = "Add step")
                        }
                    },
                )
            }
        }
    }
}
