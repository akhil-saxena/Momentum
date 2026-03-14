package com.momentum.app.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.util.ExportUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToTerms: () -> Unit = {},
    onNavigateToPrivacy: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val reminderHour by viewModel.reminderHour.collectAsStateWithLifecycle()
    val reminderMinute by viewModel.reminderMinute.collectAsStateWithLifecycle()
    val deleteStep by viewModel.deleteStep.collectAsStateWithLifecycle()
    val driveEmail by viewModel.driveEmail.collectAsStateWithLifecycle()
    val lastBackupTime by viewModel.lastBackupTime.collectAsStateWithLifecycle()
    val isBackingUp by viewModel.isBackingUp.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showTimePicker by remember { mutableStateOf(false) }
    var showDriveSheet by remember { mutableStateOf(false) }
    var showRestoreSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            // ── Appearance ──────────────────────────────────────────────
            SectionHeader("Appearance")
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Theme", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEachIndexed { index, (value, label) ->
                        SegmentedButton(
                            selected = themeMode == value,
                            onClick = { viewModel.setThemeMode(value) },
                            shape = SegmentedButtonDefaults.itemShape(index, 3),
                        ) { Text(label) }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            HorizontalDivider()

            // ── Notifications ───────────────────────────────────────────
            SectionHeader("Notifications")
            SettingsRow(
                title = "Daily Reminder",
                subtitle = if (notificationsEnabled) {
                    "Daily Reminder \u00b7 %d:%02d %s".format(
                        if (reminderHour % 12 == 0) 12 else reminderHour % 12,
                        reminderMinute,
                        if (reminderHour < 12) "AM" else "PM",
                    )
                } else null,
                trailing = {
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = { viewModel.setNotificationsEnabled(it) },
                    )
                },
            )
            if (notificationsEnabled) {
                SettingsRow(
                    title = "Reminder Time",
                    subtitle = "%d:%02d %s".format(
                        if (reminderHour % 12 == 0) 12 else reminderHour % 12,
                        reminderMinute,
                        if (reminderHour < 12) "AM" else "PM",
                    ),
                    onClick = { showTimePicker = true },
                )
            }

            HorizontalDivider()

            // ── Backup ──────────────────────────────────────────────────
            SectionHeader("Backup")
            SettingsRow(
                title = "Google Drive",
                subtitle = driveEmail ?: "Not connected",
                onClick = { showDriveSheet = true },
            )
            SettingsRow(
                title = "Export JSON",
                subtitle = "Export all data as JSON",
                onClick = {
                    scope.launch {
                        try {
                            val db = androidx.room.Room.databaseBuilder(
                                context, MomentumDatabase::class.java, "momentum.db",
                            ).build()
                            val json = ExportUtils.exportJson(db)
                            ExportUtils.shareFile(context, json, "momentum-backup.json")
                        } catch (e: Exception) {
                            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            )
            SettingsRow(
                title = "Export CSV",
                subtitle = "Export logs as CSV",
                onClick = {
                    scope.launch {
                        try {
                            val db = androidx.room.Room.databaseBuilder(
                                context, MomentumDatabase::class.java, "momentum.db",
                            ).build()
                            val csv = ExportUtils.exportCsv(db)
                            ExportUtils.shareFile(context, csv, "momentum-export.csv")
                        } catch (e: Exception) {
                            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            )

            HorizontalDivider()

            // ── Data ────────────────────────────────────────────────────
            SectionHeader("Data")
            SettingsRow(
                title = "Delete All Data",
                titleColor = MaterialTheme.colorScheme.error,
                onClick = { viewModel.requestDeleteAll() },
            )

            HorizontalDivider()

            // ── About ───────────────────────────────────────────────────
            SectionHeader("About")
            SettingsRow(title = "Version", subtitle = "1.0.0")
            SettingsRow(
                title = "Terms of Service",
                onClick = onNavigateToTerms,
            )
            SettingsRow(
                title = "Privacy Policy",
                onClick = onNavigateToPrivacy,
            )

            Spacer(Modifier.height(32.dp))
        }
    }

    // ── Time picker dialog ──────────────────────────────────────────────
    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setReminderTime(timeState.hour, timeState.minute)
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = timeState) },
        )
    }

    // ── Two-step delete dialogs ─────────────────────────────────────────
    if (deleteStep == 1) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelDelete() },
            title = { Text("Delete all data") },
            text = { Text("This will permanently delete all goals, tasks, logs, milestones, and settings.") },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmDeleteStep1() }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDelete() }) { Text("Cancel") }
            },
        )
    }
    if (deleteStep == 2) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelDelete() },
            title = { Text("Are you really sure?") },
            text = { Text("This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.executeDeleteAll() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete Everything") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDelete() }) { Text("Cancel") }
            },
        )
    }

    // ── Google Drive backup sheet ────────────────────────────────────────
    DriveBackupSheet(
        visible = showDriveSheet,
        onDismiss = { showDriveSheet = false },
        driveEmail = driveEmail,
        lastBackupTime = lastBackupTime,
        isBackingUp = isBackingUp,
        onSignedIn = { viewModel.onSignedIn(it) },
        onSignOut = { viewModel.signOut() },
        onBackupNow = { viewModel.backupNow() },
        onOpenRestore = {
            showDriveSheet = false
            showRestoreSheet = true
        },
    )

    // ── Restore picker sheet ────────────────────────────────────────────
    RestorePickerSheet(
        visible = showRestoreSheet,
        onDismiss = { showRestoreSheet = false },
        backupRepo = viewModel.getBackupRepository(),
        onRestoreComplete = {
            showRestoreSheet = false
            Toast.makeText(context, "Restore complete", Toast.LENGTH_SHORT).show()
        },
    )
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    titleColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing?.invoke()
    }
}
