package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumTextField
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

        val parsedAmount = amountText.toDoubleOrNull()
        val amountError = when {
            amountText.isBlank() -> null
            parsedAmount == null -> "Enter a valid number"
            parsedAmount <= 0 -> "Amount must be greater than 0"
            else -> null
        }
        val isValid = parsedAmount != null && parsedAmount > 0

        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
        val noteFocusRequester = remember { FocusRequester() }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xxl, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = "Log Progress",
                style = MaterialTheme.typography.titleMedium,
            )

            MomentumTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = "Amount ($unit)",
                modifier = Modifier.focusRequester(focusRequester),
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

            MomentumButton(
                text = "Log Progress",
                onClick = {
                    val amount = parsedAmount ?: return@MomentumButton
                    onSubmit(amount, note)
                    onDismiss()
                },
                enabled = isValid,
                containerColor = accentColor,
            )

            Spacer(Modifier.height(Spacing.sm))
        }
    }
}
