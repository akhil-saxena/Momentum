package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing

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

        val noteFocusRequester = remember { FocusRequester() }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xxl, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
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
            MomentumTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = "Amount ($unit)",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { noteFocusRequester.requestFocus() },
                ),
                isError = amountError != null,
                supportingText = amountError,
            )

            // Note input
            MomentumTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note (optional)",
                modifier = Modifier.focusRequester(noteFocusRequester),
                singleLine = false,
                keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        val amount = parsedAmount ?: return@KeyboardActions
                        onSubmit(amount, note)
                        onDismiss()
                    },
                ),
            )

            // Submit button
            Button(
                onClick = {
                    val amount = parsedAmount ?: return@Button
                    onSubmit(amount, note)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ComponentSize.buttonHeight),
                enabled = isValid,
                shape = RoundedCornerShape(Radius.xxl),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            ) {
                Text("Log Progress", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }

            Spacer(Modifier.height(Spacing.lg))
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
