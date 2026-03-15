package com.momentum.app.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumDivider
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.theme.Elevation
import com.momentum.app.ui.theme.momentumTopAppBarColors
import com.momentum.app.ui.theme.momentumSwitchColors
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing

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
    val deleteComplete by viewModel.deleteComplete.collectAsStateWithLifecycle()
    val driveEmail by viewModel.driveEmail.collectAsStateWithLifecycle()
    val lastBackupTime by viewModel.lastBackupTime.collectAsStateWithLifecycle()
    val isBackingUp by viewModel.isBackingUp.collectAsStateWithLifecycle()

    LaunchedEffect(deleteComplete) {
        if (deleteComplete) onNavigateBack()
    }

    val context = LocalContext.current
    var showTimePicker by remember { mutableStateOf(false) }
    var showDriveSheet by remember { mutableStateOf(false) }
    var showRestoreSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = momentumTopAppBarColors(),
                title = { Text("Settings") },
                navigationIcon = {
                    MomentumIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onNavigateBack,
                        contentDescription = "Back",
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            // ── Theme ─────────────────────────────────────────────────
            SectionHeader("Theme")
            SettingsCard {
                SettingsRow(
                    title = "Dark Mode",
                    subtitle = when (themeMode) {
                        "dark" -> "On"
                        "light" -> "Off"
                        else -> "System default"
                    },
                    trailing = {
                        Switch(
                            colors = momentumSwitchColors(),
                            checked = themeMode == "dark",
                            onCheckedChange = { viewModel.setThemeMode(if (it) "dark" else "light") },
                        )
                    },
                )
            }

            // ── Notifications ─────────────────────────────────────────
            SectionHeader("Notifications")
            SettingsCard {
                SettingsRow(
                    title = "Daily Reminder",
                    subtitle = if (notificationsEnabled) {
                        formatTime(reminderHour, reminderMinute)
                    } else "Off",
                    trailing = {
                        Switch(
                            colors = momentumSwitchColors(),
                            checked = notificationsEnabled,
                            onCheckedChange = { viewModel.setNotificationsEnabled(it) },
                        )
                    },
                )
                if (notificationsEnabled) {
                    SettingsDivider()
                    SettingsRow(
                        title = "Reminder Time",
                        subtitle = formatTime(reminderHour, reminderMinute),
                        onClick = { showTimePicker = true },
                        showChevron = true,
                    )
                }
            }

            // ── Cloud Sync ────────────────────────────────────────────
            SectionHeader("Cloud Sync")
            SettingsCard {
                SettingsRow(
                    title = "Google Drive",
                    subtitle = driveEmail ?: "Not connected",
                    onClick = { showDriveSheet = true },
                    showChevron = true,
                )
            }

            // ── Data ──────────────────────────────────────────────────
            SectionHeader("Data")
            SettingsCard {
                SettingsRow(
                    title = "Delete All Data",
                    titleColor = MaterialTheme.colorScheme.error,
                    subtitle = "Permanently remove all goals, tasks, and logs",
                    onClick = { viewModel.requestDeleteAll() },
                )
            }

            // ── About ─────────────────────────────────────────────────
            SectionHeader("About")
            SettingsCard {
                SettingsRow(title = "Version", subtitle = "v1.0.1")
                SettingsDivider()
                SettingsRow(
                    title = "Terms of Service",
                    onClick = onNavigateToTerms,
                    showChevron = true,
                )
                SettingsDivider()
                SettingsRow(
                    title = "Privacy Policy",
                    onClick = onNavigateToPrivacy,
                    showChevron = true,
                )
            }

            Spacer(Modifier.height(Spacing.lg))
        }
    }

    // ── Time picker ───────────────────────────────────────────────────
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

    // ── Two-step delete ───────────────────────────────────────────────
    if (deleteStep == 1) {
        MomentumDialog(
            title = "Delete all data?",
            text = "This will permanently delete all goals, tasks, logs, milestones, and settings. This action cannot be undone.",
            confirmText = "Continue",
            dismissText = "Cancel",
            onConfirm = { viewModel.confirmDeleteStep1() },
            onDismiss = { viewModel.cancelDelete() },
        )
    }
    if (deleteStep == 2) {
        MomentumDialog(
            title = "Are you sure?",
            text = "All your data will be permanently erased. This cannot be reversed.",
            confirmText = "Delete Everything",
            dismissText = "Cancel",
            onConfirm = { viewModel.executeDeleteAll() },
            onDismiss = { viewModel.cancelDelete() },
            isDanger = true,
        )
    }

    // ── Google Drive sheet ────────────────────────────────────────────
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

    // ── Restore picker ────────────────────────────────────────────────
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

private fun formatTime(hour: Int, minute: Int): String {
    val h = if (hour % 12 == 0) 12 else hour % 12
    val amPm = if (hour < 12) "AM" else "PM"
    return "%d:%02d %s".format(h, minute, amPm)
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = Spacing.xxxl, end = Spacing.lg, bottom = Spacing.xs),
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg),
        shape = RoundedCornerShape(Radius.lg),
        elevation = CardDefaults.cardElevation(defaultElevation = Elevation.miniCard),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsDivider() {
    MomentumDivider(withPadding = false, modifier = Modifier.padding(horizontal = Spacing.lg))
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    titleColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    showChevron: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Spacing.lg, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (trailing != null) {
            trailing()
        } else if (showChevron) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(IconSize.md),
            )
        }
    }
}
