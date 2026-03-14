package com.momentum.app.ui.screens.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes
import com.momentum.app.ui.components.MomentumBottomSheet

@Composable
fun DriveBackupSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    driveEmail: String?,
    lastBackupTime: String?,
    isBackingUp: Boolean,
    onSignedIn: (String) -> Unit,
    onSignOut: () -> Unit,
    onBackupNow: () -> Unit,
    onOpenRestore: () -> Unit,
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

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data).result
            account?.email?.let { onSignedIn(it) }
        }
    }

    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Google Drive Backup", style = MaterialTheme.typography.titleMedium)

            if (driveEmail == null) {
                // Not signed in
                Text(
                    "Connect your Google account to back up your data to Google Drive.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { launcher.launch(signInClient.signInIntent) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Text("Connect Google Drive", fontWeight = FontWeight.SemiBold)
                }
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

                Button(
                    onClick = onBackupNow,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    enabled = !isBackingUp,
                ) {
                    if (isBackingUp) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Backing up\u2026")
                    } else {
                        Text("Backup Now", fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedButton(
                    onClick = onOpenRestore,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text("Restore from Backup", fontWeight = FontWeight.SemiBold)
                }

                TextButton(
                    onClick = {
                        signInClient.signOut()
                        onSignOut()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Sign Out")
                }
            }

            Spacer(Modifier.height(16.dp))
        }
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
