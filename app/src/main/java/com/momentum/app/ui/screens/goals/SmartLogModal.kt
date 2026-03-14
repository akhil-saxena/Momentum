package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.components.MomentumBottomSheet

@Composable
fun SmartLogModal(
    visible: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, note: String) -> Unit,
    unit: String,
    projectName: String,
    required: Double,
    logged: Double,
    accentColor: Color,
    prefilledAmount: Double? = null,
) {
    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        var amountText by remember(prefilledAmount) {
            mutableStateOf(prefilledAmount?.let { if (it > 0) it.toString() else "" } ?: "")
        }
        var note by remember { mutableStateOf("") }
        val remaining = (required - logged).coerceAtLeast(0.0)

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Log Progress — $projectName",
                style = MaterialTheme.typography.titleMedium,
            )

            // Quick stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                StatChip("Required", "%.1f".format(required), unit)
                StatChip("Logged", "%.1f".format(logged), unit)
                StatChip("Remaining", "%.1f".format(remaining), unit)
            }

            // Amount input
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

            // Note input
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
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

            // Submit button
            Button(
                onClick = {
                    val amount = parsedAmount ?: return@Button
                    onSubmit(amount, note)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                enabled = isValid,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            ) {
                Text("Log Progress", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "$label ($unit)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
