package com.momentum.app.ui.screens.tasks

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickTaskSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (title: String, dueDate: String?, dueTime: String?, goalId: String?, notes: String?, recurring: String?) -> Unit,
    goals: List<ProjectEntity>,
) {
    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        var title by remember { mutableStateOf("") }
        var dueDate by remember { mutableStateOf<String?>(null) }
        var dueTime by remember { mutableStateOf("") }
        var selectedGoalId by remember { mutableStateOf<String?>(null) }
        var notes by remember { mutableStateOf("") }
        var recurring by remember { mutableStateOf("none") }
        var showDatePicker by remember { mutableStateOf(false) }
        var showTimePicker by remember { mutableStateOf(false) }

        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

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

            // Goal picker chips
            if (goals.isNotEmpty()) {
                Text("Goal (optional)", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    goals.forEach { goal ->
                        MomentumChip(
                            selected = selectedGoalId == goal.id,
                            onClick = {
                                selectedGoalId = if (selectedGoalId == goal.id) null else goal.id
                            },
                            label = goal.name,
                        )
                    }
                }
            }

            // Date and time chips
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                MomentumChip(
                    selected = dueDate != null,
                    onClick = { showDatePicker = true },
                    label = dueDate ?: "Set due date",
                    leadingIcon = FeatherIcon.resolve("calendar"),
                )
                if (dueDate != null) {
                    MomentumChip(
                        selected = false,
                        onClick = { dueDate = null },
                        label = "Clear",
                    )
                }
                MomentumChip(
                    selected = dueTime.isNotBlank(),
                    onClick = { showTimePicker = true },
                    label = if (dueTime.isNotBlank()) dueTime else "Time",
                    leadingIcon = FeatherIcon.resolve("clock"),
                )
            }

            // Recurrence chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                listOf(
                    "none" to "None",
                    "daily" to "Daily",
                    "weekly" to "Weekly",
                    "monthly" to "Monthly",
                ).forEach { (value, label) ->
                    MomentumChip(
                        selected = recurring == value,
                        onClick = { recurring = value },
                        label = label,
                    )
                }
            }

            // Notes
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
                        onDismiss()
                    }
                },
            )

            Spacer(Modifier.height(Spacing.lg))
        }

        // Date picker dialog
        if (showDatePicker) {
            val state = rememberDatePickerState()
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
            val timeState = rememberTimePickerState()
            AlertDialog(
                onDismissRequest = { showTimePicker = false },
                title = { Text("Select time") },
                text = { TimePicker(state = timeState) },
                confirmButton = {
                    TextButton(onClick = {
                        val h = timeState.hour
                        val m = timeState.minute
                        dueTime = "%02d:%02d".format(h, m)
                        showTimePicker = false
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
                },
            )
        }
    }
}
