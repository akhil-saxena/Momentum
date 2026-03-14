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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.ui.theme.MomentumTheme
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
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Log Progress",
                    style = MaterialTheme.typography.titleMedium,
                )

                if (goalName.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = goalName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount ($unit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                    ),
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val value = amount.toDoubleOrNull()
                            if (value != null && value > 0) {
                                viewModel.log(value)
                                onLogged()
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                    ) {
                        Text("Log", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
