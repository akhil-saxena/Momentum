package com.momentum.app.ui.screens.settings

import android.content.Intent
import android.net.Uri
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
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
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.SoundPack
import com.momentum.app.util.Analytics
import com.momentum.app.util.HapticUtils

/**
 * Settings screen providing theme selection, daily reminder configuration, task alert toggles,
 * Google Drive cloud sync, and data management (delete all). Also links to Terms and Privacy.
 *
 * @param onNavigateBack called to return to the previous screen
 * @param onNavigateToTerms called to open the Terms of Service screen
 * @param onNavigateToPrivacy called to open the Privacy Policy screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToTerms: () -> Unit = {},
    onNavigateToPrivacy: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { Analytics.screenView("SettingsScreen") }

    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val taskAlertsEnabled by viewModel.taskAlertsEnabled.collectAsStateWithLifecycle()
    val reminderHour by viewModel.reminderHour.collectAsStateWithLifecycle()
    val reminderMinute by viewModel.reminderMinute.collectAsStateWithLifecycle()
    val deleteStep by viewModel.deleteStep.collectAsStateWithLifecycle()
    val deleteComplete by viewModel.deleteComplete.collectAsStateWithLifecycle()
    val driveEmail by viewModel.driveEmail.collectAsStateWithLifecycle()
    val lastBackupTime by viewModel.lastBackupTime.collectAsStateWithLifecycle()
    val isBackingUp by viewModel.isBackingUp.collectAsStateWithLifecycle()
    val syncHour by viewModel.syncHour.collectAsStateWithLifecycle()
    val syncMinute by viewModel.syncMinute.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
    val soundPack by viewModel.soundPack.collectAsStateWithLifecycle()
    val soundVolume by viewModel.soundVolume.collectAsStateWithLifecycle()
    val taskAlertLeadMinutes by viewModel.taskAlertLeadMinutes.collectAsStateWithLifecycle()

    LaunchedEffect(deleteComplete) {
        if (deleteComplete) onNavigateBack()
    }

    val midnightUnlocked by viewModel.midnightUnlocked.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var showTimePicker by remember { mutableStateOf(false) }
    var showDriveSheet by remember { mutableStateOf(false) }
    var showRestoreSheet by remember { mutableStateOf(false) }

    // Easter eggs: 3 taps → Midnight theme, 5 taps → dev stats
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }
    var showDevStats by remember { mutableStateOf(false) }
    val devStats by viewModel.devStats.collectAsStateWithLifecycle()

    // Notification permission launcher (Android 13+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setNotificationsEnabled(granted)
        if (!granted) {
            Toast.makeText(context, "Notification permission required for reminders", Toast.LENGTH_LONG).show()
        }
    }

    // Local JSON import launcher
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importJsonBackup(context, uri)
            HapticUtils.success(context)
            Toast.makeText(context, "Backup restored", Toast.LENGTH_SHORT).show()
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            // ── Preferences ──────────────────────────────────────
            SectionLabel("Preferences")
            SettingsCard {
                // Theme — segmented button style
                SettingsRow(title = "Theme")
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg)
                        .padding(bottom = Spacing.sm),
                ) {
                    val themes = buildList {
                        add("light" to "Light")
                        add("system" to "System")
                        add("dark" to "Dark")
                        if (midnightUnlocked) add("midnight" to "Midnight")
                    }
                    themes.forEachIndexed { index, (mode, label) ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { HapticUtils.light(context); viewModel.setThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index, themes.size),
                        ) { Text(label, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Div()
                // Sound toggle
                val phoneSilent = viewModel.soundManager.isPhoneSilent()
                SettingsRow(
                    title = "Sound",
                    subtitle = when {
                        phoneSilent -> "Muted by phone settings"
                        soundEnabled -> soundPack.label
                        else -> "Off"
                    },
                    trailing = {
                        Switch(
                            colors = momentumSwitchColors(),
                            checked = soundEnabled,
                            onCheckedChange = { HapticUtils.light(context); viewModel.setSoundEnabled(it) },
                        )
                    },
                )
                if (soundEnabled) {
                    // Sound pack — same segmented style as theme
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                    ) {
                        SoundPack.entries.forEachIndexed { index, pack ->
                            SegmentedButton(
                                selected = soundPack == pack,
                                onClick = {
                                    HapticUtils.light(context)
                                    viewModel.setSoundPack(pack)
                                    viewModel.soundManager.play(SoundEvent.TASK_COMPLETE)
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, SoundPack.entries.size),
                            ) { Text(pack.label, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    Slider(
                        value = soundVolume,
                        onValueChange = { viewModel.setSoundVolume(it) },
                        onValueChangeFinished = {
                            HapticUtils.light(context)
                            viewModel.soundManager.play(SoundEvent.TASK_COMPLETE)
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier.padding(horizontal = Spacing.lg),
                    )
                }
            }

            // ── Reminders ─────────────────────────────────────────
            SectionLabel("Reminders")
            SettingsCard {
                SettingsRow(
                    title = "Daily Reminder",
                    subtitle = if (notificationsEnabled) formatTime(reminderHour, reminderMinute) else "Off",
                    trailing = {
                        Switch(
                            colors = momentumSwitchColors(),
                            checked = notificationsEnabled,
                            onCheckedChange = { enabled ->
                                HapticUtils.light(context)
                                if (enabled) {
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.setNotificationsEnabled(true)
                                    }
                                } else {
                                    viewModel.setNotificationsEnabled(false)
                                }
                            },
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
                SettingsRow(
                    title = "Task Due Alerts",
                    subtitle = if (taskAlertsEnabled) formatLeadTime(taskAlertLeadMinutes) + " before" else "Off",
                    trailing = {
                        Switch(
                            colors = momentumSwitchColors(),
                            checked = taskAlertsEnabled,
                            onCheckedChange = { HapticUtils.light(context); viewModel.setTaskAlertsEnabled(it) },
                        )
                    },
                )
                if (taskAlertsEnabled) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg, vertical = Spacing.xs)
                            .padding(bottom = Spacing.sm),
                    ) {
                        val options = listOf(5 to "5m", 30 to "30m", 60 to "1hr", 360 to "6hr")
                        options.forEachIndexed { index, (minutes, label) ->
                            SegmentedButton(
                                selected = taskAlertLeadMinutes == minutes,
                                onClick = { HapticUtils.light(context); viewModel.setTaskAlertLeadMinutes(minutes) },
                                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            ) { Text(label, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }

            // ── Data ──────────────────────────────────────────────
            SectionLabel("Data")
            SettingsCard {
                SettingsRow(
                    title = "Cloud Sync",
                    subtitle = if (driveEmail != null) {
                        "$driveEmail \u00B7 ${formatTime(syncHour, syncMinute)}"
                    } else {
                        "Not connected"
                    },
                    onClick = { showDriveSheet = true },
                    showChevron = true,
                )
                Div()
                SettingsRow(
                    title = "Export",
                    subtitle = "Save a local backup",
                    onClick = {
                        HapticUtils.light(context)
                        viewModel.exportJsonBackup(context) { intent ->
                            context.startActivity(android.content.Intent.createChooser(intent, "Save Backup"))
                        }
                    },
                    showChevron = true,
                )
                Div()
                SettingsRow(
                    title = "Import",
                    subtitle = "Restore from a backup",
                    onClick = {
                        HapticUtils.light(context)
                        importLauncher.launch(arrayOf("application/json", "application/octet-stream"))
                    },
                    showChevron = true,
                )
            }

            // ── About ─────────────────────────────────────────────
            SectionLabel("About")
            SettingsCard {
                SettingsRow(
                    title = "Version",
                    subtitle = "v2.0.0",
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (now - lastTapTime < 500) {
                            tapCount++
                        } else {
                            tapCount = 1
                        }
                        lastTapTime = now
                        if (tapCount >= 5) {
                            tapCount = 0
                            HapticUtils.success(context)
                            viewModel.loadDevStats()
                            showDevStats = true
                        } else if (tapCount >= 3 && !midnightUnlocked) {
                            HapticUtils.success(context)
                            viewModel.unlockMidnight()
                            Toast.makeText(context, "\uD83C\uDF19 Midnight theme unlocked!", Toast.LENGTH_LONG).show()
                        }
                    },
                )
                Div()
                SettingsRow(
                    title = "Terms of Service",
                    onClick = onNavigateToTerms,
                    showChevron = true,
                )
                Div()
                SettingsRow(
                    title = "Privacy Policy",
                    onClick = onNavigateToPrivacy,
                    showChevron = true,
                )
                Div()
                SettingsRow(
                    title = "Rate this app",
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.momentum.app"))
                        )
                    },
                    showChevron = true,
                )
                Div()
                SettingsRow(
                    title = "Send Feedback",
                    onClick = {
                        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:feedback@momentum-app.com")
                            putExtra(Intent.EXTRA_SUBJECT, "Momentum App Feedback")
                        }
                        context.startActivity(Intent.createChooser(emailIntent, "Send Feedback"))
                    },
                    showChevron = true,
                )
            }

            // ── Delete ────────────────────────────────────────────
            TextButton(
                onClick = { viewModel.requestDeleteAll() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text("Delete All Data")
            }

            Spacer(Modifier.height(Spacing.sm))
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

    // ── Dev Stats easter egg ────────────────────────────────────────────
    if (showDevStats && devStats != null) {
        AlertDialog(
            onDismissRequest = { showDevStats = false },
            confirmButton = { TextButton(onClick = { showDevStats = false }) { Text("Nice") } },
            title = { Text("\uD83D\uDEE0\uFE0F Dev Stats") },
            text = {
                val s = devStats!!
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    DevStatRow("Total Goals", "${s.totalGoals}")
                    DevStatRow("Active Goals", "${s.activeGoals}")
                    DevStatRow("Archived Goals", "${s.archivedGoals}")
                    DevStatRow("Total Tasks", "${s.totalTasks}")
                    DevStatRow("Completed Tasks", "${s.completedTasks}")
                    DevStatRow("Total Logs", "${s.totalLogs}")
                    DevStatRow("Total Logged", "${com.momentum.app.util.formatNum(s.totalAmount)}")
                    DevStatRow("First Log Date", s.firstLogDate ?: "—")
                    DevStatRow("Days Active", "${s.daysActive}")
                    DevStatRow("Milestones Hit", "${s.milestonesCompleted}")
                    DevStatRow("App Installed", s.installDate)
                    DevStatRow("DB Version", "v4")
                }
            },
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
    val backupMessage by viewModel.backupMessage.collectAsStateWithLifecycle()

    DriveBackupSheet(
        visible = showDriveSheet,
        onDismiss = { showDriveSheet = false; viewModel.clearBackupMessage() },
        driveEmail = driveEmail,
        lastBackupTime = lastBackupTime,
        isBackingUp = isBackingUp,
        backupMessage = backupMessage,
        syncHour = syncHour,
        syncMinute = syncMinute,
        onSignedIn = { viewModel.onSignedIn(it) },
        onSignOut = { viewModel.signOut() },
        onBackupNow = { HapticUtils.success(context); viewModel.backupNow() },
        onSyncTimeChanged = { h, m -> viewModel.setSyncTime(h, m) },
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
            HapticUtils.success(context)
            Toast.makeText(context, "Data restored", Toast.LENGTH_SHORT).show()
        },
    )
}

@Composable
private fun DevStatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

// ── Components ────────────────────────────────────────────────────────

@Composable
private fun ThemeOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(Radius.md))
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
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
                modifier = Modifier.size(22.dp),
                tint = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatLeadTime(minutes: Int): String = when {
    minutes >= 60 -> "${minutes / 60} ${if (minutes / 60 == 1) "hour" else "hours"}"
    else -> "$minutes min"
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
        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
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
