package com.momentum.app.ui.screens.tasks

import com.momentum.app.util.ChecklistItem
import com.momentum.app.util.Checklist
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import com.momentum.app.util.formatClockTime
import com.momentum.app.ui.components.MomentumSegmented
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.ui.components.ChoiceGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils

/**
 * Bottom sheet for viewing or editing an existing task's details.
 * In edit mode, allows changing the title, goal, due date/time, recurrence, and notes.
 * In read-only mode (for archived tasks), displays the task details without edit controls.
 *
 * @param task the task to display; null hides the sheet
 * @param goals available goals for the goal-picker
 * @param onDismiss called when the sheet should close
 * @param onSave called with the updated [TaskEntity] when saving edits
 * @param onDelete called with the task ID when deleting
 * @param readOnly when true, disables editing (used for archived task viewing)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailSheet(
    task: TaskEntity?,
    goals: List<ProjectEntity>,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit,
    onDelete: (String) -> Unit,
    readOnly: Boolean = false,
) {
    MomentumBottomSheet(visible = task != null, onDismiss = onDismiss) {
        val t = task ?: return@MomentumBottomSheet

        var title by remember(t.id) { mutableStateOf(t.title) }
        var selectedGoalId by remember(t.id) { mutableStateOf(t.goalId) }
        var notes by remember(t.id) { mutableStateOf(t.notes ?: "") }
        var dueDate by remember(t.id) { mutableStateOf(t.dueDate) }
        var dueTime by remember(t.id) { mutableStateOf(t.dueTime ?: "") }
        var recurring by remember(t.id) { mutableStateOf(t.recurring ?: "none") }
        var important by remember(t.id) { mutableStateOf(t.priority > 0) }
        var checklist by remember(t.id) { mutableStateOf(Checklist.parse(t.checklist)) }
        var newItem by remember(t.id) { mutableStateOf("") }

        var showDatePicker by remember { mutableStateOf(false) }
        var showTimePicker by remember { mutableStateOf(false) }
        var showDeleteDialog by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.sheet, end = Spacing.sheet, top = Spacing.xs, bottom = Spacing.sheet),
            verticalArrangement = Arrangement.spacedBy(Spacing.field),
        ) {
            Text(if (readOnly) "Task Details" else "Edit Task", style = MaterialTheme.typography.headlineSmall)

            // Title
            if (readOnly) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
            } else {
                MomentumTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Task title",
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }

            // Goal
            if (goals.isNotEmpty()) {
                val goalName = selectedGoalId?.let { id -> goals.find { it.id == id }?.name }
                if (readOnly) {
                    if (goalName != null) {
                        Text("Goal: $goalName", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    ChoiceGroup(label = "Goal") {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            MomentumChip(
                                selected = selectedGoalId == null,
                                onClick = { selectedGoalId = null },
                                label = "None",
                                accentColor = MaterialTheme.colorScheme.outline,
                            )
                            goals.forEach { goal ->
                                MomentumChip(
                                    selected = selectedGoalId == goal.id,
                                    onClick = { selectedGoalId = goal.id },
                                    label = goal.name,
                                    leadingIcon = AppIcons.resolve(goal.icon),
                                    accentColor = parseHexColor(goal.color) ?: MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            // Date, time, recurrence
            if (readOnly) {
                val details = buildList {
                    dueDate?.let { add(DateUtils.formatFriendly(it)) }
                    if (dueTime.isNotBlank()) add(dueTime)
                    if (recurring != "none") add("Repeats ${recurring}")
                }
                if (details.isNotEmpty()) {
                    Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                ChoiceGroup(label = "When") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        MomentumChip(
                            selected = dueDate != null,
                            onClick = { showDatePicker = true },
                            label = dueDate?.let { DateUtils.formatFriendly(it) } ?: "Date",
                            leadingIcon = AppIcons.resolve("calendar"),
                            accentColor = MaterialTheme.colorScheme.primary,
                        )
                        MomentumChip(
                            selected = dueTime.isNotBlank(),
                            onClick = {
                                if (dueDate == null) dueDate = DateUtils.today()
                                showTimePicker = true
                            },
                            label = if (dueTime.isNotBlank()) formatClockTime(dueTime) else "Time",
                            leadingIcon = AppIcons.resolve("clock"),
                            accentColor = MaterialTheme.colorScheme.primary,
                        )
                        MomentumChip(
                            selected = important,
                            onClick = { important = !important },
                            label = "Important",
                            leadingIcon = AppIcons.resolve("target"),
                            accentColor = Hue.Berry,
                        )
                    }
                }
                ChoiceGroup(label = "Repeat") {
                    MomentumSegmented(
                        options = listOf("none" to "Never", "daily" to "Daily", "weekly" to "Weekly", "monthly" to "Monthly"),
                        selected = recurring,
                        onSelect = { recurring = it },
                    )
                }
            }

            // Checklist: steps inside the task, each tickable on its own
            if (checklist.isNotEmpty() || !readOnly) {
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
                                                checklist = checklist.toMutableList().also { it[index] = item.copy(done = done) }
                                            },
                                        )
                                        .semantics { contentDescription = "Done: ${item.text}" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .then(
                                                if (item.done) Modifier.background(MaterialTheme.colorScheme.primary, Ui.check)
                                                else Modifier.border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), Ui.check),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (item.done) {
                                            Icon(
                                                AppIcons.resolve("check"), contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp),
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
                                    IconButton(onClick = { checklist = checklist.filterIndexed { i, _ -> i != index } }) {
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
                                    checklist = checklist + ChecklistItem(newItem.trim(), false)
                                    newItem = ""
                                }
                            }
                            MomentumTextField(
                                value = newItem,
                                onValueChange = { newItem = it },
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

            // Notes
            if (readOnly) {
                if (notes.isNotBlank()) {
                    Text(notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                MomentumTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes (optional)",
                    singleLine = false,
                )
            }

            if (!readOnly) {
                MomentumButton(
                    text = "Save",
                    onClick = {
                        onSave(t.copy(
                            title = title,
                            goalId = selectedGoalId,
                            notes = notes.ifBlank { null },
                            dueDate = dueDate,
                            dueTime = dueTime.ifBlank { null },
                            recurring = if (recurring == "none") null else recurring,
                            priority = if (important) 1 else 0,
                            // A step typed but not yet added is kept, not lost on Save.
                            checklist = Checklist.format(
                                if (newItem.isBlank()) checklist else checklist + ChecklistItem(newItem.trim(), false),
                            ),
                        ))
                        onDismiss()
                    },
                )

                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete Task")
                }
            }

            Spacer(Modifier.height(Spacing.sm))
        }

        // Date picker dialog
        if (showDatePicker) {
            val state = rememberDatePickerState(
                initialSelectedDateMillis = dueDate?.let {
                    java.time.LocalDate.parse(it).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
                },
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { millis ->
                            dueDate = java.time.Instant.ofEpochMilli(millis)
                                .atZone(java.time.ZoneOffset.UTC)
                                .toLocalDate().toString()
                        }
                        showDatePicker = false
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
            ) { DatePicker(state = state) }
        }

        // Time picker dialog
        if (showTimePicker) {
            val timeParts = dueTime.split(":")
            val timeState = rememberTimePickerState(
                initialHour = timeParts.getOrNull(0)?.toIntOrNull() ?: 0,
                initialMinute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0,
            )
            AlertDialog(
                onDismissRequest = { showTimePicker = false },
                title = { Text("Select time") },
                text = { TimePicker(state = timeState) },
                confirmButton = {
                    TextButton(onClick = {
                        dueTime = "%02d:%02d".format(timeState.hour, timeState.minute)
                        showTimePicker = false
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
            )
        }

        // Delete confirmation dialog
        if (showDeleteDialog) {
            MomentumDialog(
                title = "Delete task?",
                text = "This action cannot be undone.",
                confirmText = "Delete",
                dismissText = "Cancel",
                onConfirm = { onDelete(t.id); showDeleteDialog = false; onDismiss() },
                onDismiss = { showDeleteDialog = false },
                isDanger = true,
            )
        }
    }
}
