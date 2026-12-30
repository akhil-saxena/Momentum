package com.momentum.app.ui

import com.momentum.app.ui.theme.Ui
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.theme.MomentumTheme
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import dagger.hilt.android.AndroidEntryPoint

/**
 * Lightweight activity launched by the home screen widget's "+" button.
 *
 * Displays a floating dialog where the user can quickly log progress for
 * a specific goal (identified by the `goal_id` intent extra) without
 * navigating through the full app. After logging, it broadcasts a
 * widget-refresh intent so the widget updates immediately.
 */
@AndroidEntryPoint
class QuickLogActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val goalId = intent.getStringExtra("goal_id") ?: run { finish(); return }

        setContent {
            MomentumTheme {
                QuickLogDialog(
                    goalId = goalId,
                    onDismiss = { finish() },
                    onLogged = { success ->
                        if (success) {
                            Toast.makeText(this, "Logged", Toast.LENGTH_SHORT).show()
                            // Explicit package: implicit broadcasts to manifest receivers are
                            // blocked on API 26+, so without this the widgets never refresh.
                            sendBroadcast(
                                Intent("com.momentum.goals.WIDGET_REFRESH").setPackage(packageName),
                            )
                        } else {
                            Toast.makeText(this, "That goal is no longer here", Toast.LENGTH_SHORT).show()
                        }
                        finish()
                    },
                )
            }
        }
    }
}

/**
 * Dialog composable that presents a simple numeric input for logging progress.
 *
 * Displays the goal name and unit, and validates that the entered amount is a
 * positive number before calling [QuickLogViewModel.log].
 *
 * @param goalId the ID of the goal to log progress for
 * @param onDismiss callback invoked when the dialog is dismissed
 * @param onLogged callback invoked after a successful log entry
 * @param viewModel the ViewModel that loads goal info and persists the log
 */
@Composable
private fun QuickLogDialog(
    goalId: String,
    onDismiss: () -> Unit,
    onLogged: (Boolean) -> Unit,
    viewModel: QuickLogViewModel = hiltViewModel(
        creationCallback = { factory: QuickLogViewModel.Factory ->
            factory.create(goalId)
        }
    ),
) {
    val goalName by viewModel.goalName.collectAsState()
    val unit by viewModel.unit.collectAsState()
    var amount by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = Ui.card,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Log progress",
                    style = MaterialTheme.typography.titleMedium,
                )

                if (goalName.isNotEmpty()) {
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = goalName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(Spacing.lg))

                MomentumTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = "Amount ($unit)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )

                Spacer(Modifier.height(Spacing.lg))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    MomentumTextButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    MomentumButton(
                        text = "Log",
                        onClick = {
                            if (isSubmitting) return@MomentumButton
                            val value = amount.toDoubleOrNull()
                            if (value != null && value > 0) {
                                isSubmitting = true
                                // Finish only AFTER the write commits, so finishing the activity
                                // doesn't cancel the coroutine and silently drop the log.
                                viewModel.log(value) { success -> onLogged(success) }
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
