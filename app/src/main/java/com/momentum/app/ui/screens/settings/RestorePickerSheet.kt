package com.momentum.app.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.api.services.drive.model.File as DriveFile
import com.momentum.app.data.repository.BackupRepository
import com.momentum.app.ui.components.MomentumBottomSheet
import kotlinx.coroutines.launch

@Composable
fun RestorePickerSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    backupRepo: BackupRepository,
    onRestoreComplete: () -> Unit,
) {
    var backups by remember { mutableStateOf<List<DriveFile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedBackup by remember { mutableStateOf<DriveFile?>(null) }
    var showConfirm by remember { mutableStateOf(false) }
    var isRestoring by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(visible) {
        if (visible) {
            isLoading = true
            errorMessage = null
            backupRepo.listBackups()
                .onSuccess { backups = it }
                .onFailure {
                    backups = emptyList()
                    errorMessage = it.message ?: "Failed to load backups"
                }
            isLoading = false
        }
    }

    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Text("Restore from Backup", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                errorMessage != null -> {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                backups.isEmpty() -> {
                    Text(
                        "No backups found on Google Drive.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                else -> {
                    Text(
                        "Select a backup to restore:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(backups, key = { it.id }) { backup ->
                            BackupItem(
                                backup = backup,
                                onClick = {
                                    selectedBackup = backup
                                    showConfirm = true
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    // Confirmation dialog
    if (showConfirm && selectedBackup != null) {
        AlertDialog(
            onDismissRequest = {
                if (!isRestoring) {
                    showConfirm = false
                    selectedBackup = null
                }
            },
            title = { Text("Restore backup?") },
            text = {
                if (isRestoring) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        Text("Restoring\u2026")
                    }
                } else {
                    Text("This will merge \"${selectedBackup!!.name}\" into your current data. Existing entries will be updated.")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            isRestoring = true
                            backupRepo.restoreFromBackup(selectedBackup!!.id)
                                .onSuccess {
                                    isRestoring = false
                                    showConfirm = false
                                    selectedBackup = null
                                    onRestoreComplete()
                                }
                                .onFailure {
                                    isRestoring = false
                                    showConfirm = false
                                    selectedBackup = null
                                    errorMessage = "Restore failed: ${it.message}"
                                }
                        }
                    },
                    enabled = !isRestoring,
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showConfirm = false
                        selectedBackup = null
                    },
                    enabled = !isRestoring,
                ) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun BackupItem(
    backup: DriveFile,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = backup.name ?: "Unknown",
                style = MaterialTheme.typography.bodyMedium,
            )
            val createdTime = backup.createdTime
            if (createdTime != null) {
                Text(
                    text = formatDriveTime(createdTime.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun formatDriveTime(isoTime: String): String {
    return try {
        val instant = java.time.Instant.parse(isoTime)
        val local = java.time.LocalDateTime.ofInstant(instant, java.time.ZoneId.systemDefault())
        val formatter = java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a")
        local.format(formatter)
    } catch (_: Exception) {
        isoTime
    }
}
