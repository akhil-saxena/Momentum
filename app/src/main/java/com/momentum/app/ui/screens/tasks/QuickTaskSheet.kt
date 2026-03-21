package com.momentum.app.ui.screens.tasks

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.util.DateUtils
import com.momentum.app.ui.theme.Spacing

/**
 * Bottom sheet for quickly creating a new task with title, optional due date/time,
 * goal association, notes, and recurrence settings. Prompts to discard unsaved changes.
 *
 * @param visible controls sheet visibility
 * @param onDismiss called when the sheet should close
 * @param onSubmit called with (title, dueDate, dueTime, goalId, notes, recurring) on task creation
 * @param goals list of active goals for the goal-picker chips
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickTaskSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (title: String, dueDate: String?, dueTime: String?, goalId: String?, notes: String?, recurring: String?) -> Unit,
    goals: List<ProjectEntity>,
) {
    var title by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf<String?>(null) }
    var dueTime by remember { mutableStateOf("") }
    var selectedGoalId by remember { mutableStateOf<String?>(null) }
    var notes by remember { mutableStateOf("") }
    var recurring by remember { mutableStateOf("none") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val hasChanges = title.isNotBlank() || dueDate != null || dueTime.isNotBlank() ||
        selectedGoalId != null || notes.isNotBlank() || recurring != "none"

    fun resetFields() {
        title = ""; dueDate = null; dueTime = ""; selectedGoalId = null; notes = ""; recurring = "none"
    }

    fun handleDismiss() {
        if (hasChanges) showDiscardDialog = true else { resetFields(); onDismiss() }
    }

    MomentumBottomSheet(visible = visible, onDismiss = { handleDismiss() }) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        BackHandler(enabled = hasChanges) { showDiscardDialog = true }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xxl, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text("New Task", style = MaterialTheme.typography.titleMedium)

            MomentumTextField(
                value = title,
                onValueChange = { title = it },
                label = "Task title",
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                singleLine = true,
            )

            // Goal picker (scrollable)
            if (goals.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    goals.forEach { goal ->
                        MomentumChip(
                            selected = selectedGoalId == goal.id,
                            onClick = { selectedGoalId = if (selectedGoalId == goal.id) null else goal.id },
                            label = goal.name,
                        )
                    }
                }
            }

            // Date, time, recurrence in one row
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
                        // Auto-set date to today if not set
                        if (dueDate == null) dueDate = DateUtils.today()
                        showTimePicker = true
                    },
                    label = if (dueTime.isNotBlank()) dueTime else "Time",
                    leadingIcon = FeatherIcon.resolve("clock"),
                )
                // Recurrence — chip with dropdown menu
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
                    DropdownMenu(
                        expanded = showRecurrenceMenu,
                        onDismissRequest = { showRecurrenceMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("No repeat") },
                            onClick = { recurring = "none"; showRecurrenceMenu = false },
                        )
                        DropdownMenuItem(
                            text = { Text("Daily") },
                            onClick = { recurring = "daily"; showRecurrenceMenu = false },
                        )
                        DropdownMenuItem(
                            text = { Text("Weekly") },
                            onClick = { recurring = "weekly"; showRecurrenceMenu = false },
                        )
                        DropdownMenuItem(
                            text = { Text("Monthly") },
                            onClick = { recurring = "monthly"; showRecurrenceMenu = false },
                        )
                    }
                }
            }

            MomentumTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes (optional)",
                singleLine = false,
            )

            MomentumButton(
                text = "Add Task",
                onClick = {
                    if (title.isNotBlank()) {
                        onSubmit(
                            title,
                            dueDate,
                            dueTime.ifBlank { null },
                            selectedGoalId,
                            notes.ifBlank { null },
                            if (recurring == "none") null else recurring,
                        )
                        resetFields()
                        onDismiss()
                    }
                },
            )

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
                            val date = java.time.Instant.ofEpochMilli(millis)
                                .atZone(java.time.ZoneId.systemDefault())
                                .toLocalDate()
                            dueDate = date.toString()
                        }
                        showDatePicker = false
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                },
            ) {
                DatePicker(state = state)
            }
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
                dismissButton = {
                    TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
                },
            )
        }

        // Discard changes dialog
        if (showDiscardDialog) {
            MomentumDialog(
                title = "Discard changes?",
                text = "You have unsaved task details that will be lost.",
                confirmText = "Discard",
                dismissText = "Keep Editing",
                onConfirm = { resetFields(); showDiscardDialog = false; onDismiss() },
                onDismiss = { showDiscardDialog = false },
                isDanger = true,
            )
        }
    }
}
