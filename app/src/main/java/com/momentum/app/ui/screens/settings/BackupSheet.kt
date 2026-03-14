package com.momentum.app.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.util.ExportUtils
import kotlinx.coroutines.launch

@Composable
fun BackupSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Backup & Sync", style = MaterialTheme.typography.titleMedium)

            OutlinedButton(
                onClick = {
                    scope.launch {
                        try {
                            val db = androidx.room.Room.databaseBuilder(
                                context, MomentumDatabase::class.java, "momentum.db"
                            ).build()
                            val json = ExportUtils.exportJson(db)
                            ExportUtils.shareFile(context, json, "momentum-backup.json")
                        } catch (e: Exception) {
                            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Export JSON")
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        try {
                            val db = androidx.room.Room.databaseBuilder(
                                context, MomentumDatabase::class.java, "momentum.db"
                            ).build()
                            val csv = ExportUtils.exportCsv(db)
                            ExportUtils.shareFile(context, csv, "momentum-export.csv")
                        } catch (e: Exception) {
                            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Export CSV")
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Google Drive placeholder
            OutlinedButton(
                onClick = {
                    Toast.makeText(context, "Google Drive sync coming soon", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Google Drive Backup")
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Delete all data
            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text("Delete All Data")
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All Data?") },
            text = { Text("This will permanently delete all your goals, tasks, logs, and settings. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            try {
                                val db = androidx.room.Room.databaseBuilder(
                                    context, MomentumDatabase::class.java, "momentum.db"
                                ).build()
                                db.clearAllTables()
                                Toast.makeText(context, "All data deleted", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                        showDeleteConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}
