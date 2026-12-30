package com.momentum.app.ui.screens.logs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import com.momentum.app.data.model.LogEntity
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.theme.Spacing

/**
 * Bottom sheet for editing an existing log entry's amount and note.
 * Optionally supports deletion with a confirmation dialog.
 *
 * @param log the log entry to edit; null hides the sheet
 * @param unit the goal's measurement unit for labeling
 * @param onDismiss called when the sheet should close
 * @param onSave called with (id, amount, note) when the user saves changes
 * @param onDelete optional callback with the log ID for deletion; omit to hide the delete button
 */
@Composable
fun EditLogModal(
    log: LogEntity?,
    unit: String,
    onDismiss: () -> Unit,
    onSave: (id: String, amount: Double, note: String) -> Unit,
    onDelete: ((id: String) -> Unit)? = null,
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

        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(l.id) { focusRequester.requestFocus() }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.sheet, end = Spacing.sheet, top = Spacing.xs, bottom = Spacing.sheet),
            verticalArrangement = Arrangement.spacedBy(Spacing.field),
        ) {
            Text("Edit log", style = MaterialTheme.typography.headlineSmall)

            MomentumTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = "Amount",
                suffix = unit,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                singleLine = true,
                isError = amountError != null,
                supportingText = amountError,
            )

            MomentumTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note",
                singleLine = false,
            )

            MomentumButton(
                text = "Save",
                onClick = {
                    val amount = parsedAmount ?: return@MomentumButton
                    onSave(l.id, amount, note)
                    onDismiss()
                },
                enabled = isValid,
            )

            if (onDelete != null) {
                var showDeleteConfirm by remember { mutableStateOf(false) }
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Delete log")
                }
                if (showDeleteConfirm) {
                    AlertDialog(
                        onDismissRequest = { showDeleteConfirm = false },
                        title = { Text("Delete log?") },
                        text = { Text("This log entry will be permanently deleted.") },
                        confirmButton = {
                            TextButton(onClick = {
                                onDelete(l.id)
                                showDeleteConfirm = false
                                onDismiss()
                            }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
                        },
                    )
                }
            }

            Spacer(Modifier.height(Spacing.lg))
        }
    }
}
