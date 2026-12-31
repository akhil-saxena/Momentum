package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import com.momentum.app.util.formatNum
import com.momentum.app.ui.components.MomentumChip
import androidx.compose.ui.text.input.KeyboardCapitalization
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
 * @param showGoal names the goal under the title, for when its page is not behind the sheet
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
    showGoal: Boolean = false,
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
            parsedAmount == null -> "Enter a number"
            parsedAmount <= 0 -> "Enter an amount above zero"
            maxAllowable != null && parsedAmount > maxAllowable -> "Only ${com.momentum.app.util.formatNum(maxAllowable)} $unit left in today"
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
                .padding(start = Spacing.sheet, end = Spacing.sheet, top = Spacing.xs, bottom = Spacing.sheet),
            verticalArrangement = Arrangement.spacedBy(Spacing.field),
        ) {
            Column {
                Text(
                    text = "Log progress",
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (showGoal) Text(
                    text = projectName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            MomentumTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = "Amount",
                suffix = unit,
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

            // Quick amounts: tap to add to the field, so common entries need no typing
            val steps = when (unit.lowercase()) {
                "hours", "hour", "hrs" -> listOf(0.5, 1.0, 2.0)
                "minutes", "minute", "mins" -> listOf(5.0, 15.0, 30.0)
                else -> listOf(1.0, 5.0, 10.0)
            }
            val remainingToday = (required - logged).takeIf { it > 0 }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                steps.forEach { step ->
                    MomentumChip(
                        selected = false,
                        onClick = { amountText = formatNum((parsedAmount ?: 0.0) + step) },
                        label = "+${formatNum(step)}",
                    )
                }
                if (remainingToday != null) {
                    MomentumChip(
                        selected = false,
                        onClick = { amountText = formatNum(remainingToday) },
                        label = "Rest of today (${formatNum(remainingToday)})",
                        accentColor = accentColor,
                    )
                }
            }

            MomentumTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note (optional)",
                modifier = Modifier.focusRequester(noteFocusRequester),
                singleLine = false,
                keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Sentences),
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
                text = "Log progress",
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
