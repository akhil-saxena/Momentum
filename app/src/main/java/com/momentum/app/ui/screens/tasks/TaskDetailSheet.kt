package com.momentum.app.ui.screens.tasks

import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumOutlinedButton
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import java.text.SimpleDateFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailSheet(
    task: TaskEntity?,
    goals: List<ProjectEntity>,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit,
    onDelete: (String) -> Unit,
) {
    MomentumBottomSheet(visible = task != null, onDismiss = onDismiss) {
        val t = task ?: return@MomentumBottomSheet

        var title by remember(t.id) { mutableStateOf(t.title) }
        var selectedGoalId by remember(t.id) { mutableStateOf(t.goalId) }
        var notes by remember(t.id) { mutableStateOf(t.notes ?: "") }
        var dueDate by remember(t.id) { mutableStateOf(t.dueDate ?: "") }
        var dueTime by remember(t.id) { mutableStateOf(t.dueTime ?: "") }
        var recurring by remember(t.id) { mutableStateOf(t.recurring ?: "none") }

        var showDatePicker by remember { mutableStateOf(false) }
        var showTimePicker by remember { mutableStateOf(false) }
        var showDeleteDialog by remember { mutableStateOf(false) }

        val focusRequester = remember { FocusRequester() }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xxl, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text("Edit Task", style = MaterialTheme.typography.titleMedium)

            MomentumTextField(
                value = title,
                onValueChange = { title = it },
                label = "Title",
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                singleLine = true,
            )

            if (goals.isNotEmpty()) {
                Text("Goal", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    MomentumChip(
                        selected = selectedGoalId == null,
                        onClick = { selectedGoalId = null },
                        label = "None",
                    )
                    goals.forEach { goal ->
                        MomentumChip(
                            selected = selectedGoalId == goal.id,
                            onClick = { selectedGoalId = goal.id },
                            label = goal.name,
                        )
                    }
                }
            }

            // Due date and time chips
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                FilterChip(
                    selected = dueDate.isNotBlank(),
                    onClick = { showDatePicker = true },
                    label = {
                        Text(
                            if (dueDate.isNotBlank()) DateUtils.formatDisplay(dueDate)
                            else "No due date",
                            fontSize = 13.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        )
                    },
                    leadingIcon = {
                        Icon(FeatherIcon.resolve("calendar"), null, Modifier.size(IconSize.sm))
                    },
                    trailingIcon = if (dueDate.isNotBlank()) {
                        {
                            IconButton(
                                onClick = { dueDate = "" },
                                modifier = Modifier.size(IconSize.sm),
                            ) {
                                Icon(FeatherIcon.resolve("x"), "Clear")
                            }
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.outlineVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    shape = RoundedCornerShape(Radius.xl),
                )

                FilterChip(
                    selected = dueTime.isNotBlank(),
                    onClick = { showTimePicker = true },
                    label = {
                        Text(
                            if (dueTime.isNotBlank()) dueTime else "No time",
                            fontSize = 13.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        )
                    },
                    leadingIcon = {
                        Icon(FeatherIcon.resolve("clock"), null, Modifier.size(IconSize.sm))
                    },
                    trailingIcon = if (dueTime.isNotBlank()) {
                        {
                            IconButton(
                                onClick = { dueTime = "" },
                                modifier = Modifier.size(IconSize.sm),
                            ) {
                                Icon(FeatherIcon.resolve("x"), "Clear")
                            }
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.outlineVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    shape = RoundedCornerShape(Radius.xl),
                )
            }

            // Recurrence — dropdown matching QuickTaskSheet
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                var showRecurrenceMenu by remember { mutableStateOf(false) }
                val recurrenceLabel = when (recurring) {
                    "daily" -> "Daily"
                    "weekly" -> "Weekly"
                    "monthly" -> "Monthly"
                    else -> "No recurrence"
                }
                Box {
                    MomentumChip(
                        selected = recurring != "none",
                        onClick = { showRecurrenceMenu = true },
                        label = recurrenceLabel,
                        leadingIcon = Icons.Default.Repeat,
                    )
                    DropdownMenu(expanded = showRecurrenceMenu, onDismissRequest = { showRecurrenceMenu = false }) {
                        DropdownMenuItem(text = { Text("No recurrence") }, onClick = { recurring = "none"; showRecurrenceMenu = false })
                        DropdownMenuItem(text = { Text("Daily") }, onClick = { recurring = "daily"; showRecurrenceMenu = false })
                        DropdownMenuItem(text = { Text("Weekly") }, onClick = { recurring = "weekly"; showRecurrenceMenu = false })
                        DropdownMenuItem(text = { Text("Monthly") }, onClick = { recurring = "monthly"; showRecurrenceMenu = false })
                    }
                }
            }

            MomentumTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes",
                singleLine = false,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                MomentumOutlinedButton(
                    text = "Delete",
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.weight(1f),
                )
                MomentumButton(
                    text = "Save",
                    onClick = {
                        onSave(t.copy(
                            title = title,
                            goalId = selectedGoalId,
                            notes = notes.ifBlank { null },
                            dueDate = dueDate.ifBlank { null },
                            dueTime = dueTime.ifBlank { null },
                            recurring = if (recurring == "none") null else recurring,
                        ))
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                )
            }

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

        // Delete confirmation dialog
        if (showDeleteDialog) {
            MomentumDialog(
                title = "Delete task?",
                text = "This action cannot be undone.",
                confirmText = "Delete",
                dismissText = "Cancel",
                onConfirm = {
                    onDelete(t.id)
                    showDeleteDialog = false
                    onDismiss()
                },
                onDismiss = { showDeleteDialog = false },
                isDanger = true,
            )
        }
    }
}
