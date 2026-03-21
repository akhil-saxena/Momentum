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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Bottom sheet for quickly logging progress against a goal.
 * Accepts an amount and optional note, with validation and keyboard focus management.
 *
 * @param visible controls sheet visibility
 * @param onDismiss called when the sheet should close
 * @param onSubmit called with the validated (amount, note) when the user confirms
 * @param unit the goal's measurement unit for labeling
 * @param accentColor the goal's theme color used for the submit button
 * @param prefilledAmount optional pre-filled amount (e.g. from a stopped timer)
 */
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
    maxAllowable: Double? = null,
) {
    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        var amountText by remember(prefilledAmount) {
            mutableStateOf(prefilledAmount?.let { if (it > 0) it.toString() else "" } ?: "")
        }
        var note by remember { mutableStateOf("") }
        var isSubmitting by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        val parsedAmount = amountText.toDoubleOrNull()
        val amountError = when {
            amountText.isBlank() -> null
            parsedAmount == null -> "Enter a valid number"
            parsedAmount <= 0 -> "Amount must be greater than 0"
            maxAllowable != null && parsedAmount > maxAllowable -> "Max ${com.momentum.app.util.formatNum(maxAllowable)} $unit remaining today"
            else -> null
        }
        val isValid = parsedAmount != null && parsedAmount > 0 &&
            (maxAllowable == null || parsedAmount <= maxAllowable)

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
                        if (isSubmitting) return@KeyboardActions
                        val amount = parsedAmount ?: return@KeyboardActions
                        isSubmitting = true
                        onSubmit(amount, note)
                        onDismiss()
                    },
                ),
            )

            MomentumButton(
                text = "Log Progress",
                onClick = {
                    if (isSubmitting) return@MomentumButton
                    val amount = parsedAmount ?: return@MomentumButton
                    isSubmitting = true
                    onSubmit(amount, note)
                    onDismiss()
                    scope.launch {
                        delay(1000)
                        isSubmitting = false
                    }
                },
                enabled = isValid && !isSubmitting,
                containerColor = accentColor,
            )

            Spacer(Modifier.height(Spacing.sm))
        }
    }
}
