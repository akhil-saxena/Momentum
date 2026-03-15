package com.momentum.app.ui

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
                    onLogged = {
                        Toast.makeText(this, "Logged!", Toast.LENGTH_SHORT).show()
                        sendBroadcast(Intent("com.momentum.app.WIDGET_REFRESH"))
                        finish()
                    },
                )
            }
        }
    }
}

@Composable
private fun QuickLogDialog(
    goalId: String,
    onDismiss: () -> Unit,
    onLogged: () -> Unit,
    viewModel: QuickLogViewModel = hiltViewModel(
        creationCallback = { factory: QuickLogViewModel.Factory ->
            factory.create(goalId)
        }
    ),
) {
    val goalName by viewModel.goalName.collectAsState()
    val unit by viewModel.unit.collectAsState()
    var amount by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(Radius.lg),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Log Progress",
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
                            val value = amount.toDoubleOrNull()
                            if (value != null && value > 0) {
                                viewModel.log(value)
                                onLogged()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
