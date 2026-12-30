package com.momentum.app.ui.screens.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.momentum.app.util.DriveErrors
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
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import kotlinx.coroutines.launch

/**
 * Bottom sheet listing available Google Drive backups for restore.
 * Shows a loading indicator while fetching, then a selectable list of backups
 * with a confirmation dialog before restoring.
 *
 * @param visible controls sheet visibility
 * @param onDismiss called when the sheet should close
 * @param backupRepo repository for listing and restoring backups from Google Drive
 * @param onRestoreComplete called after a successful restore operation
 */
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

    // Listing needs Drive access; if it is missing, Google's screen asks and the list reloads.
    var askedForPermission by remember(visible) { mutableStateOf(false) }
    var reloads by remember { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) reloads++
    }

    LaunchedEffect(visible, reloads) {
        if (visible) {
            isLoading = true
            errorMessage = null
            backupRepo.listBackups()
                .onSuccess { backups = it }
                .onFailure {
                    backups = emptyList()
                    errorMessage = DriveErrors.describe(it)
                    // Ask once per opening, so a second refusal is shown instead of looping.
                    if (!askedForPermission) {
                        DriveErrors.permissionScreen(it)?.let { screen ->
                            askedForPermission = true
                            permissionLauncher.launch(screen)
                        }
                    }
                }
            isLoading = false
        }
    }

    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.sheet, end = Spacing.sheet, top = Spacing.xs, bottom = Spacing.sheet),
        ) {
            Text("Restore from backup", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(Spacing.md))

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
                        "No backups in your Google Drive yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                else -> {
                    Text(
                        "Pick a backup to restore",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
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

            Spacer(Modifier.height(Spacing.lg))
        }
    }

    // Confirmation dialog
    if (showConfirm && selectedBackup != null) {
        if (isRestoring) {
            // Show a non-dismissable restoring state via AlertDialog since MomentumDialog is text-only
            AlertDialog(
                onDismissRequest = {},
                confirmButton = {},
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(IconSize.lg), strokeWidth = 2.dp)
                        Text("Restoring\u2026")
                    }
                },
            )
        } else {
            MomentumDialog(
                title = "Restore backup?",
                text = "Everything in the app now will be replaced by \u201C${selectedBackup!!.name}\u201D. This cannot be undone.",
                confirmText = "Restore",
                dismissText = "Cancel",
                onConfirm = {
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
                                errorMessage = DriveErrors.describe(it)
                            }
                    }
                },
                onDismiss = {
                    showConfirm = false
                    selectedBackup = null
                },
            )
        }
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
        Column(modifier = Modifier.padding(Spacing.md)) {
            Text(
                text = backup.name ?: "Unnamed backup",
                style = MaterialTheme.typography.bodyMedium,
            )
            val savedTime = backup.modifiedTime
            if (savedTime != null) {
                Text(
                    text = formatDriveTime(savedTime.toString()),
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
        val formatter = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a")
        local.format(formatter)
    } catch (_: Exception) {
        isoTime
    }
}
