package com.momentum.app.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            // ══════════════════════════════════════════════════════════
            // Preferences card
            // ══════════════════════════════════════════════════════════
            SectionLabel("Preferences")
            SettingsCard {
                // Theme — icon row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Theme", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        ThemeIcon(
                            icon = Icons.Default.LightMode,
                            label = "Light",
                            selected = themeMode == "light",
                            onClick = { viewModel.setThemeMode("light") },
                        )
                        ThemeIcon(
                            icon = Icons.Default.PhoneAndroid,
                            label = "Auto",
                            selected = themeMode == "system",
                            onClick = { viewModel.setThemeMode("system") },
                        )
                        ThemeIcon(
                            icon = Icons.Default.DarkMode,
                            label = "Dark",
                            selected = themeMode == "dark",
                            onClick = { viewModel.setThemeMode("dark") },
                        )
                    }
                }

                Div()

                // Daily goal reminder
                SettingsRow(
                    title = "Daily Reminder",
                    subtitle = if (notificationsEnabled) formatTime(reminderHour, reminderMinute) else null,
                    trailing = {
                        Switch(
                            colors = momentumSwitchColors(),
                            checked = notificationsEnabled,
                            onCheckedChange = { viewModel.setNotificationsEnabled(it) },
                        )
                    },
                )
                if (notificationsEnabled) {
                    Div()
                    SettingsRow(
                        title = "Reminder Time",
                        subtitle = formatTime(reminderHour, reminderMinute),
                        onClick = { showTimePicker = true },
                        showChevron = true,
                    )
                }

                Div()

                // Task due alerts
                SettingsRow(
                    title = "Task Due Alerts",
                    subtitle = "Notify at task due time",
                    trailing = {
                        Switch(
                            colors = momentumSwitchColors(),
                            checked = notificationsEnabled, // TODO: separate state
                            onCheckedChange = { viewModel.setNotificationsEnabled(it) },
                        )
                    },
                )
            }

            // ══════════════════════════════════════════════════════════
            // Account card
            // ══════════════════════════════════════════════════════════
            SectionLabel("Account")
            SettingsCard {
                // Cloud sync
                SettingsRow(
                    title = "Cloud Sync",
                    subtitle = driveEmail ?: "Not connected",
                    onClick = { showDriveSheet = true },
                    showChevron = true,
                )

                Div()

                // Version
                SettingsRow(title = "Version", subtitle = "v1.0.1")

                Div()

                // Terms
                SettingsRow(
                    title = "Terms of Service",
                    onClick = onNavigateToTerms,
                    showChevron = true,
                )

                Div()

                // Privacy
                SettingsRow(
                    title = "Privacy Policy",
                    onClick = onNavigateToPrivacy,
                    showChevron = true,
                )

                Div()

                // Delete all
                SettingsRow(
                    title = "Delete All Data",
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { viewModel.requestDeleteAll() },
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

// ── Reusable components ──────────────────────────────────────────────

@Composable
private fun ThemeIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
                tint = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatTime(hour: Int, minute: Int): String {
    val h = if (hour % 12 == 0) 12 else hour % 12
    val amPm = if (hour < 12) "AM" else "PM"
    return "%d:%02d %s".format(h, minute, amPm)
}

@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.lg),
        elevation = CardDefaults.cardElevation(defaultElevation = Elevation.miniCard),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(content = content)
    }
}

@Composable
private fun Div() {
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
