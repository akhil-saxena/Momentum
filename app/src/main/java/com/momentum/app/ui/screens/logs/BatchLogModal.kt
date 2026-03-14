package com.momentum.app.ui.screens.logs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchLogModal(
    visible: Boolean,
    unit: String,
    projectId: String,
    onDismiss: () -> Unit,
    onSubmit: (entries: List<Pair<String, Double>>) -> Unit,
) {
    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        var startDate by remember { mutableStateOf("") }
        var endDate by remember { mutableStateOf("") }
        var sameAmount by remember { mutableStateOf(true) }
        var amountText by remember { mutableStateOf("") }
        var perDayAmounts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
        var showStartPicker by remember { mutableStateOf(false) }
        var showEndPicker by remember { mutableStateOf(false) }

        val dateRange = if (startDate.isNotBlank() && endDate.isNotBlank() && !DateUtils.isAfter(startDate, endDate)) {
            DateUtils.getDateRange(startDate, endDate)
        } else emptyList()

        val totalPreview = if (sameAmount) {
            (amountText.toDoubleOrNull() ?: 0.0) * dateRange.size
        } else {
            perDayAmounts.values.sumOf { it.toDoubleOrNull() ?: 0.0 }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Batch Log", style = MaterialTheme.typography.titleMedium)

            // Date range
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showStartPicker = true }, modifier = Modifier.weight(1f)) {
                    Text(if (startDate.isBlank()) "Start" else DateUtils.formatShort(startDate))
                }
                OutlinedButton(onClick = { showEndPicker = true }, modifier = Modifier.weight(1f)) {
                    Text(if (endDate.isBlank()) "End" else DateUtils.formatShort(endDate))
                }
            }

            // Same/different toggle
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = sameAmount, onClick = { sameAmount = true }, label = { Text("Same amount") })
                FilterChip(selected = !sameAmount, onClick = { sameAmount = false }, label = { Text("Different") })
            }

            if (sameAmount) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount per day ($unit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            } else if (dateRange.isNotEmpty()) {
                dateRange.forEach { date ->
                    OutlinedTextField(
                        value = perDayAmounts[date] ?: "",
                        onValueChange = { perDayAmounts = perDayAmounts + (date to it) },
                        label = { Text(DateUtils.formatShort(date)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                }
            }

            // Preview
            if (dateRange.isNotEmpty()) {
                Text(
                    "Total: %.1f %s across %d days".format(totalPreview, unit, dateRange.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Button(
                onClick = {
                    if (dateRange.isEmpty()) return@Button
                    val entries = if (sameAmount) {
                        val amount = amountText.toDoubleOrNull() ?: return@Button
                        dateRange.map { it to amount }
                    } else {
                        dateRange.mapNotNull { date ->
                            val amount = perDayAmounts[date]?.toDoubleOrNull()
                            if (amount != null && amount > 0) date to amount else null
                        }
                    }
                    if (entries.isNotEmpty()) {
                        onSubmit(entries)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Submit")
            }

            Spacer(Modifier.height(16.dp))
        }

        if (showStartPicker) {
            val state = rememberDatePickerState()
            DatePickerDialog(
                onDismissRequest = { showStartPicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let {
                            startDate = java.time.Instant.ofEpochMilli(it)
                                .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                        }
                        showStartPicker = false
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { showStartPicker = false }) { Text("Cancel") } },
            ) { DatePicker(state = state) }
        }

        if (showEndPicker) {
            val state = rememberDatePickerState()
            DatePickerDialog(
                onDismissRequest = { showEndPicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let {
                            endDate = java.time.Instant.ofEpochMilli(it)
                                .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                        }
                        showEndPicker = false
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { showEndPicker = false }) { Text("Cancel") } },
            ) { DatePicker(state = state) }
        }
    }
}
