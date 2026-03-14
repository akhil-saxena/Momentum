package com.momentum.app.ui.screens.goals

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.util.DateUtils
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewGoalScreen(
    onNavigateBack: () -> Unit = {},
    prefillName: String = "",
    prefillIcon: String = "",
    prefillUnit: String = "",
    prefillTarget: String = "",
    viewModel: NewGoalViewModel = hiltViewModel(),
) {
    val standardUnits = listOf("hours", "pages", "words", "km")
    val resolvedUnit = when {
        prefillUnit.isBlank() -> "hours"
        prefillUnit in standardUnits -> prefillUnit
        else -> "custom"
    }
    var name by remember { mutableStateOf(prefillName) }
    var icon by remember { mutableStateOf(prefillIcon.ifBlank { "target" }) }
    var color by remember { mutableStateOf("#E88D9B") }
    var unit by remember { mutableStateOf(resolvedUnit) }
    var customUnit by remember { mutableStateOf(if (resolvedUnit == "custom") prefillUnit else "") }
    var targetAmount by remember { mutableStateOf(prefillTarget) }
    var startDate by remember { mutableStateOf(DateUtils.today()) }
    var deadline by remember { mutableStateOf("") }
    var planningMode by remember { mutableStateOf("fixed") }
    var showMoreOptions by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showDeadlinePicker by remember { mutableStateOf(false) }

    val unitOptions = listOf("hours", "pages", "words", "km", "custom")
    val selectedColor = try {
        Color(android.graphics.Color.parseColor(color))
    } catch (_: Exception) { MaterialTheme.colorScheme.primary }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New Goal") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Name + icon/color
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Goal name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = { showIconPicker = true }) {
                    Text("$icon • ", color = selectedColor)
                    Text("Change icon & color")
                }
            }

            // 2. Unit selection
            Text("Unit", style = MaterialTheme.typography.titleSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                unitOptions.forEach { opt ->
                    FilterChip(
                        selected = unit == opt,
                        onClick = { unit = opt },
                        label = { Text(opt.replaceFirstChar { it.uppercase() }) },
                    )
                }
            }
            if (unit == "custom") {
                OutlinedTextField(
                    value = customUnit,
                    onValueChange = { customUnit = it },
                    label = { Text("Custom unit name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }

            // 3. Target amount
            OutlinedTextField(
                value = targetAmount,
                onValueChange = { targetAmount = it },
                label = { Text("Total target (optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            // 4. More options (expandable)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("More Options", style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = { showMoreOptions = !showMoreOptions }) {
                    Icon(
                        if (showMoreOptions) Icons.Default.KeyboardArrowUp
                        else Icons.Default.KeyboardArrowDown,
                        "Toggle options",
                    )
                }
            }

            AnimatedVisibility(visible = showMoreOptions) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Start date
                    OutlinedButton(onClick = { showStartDatePicker = true }) {
                        Text("Start: ${DateUtils.formatDisplay(startDate)}")
                    }

                    // Deadline
                    OutlinedButton(onClick = { showDeadlinePicker = true }) {
                        Text(if (deadline.isBlank()) "Set deadline" else "Deadline: ${DateUtils.formatDisplay(deadline)}")
                    }

                    // Planning mode
                    Text("Planning mode", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = planningMode == "smart",
                            onClick = { planningMode = "smart" },
                            label = { Text("Smart") },
                        )
                        FilterChip(
                            selected = planningMode == "fixed",
                            onClick = { planningMode = "fixed" },
                            label = { Text("Fixed") },
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Create button
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    val effectiveUnit = if (unit == "custom") customUnit.ifBlank { "units" } else unit
                    viewModel.createGoal(
                        ProjectEntity(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            icon = icon,
                            color = color,
                            totalTarget = targetAmount.toDoubleOrNull(),
                            startDate = startDate,
                            deadline = deadline.ifBlank { null },
                            planningMode = planningMode,
                            unit = effectiveUnit,
                            createdAt = DateUtils.today(),
                        )
                    )
                    onNavigateBack()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = selectedColor),
            ) {
                Text("Create Goal")
            }
        }
    }

    // Icon/color picker
    IconColorPicker(
        visible = showIconPicker,
        onDismiss = { showIconPicker = false },
        selectedIcon = icon,
        selectedColor = color,
        onIconSelected = { icon = it },
        onColorSelected = { color = it },
    )

    // Date pickers
    if (showStartDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        startDate = java.time.Instant.ofEpochMilli(it)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                    }
                    showStartDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }

    if (showDeadlinePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDeadlinePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        deadline = java.time.Instant.ofEpochMilli(it)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                    }
                    showDeadlinePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDeadlinePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }
}
