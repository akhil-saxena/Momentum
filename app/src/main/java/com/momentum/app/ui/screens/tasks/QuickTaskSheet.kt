package com.momentum.app.ui.screens.tasks

import com.momentum.app.ui.components.ChecklistEditor
import com.momentum.app.util.Checklist
import com.momentum.app.util.ChecklistItem
import com.momentum.app.util.formatClockTime
import com.momentum.app.ui.components.MomentumSegmented
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.ui.components.ChoiceGroup
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Repeat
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
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Hue
import com.momentum.app.util.DateUtils
import com.momentum.app.ui.theme.Spacing

/**
 * Bottom sheet for quickly creating a new task with title, optional due date/time,
 * goal association, notes, and recurrence settings. Prompts to discard unsaved changes.
 *
 * @param visible controls sheet visibility
 * @param onDismiss called when the sheet should close
 * @param onSubmit called with (title, dueDate, dueTime, goalId, notes, recurring, important, checklist) on task creation;
 *   checklist is in the stored text form, empty for none
 * @param goals list of active goals for the goal-picker chips
 * @param initialDate date the sheet starts with, shown on the Date chip; null starts undated
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickTaskSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (title: String, dueDate: String?, dueTime: String?, goalId: String?, notes: String?, recurring: String?, important: Boolean, checklist: String) -> Unit,
    goals: List<ProjectEntity>,
    initialDate: String? = null,
) {
    var title by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf<String?>(null) }
    var dueTime by remember { mutableStateOf("") }
    var selectedGoalId by remember { mutableStateOf<String?>(null) }
    var notes by remember { mutableStateOf("") }
    var recurring by remember { mutableStateOf("none") }
    var important by remember { mutableStateOf(false) }
    var checklist by remember { mutableStateOf(emptyList<ChecklistItem>()) }
    var newStep by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val hasChanges = title.isNotBlank() || dueDate != null || dueTime.isNotBlank() ||
        selectedGoalId != null || notes.isNotBlank() || recurring != "none" ||
        important || checklist.isNotEmpty() || newStep.isNotBlank()

    fun resetFields() {
        title = ""; dueDate = null; dueTime = ""; selectedGoalId = null; notes = ""; recurring = "none"; important = false
        checklist = emptyList(); newStep = ""
    }

    fun handleDismiss() {
        if (hasChanges) showDiscardDialog = true else { resetFields(); onDismiss() }
    }

    LaunchedEffect(visible, initialDate) {
        if (visible && dueDate == null) dueDate = initialDate
    }

    MomentumBottomSheet(visible = visible, onDismiss = { handleDismiss() }) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        BackHandler(enabled = hasChanges) { showDiscardDialog = true }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.sheet, end = Spacing.sheet, top = Spacing.xs, bottom = Spacing.sheet),
            verticalArrangement = Arrangement.spacedBy(Spacing.field),
        ) {
            Text("New task", style = MaterialTheme.typography.headlineSmall)

            MomentumTextField(
                value = title,
                onValueChange = { title = it },
                label = "Task title",
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                singleLine = true,
            )

            // Goal picker (scrollable)
            if (goals.isNotEmpty()) {
                ChoiceGroup(label = "Goal") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        goals.forEach { goal ->
                            MomentumChip(
                                selected = selectedGoalId == goal.id,
                                onClick = { selectedGoalId = if (selectedGoalId == goal.id) null else goal.id },
                                label = goal.name,
                                leadingIcon = AppIcons.resolve(goal.icon),
                                accentColor = parseHexColor(goal.color) ?: MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            // When: date, time and repeat, each showing its value once set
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
                            // A time needs a date: use the caller's day, else today
                            if (dueDate == null) dueDate = initialDate ?: DateUtils.today()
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
                        leadingIcon = AppIcons.resolve("important"),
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

            ChecklistEditor(
                checklist = checklist,
                onChange = { checklist = it },
                newItem = newStep,
                onNewItemChange = { newStep = it },
            )

            MomentumTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes (optional)",
                singleLine = false,
            )

            MomentumButton(
                text = "Add task",
                onClick = {
                    if (title.isNotBlank()) {
                        onSubmit(
                            title,
                            dueDate,
                            dueTime.ifBlank { null },
                            selectedGoalId,
                            notes.ifBlank { null },
                            if (recurring == "none") null else recurring,
                            important,
                            // A step typed but not added still counts.
                            Checklist.format(
                                if (newStep.isBlank()) checklist else checklist + ChecklistItem(newStep.trim(), false),
                            ),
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
                    java.time.LocalDate.parse(it).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
                },
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val date = java.time.Instant.ofEpochMilli(millis)
                                .atZone(java.time.ZoneOffset.UTC)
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
                dismissText = "Keep editing",
                onConfirm = { resetFields(); showDiscardDialog = false; onDismiss() },
                onDismiss = { showDiscardDialog = false },
                isDanger = true,
            )
        }
    }
}
