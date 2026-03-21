package com.momentum.app.ui.screens.tasks

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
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
import com.momentum.app.ui.theme.FeatherIcon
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

        var showDatePicker by remember { mutableStateOf(false) }
        var showTimePicker by remember { mutableStateOf(false) }
        var showDeleteDialog by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xxl, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(if (readOnly) "Task Details" else "Edit Task", style = MaterialTheme.typography.titleMedium)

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
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        MomentumChip(selected = selectedGoalId == null, onClick = { selectedGoalId = null }, label = "None")
                        goals.forEach { goal ->
                            MomentumChip(selected = selectedGoalId == goal.id, onClick = { selectedGoalId = goal.id }, label = goal.name)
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    MomentumChip(
                        selected = dueDate != null,
                        onClick = { showDatePicker = true },
                        label = dueDate?.let { DateUtils.formatFriendly(it) } ?: "Date",
                        leadingIcon = FeatherIcon.resolve("calendar"),
                    )
                    MomentumChip(
                        selected = dueTime.isNotBlank(),
                        onClick = {
                            if (dueDate == null) dueDate = DateUtils.today()
                            showTimePicker = true
                        },
                        label = if (dueTime.isNotBlank()) dueTime else "Time",
                        leadingIcon = FeatherIcon.resolve("clock"),
                    )
                    var showRecurrenceMenu by remember { mutableStateOf(false) }
                    val recurrenceLabel = when (recurring) {
                        "daily" -> "Daily"
                        "weekly" -> "Weekly"
                        "monthly" -> "Monthly"
                        else -> "Repeat"
                    }
                    Box {
                        MomentumChip(
                            selected = recurring != "none",
                            onClick = { showRecurrenceMenu = true },
                            label = recurrenceLabel,
                            leadingIcon = Icons.Default.Repeat,
                        )
                        DropdownMenu(expanded = showRecurrenceMenu, onDismissRequest = { showRecurrenceMenu = false }) {
                            DropdownMenuItem(text = { Text("No repeat") }, onClick = { recurring = "none"; showRecurrenceMenu = false })
                            DropdownMenuItem(text = { Text("Daily") }, onClick = { recurring = "daily"; showRecurrenceMenu = false })
                            DropdownMenuItem(text = { Text("Weekly") }, onClick = { recurring = "weekly"; showRecurrenceMenu = false })
                            DropdownMenuItem(text = { Text("Monthly") }, onClick = { recurring = "monthly"; showRecurrenceMenu = false })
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
                    java.time.LocalDate.parse(it).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                },
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { millis ->
                            dueDate = java.time.Instant.ofEpochMilli(millis)
                                .atZone(java.time.ZoneId.systemDefault())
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
