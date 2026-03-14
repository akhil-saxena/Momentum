package com.momentum.app.ui.screens.logs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.LogEntity
import com.momentum.app.ui.components.MomentumBottomSheet

@Composable
fun EditLogModal(
    log: LogEntity?,
    unit: String,
    onDismiss: () -> Unit,
    onSave: (id: String, amount: Double, note: String) -> Unit,
) {
    MomentumBottomSheet(visible = log != null, onDismiss = onDismiss) {
        val l = log ?: return@MomentumBottomSheet

        var amountText by remember(l.id) { mutableStateOf(l.amount.toString()) }
        var note by remember(l.id) { mutableStateOf(l.note) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Edit Log", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount ($unit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
            )

            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: return@Button
                    if (amount > 0) {
                        onSave(l.id, amount, note)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
