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
import com.momentum.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditGoalScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: EditGoalViewModel = hiltViewModel(),
) {
    val project by viewModel.project.collectAsState()
    val p = project ?: return

    var name by remember(p.id) { mutableStateOf(p.name) }
    var icon by remember(p.id) { mutableStateOf(p.icon) }
    var color by remember(p.id) { mutableStateOf(p.color) }
    var unit by remember(p.id) { mutableStateOf(p.unit) }
    var targetAmount by remember(p.id) { mutableStateOf(p.totalTarget?.toString() ?: "") }
    var deadline by remember(p.id) { mutableStateOf(p.deadline ?: "") }
    var planningMode by remember(p.id) { mutableStateOf(p.planningMode) }
    var showMoreOptions by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showDeadlinePicker by remember { mutableStateOf(false) }

    val selectedColor = try {
        Color(android.graphics.Color.parseColor(color))
    } catch (_: Exception) { MaterialTheme.colorScheme.primary }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Goal") },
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
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Goal name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            OutlinedButton(onClick = { showIconPicker = true }) {
                Text("$icon • ", color = selectedColor)
                Text("Change icon & color")
            }

            OutlinedTextField(
                value = targetAmount,
                onValueChange = { targetAmount = it },
                label = { Text("Total target ($unit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            // More options
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("More Options", style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = { showMoreOptions = !showMoreOptions }) {
                    Icon(
                        if (showMoreOptions) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        "Toggle",
                    )
                }
            }

            AnimatedVisibility(visible = showMoreOptions) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { showDeadlinePicker = true }) {
                        Text(if (deadline.isBlank()) "Set deadline" else "Deadline: ${DateUtils.formatDisplay(deadline)}")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = planningMode == "smart", onClick = { planningMode = "smart" }, label = { Text("Smart") })
                        FilterChip(selected = planningMode == "fixed", onClick = { planningMode = "fixed" }, label = { Text("Fixed") })
                    }
                }
            }

            // Save button
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    viewModel.updateGoal(
                        p.copy(
                            name = name,
                            icon = icon,
                            color = color,
                            totalTarget = targetAmount.toDoubleOrNull(),
                            deadline = deadline.ifBlank { null },
                            planningMode = planningMode,
                            updatedAt = DateUtils.today(),
                        )
                    )
                    onNavigateBack()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = selectedColor),
            ) {
                Text("Save Changes")
            }

            // Danger zone
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text("Danger Zone", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { viewModel.duplicateGoal(); onNavigateBack() },
                    modifier = Modifier.weight(1f),
                ) { Text("Duplicate") }
                OutlinedButton(
                    onClick = { viewModel.archiveGoal(); onNavigateBack() },
                    modifier = Modifier.weight(1f),
                ) { Text("Archive") }
            }
            OutlinedButton(
                onClick = { viewModel.deleteGoal(); onNavigateBack() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Delete Goal") }
        }
    }

    IconColorPicker(
        visible = showIconPicker, onDismiss = { showIconPicker = false },
        selectedIcon = icon, selectedColor = color,
        onIconSelected = { icon = it }, onColorSelected = { color = it },
    )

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
