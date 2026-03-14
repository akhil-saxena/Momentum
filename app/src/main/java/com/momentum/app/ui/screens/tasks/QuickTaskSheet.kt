package com.momentum.app.ui.screens.tasks

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.ui.components.MomentumBottomSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickTaskSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (title: String, dueDate: String?, dueTime: String?, goalId: String?, notes: String?) -> Unit,
    goals: List<ProjectEntity>,
) {
    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        var title by remember { mutableStateOf("") }
        var dueDate by remember { mutableStateOf<String?>(null) }
        var selectedGoalId by remember { mutableStateOf<String?>(null) }
        var notes by remember { mutableStateOf("") }
        var showDatePicker by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("New Task", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task title") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            // Goal picker chips
            if (goals.isNotEmpty()) {
                Text("Goal (optional)", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    goals.forEach { goal ->
                        FilterChip(
                            selected = selectedGoalId == goal.id,
                            onClick = {
                                selectedGoalId = if (selectedGoalId == goal.id) null else goal.id
                            },
                            label = { Text(goal.name) },
                        )
                    }
                }
            }

            // Date chip
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = dueDate != null,
                    onClick = { showDatePicker = true },
                    label = { Text(dueDate ?: "Set due date") },
                )
                if (dueDate != null) {
                    FilterChip(
                        selected = false,
                        onClick = { dueDate = null },
                        label = { Text("Clear") },
                    )
                }
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 2,
            )

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSubmit(title, dueDate, null, selectedGoalId, notes.ifBlank { null })
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Add Task")
            }

            Spacer(Modifier.height(16.dp))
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
    }
}
