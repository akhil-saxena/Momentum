package com.momentum.app.ui.screens.settings

import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.ui.semantics.Role
import com.momentum.app.ui.theme.momentumSwitchColors
import androidx.compose.foundation.layout.Row
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumOutlinedButton
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing

/**
 * Bottom sheet for managing Google Drive cloud backup.
 * Shows Google Sign-In when not connected, or backup/restore actions when signed in.
 *
 * @param visible controls sheet visibility
 * @param onDismiss called when the sheet should close
 * @param driveEmail the signed-in Google account email, or null if not connected
 * @param lastBackupTime ISO timestamp of the last successful backup, or null
 * @param isBackingUp true while a backup is in progress
 * @param backupMessage success or error message from the last backup attempt
 * @param syncHour the hour (0-23) for the daily auto-sync
 * @param syncMinute the minute (0-59) for the daily auto-sync
 * @param onSignedIn called with the email after successful Google Sign-In
 * @param onSignOut called when the user signs out
 * @param onBackupNow called to trigger an immediate backup
 * @param onSyncTimeChanged called with (hour, minute) when the user picks a new sync time
 * @param onOpenRestore called to navigate to the restore-picker sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriveBackupSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    driveEmail: String?,
    lastBackupTime: String?,
    isBackingUp: Boolean,
    backupMessage: String?,
    syncHour: Int,
    syncMinute: Int,
    onSignedIn: (String) -> Unit,
    onSignOut: () -> Unit,
    onBackupNow: () -> Unit,
    onSyncTimeChanged: (Int, Int) -> Unit,
    onOpenRestore: () -> Unit,
    includePhotos: Boolean = true,
    onIncludePhotosChange: (Boolean) -> Unit = {},
    onSaveFile: () -> Unit = {},
    onRestoreFile: () -> Unit = {},
) {
    val context = LocalContext.current

    val signInClient = remember {
        GoogleSignIn.getClient(
            context,
            GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(Scope(DriveScopes.DRIVE_FILE))
                .build()
        )
    }

    var signInError by remember { mutableStateOf<String?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            try {
                val account = GoogleSignIn.getSignedInAccountFromIntent(result.data).result
                account?.email?.let { onSignedIn(it) }
                signInError = null
            } catch (e: Exception) {
                signInError = "Sign-in failed: ${e.message}"
            }
        } else {
            // Google reports a refusal as a cancelled result and puts the reason inside it.
            signInError = signInFailure(result.data)
        }
    }

    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.sheet, end = Spacing.sheet, top = Spacing.xs, bottom = Spacing.sheet),
            verticalArrangement = Arrangement.spacedBy(Spacing.field),
        ) {
            Text("Backup and restore", style = MaterialTheme.typography.headlineSmall)
            // What a backup holds and where it goes, said once for both kinds below.
            Text(
                "A backup holds everything in the app. It is saved only where you put it: your own Google Drive, " +
                    "or a file you keep. It is never sent to us, and we cannot see it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = includePhotos, role = Role.Switch, onValueChange = onIncludePhotosChange),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Include photos", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (includePhotos) "Journal and note photos are in the backup" else "Smaller backups, without your photos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = includePhotos, onCheckedChange = null, colors = momentumSwitchColors())
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Google Drive", style = MaterialTheme.typography.titleMedium)

            if (driveEmail == null) {
                // Not signed in
                Text(
                    "Connect your Google account to back up your data to Google Drive.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (signInError != null) {
                    Text(
                        signInError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                MomentumButton(
                    text = "Connect Google Drive",
                    onClick = { signInError = null; launcher.launch(signInClient.signInIntent) },
                )
            } else {
                // Signed in
                Text(
                    "Signed in as $driveEmail",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (lastBackupTime != null) {
                    Text(
                        "Last backup: ${formatBackupTime(lastBackupTime)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                MomentumButton(
                    text = if (isBackingUp) "Backing up\u2026" else "Back up now",
                    onClick = onBackupNow,
                    enabled = !isBackingUp,
                    loading = isBackingUp,
                )

                if (backupMessage != null) {
                    Text(
                        backupMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (backupMessage.startsWith("Backup saved"))
                            MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                    )
                }

                Text(
                    "Backups are saved to your Google Drive in the \"Momentum Backups\" folder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Auto-sync time picker
                var showTimePicker by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Auto-sync time", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { showTimePicker = true }) {
                        val h12 = if (syncHour % 12 == 0) 12 else syncHour % 12
                        val amPm = if (syncHour < 12) "AM" else "PM"
                        Text("%d:%02d %s".format(h12, syncMinute, amPm))
                    }
                }

                if (showTimePicker) {
                    val timePickerState = rememberTimePickerState(
                        initialHour = syncHour,
                        initialMinute = syncMinute,
                    )
                    AlertDialog(
                        onDismissRequest = { showTimePicker = false },
                        confirmButton = {
                            TextButton(onClick = {
                                onSyncTimeChanged(timePickerState.hour, timePickerState.minute)
                                showTimePicker = false
                            }) { Text("OK") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
                        },
                        text = { TimePicker(state = timePickerState) },
                    )
                }

                MomentumOutlinedButton(
                    text = "Restore from backup",
                    onClick = onOpenRestore,
                )

                MomentumTextButton(
                    text = "Sign out",
                    onClick = {
                        signInClient.signOut()
                        onSignOut()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // A file on this phone: no account needed, and a way to move data by hand.
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("A file on this phone", style = MaterialTheme.typography.titleMedium)
            Text(
                "Save everything to a file you can keep or send, or restore from one.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MomentumOutlinedButton(text = "Save a backup file", onClick = onSaveFile)
            MomentumTextButton(text = "Restore from a file", onClick = onRestoreFile, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(Spacing.lg))
        }
    }
}

/**
 * Turns a failed Google sign-in into something a person can act on. A plain cancel says
 * nothing; a refusal names its cause.
 */
private fun signInFailure(data: android.content.Intent?): String? {
    val code = runCatching {
        GoogleSignIn.getSignedInAccountFromIntent(data).getResult(com.google.android.gms.common.api.ApiException::class.java)
        null
    }.getOrElse { (it as? com.google.android.gms.common.api.ApiException)?.statusCode }
    return when (code) {
        // The user backed out of the account picker.
        null, 12501 -> null
        10 -> "Google does not recognise this copy of the app (error 10). Its signing key has not been registered for Google sign-in yet."
        7 -> "No connection. Check the internet and try again."
        12502 -> "A sign-in is already in progress."
        else -> "Google sign-in failed (error $code)."
    }
}

private fun formatBackupTime(isoTime: String): String {
    return try {
        val dateTime = java.time.LocalDateTime.parse(isoTime)
        val formatter = java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a")
        dateTime.format(formatter)
    } catch (_: Exception) {
        isoTime
    }
}
