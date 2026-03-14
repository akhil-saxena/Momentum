package com.momentum.app.ui.screens.logs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

        val parsedAmount = amountText.toDoubleOrNull()
        val amountError = when {
            amountText.isBlank() -> null
            parsedAmount == null -> "Enter a valid number"
            parsedAmount <= 0 -> "Amount must be greater than 0"
            else -> null
        }
        val isValid = parsedAmount != null && parsedAmount > 0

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
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent,
                ),
                singleLine = true,
                isError = amountError != null,
                supportingText = amountError?.let { error -> { Text(error) } },
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent,
                ),
                maxLines = 3,
            )

            Button(
                onClick = {
                    val amount = parsedAmount ?: return@Button
                    onSave(l.id, amount, note)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                enabled = isValid,
                shape = RoundedCornerShape(24.dp),
            ) {
                Text("Save", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
