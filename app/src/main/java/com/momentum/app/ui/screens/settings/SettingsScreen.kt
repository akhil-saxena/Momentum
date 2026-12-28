package com.momentum.app.ui.screens.settings

import com.momentum.app.ui.sound.Sfx
import com.momentum.app.ui.theme.WeekStart
import com.momentum.app.util.JournalLock
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.components.IconBadge
import com.momentum.app.ui.theme.ComponentSize
import androidx.compose.foundation.BorderStroke
import com.momentum.app.ui.components.MomentumSegmented
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.cardBorder
import com.momentum.app.ui.components.MomentumTopBar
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhoneAndroid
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
import com.momentum.app.ui.theme.raised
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
    val weekStart by viewModel.weekStart.collectAsStateWithLifecycle()
    val journalLock by viewModel.journalLock.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val taskAlertsEnabled by viewModel.taskAlertsEnabled.collectAsStateWithLifecycle()
    val journalReminder by viewModel.journalReminder.collectAsStateWithLifecycle()
    val journalReminderMinutes by viewModel.journalReminderMinutes.collectAsStateWithLifecycle()
    var showJournalTimePicker by remember { mutableStateOf(false) }
    val toastContext = LocalContext.current
    val journalPermissionLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setJournalReminder(granted)
        if (!granted) {
            Toast.makeText(toastContext, "Notification permission required for reminders", Toast.LENGTH_LONG).show()
        }
    }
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

    // Easter egg: 3 taps → Midnight theme
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }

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
            HapticUtils.success(context); Sfx.play(SoundEvent.CREATED)
            Toast.makeText(context, "Backup restored", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            MomentumTopBar(title = "Settings", onBack = onNavigateBack)
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxl),
        ) {
            // ── Preferences ──────────────────────────────────────
            SettingsSection("Preferences") {
                // Theme — segmented button style
                SettingsRow(title = "Theme", icon = AppIcons.resolve("palette"), iconColor = Hue.Grape)
                val themes = buildList {
                    add("light" to "Light")
                    add("system" to "System")
                    add("dark" to "Dark")
                    if (midnightUnlocked) add("midnight" to "Midnight")
                }
                MomentumSegmented(
                    options = themes,
                    selected = themeMode,
                    onSelect = { viewModel.setThemeMode(it) },
                    modifier = Modifier.padding(horizontal = Spacing.lg).padding(bottom = Spacing.md),
                )
                Div()
                SettingsRow(title = "Week starts on", icon = AppIcons.resolve("calendar"), iconColor = Hue.Grape)
                MomentumSegmented(
                    options = listOf(WeekStart.SUNDAY to "Sunday", WeekStart.MONDAY to "Monday"),
                    selected = weekStart,
                    onSelect = { viewModel.setWeekStart(it) },
                    modifier = Modifier.padding(horizontal = Spacing.lg).padding(bottom = Spacing.md),
                )
                Div()
                // Sound toggle
                val phoneSilent = viewModel.soundManager.isPhoneSilent()
                SettingsRow(
                    title = "Sound", icon = AppIcons.resolve("volume"), iconColor = Hue.Berry,
                    subtitle = when {
                        phoneSilent -> "Muted by phone settings"
                        soundEnabled -> soundPack.label
                        else -> "Off"
                    },
                    checked = soundEnabled,
                    onCheckedChange = { HapticUtils.light(context); viewModel.setSoundEnabled(it) },
                )
                if (soundEnabled) {
                    // Sound pack — same segmented style as theme
                    MomentumSegmented(
                        options = SoundPack.entries.map { it to it.label },
                        selected = soundPack,
                        onSelect = {
                            viewModel.setSoundPack(it)
                            viewModel.soundManager.play(SoundEvent.HABIT_DONE)
                        },
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                    )
                    // Volume, with quiet and loud marks so the slider explains itself
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.lg).padding(bottom = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        Icon(
                            AppIcons.resolve("volume-low"),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(IconSize.md),
                        )
                        Slider(
                            value = soundVolume,
                            onValueChange = { viewModel.setSoundVolume(it) },
                            onValueChangeFinished = {
                                HapticUtils.light(context)
                                viewModel.soundManager.play(SoundEvent.HABIT_DONE)
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f),
                            thumb = {
                                Box(
                                    Modifier
                                        .size(22.dp)
                                        .raised(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                                )
                            },
                            track = { state ->
                                SliderDefaults.Track(
                                    sliderState = state,
                                    modifier = Modifier.height(6.dp),
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    drawStopIndicator = null,
                                    thumbTrackGapSize = 0.dp,
                                )
                            },
                        )
                        Icon(
                            AppIcons.resolve("volume"),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(IconSize.md),
                        )
                    }
                }
            }

            // ── Reminders ─────────────────────────────────────────
            SettingsSection("Reminders") {
                SettingsRow(
                    title = "Daily Reminder", icon = AppIcons.resolve("bell"), iconColor = Hue.Sun,
                    subtitle = if (notificationsEnabled) "On" else "Off",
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
                if (notificationsEnabled) {
                    Div()
                    SettingsRow(
                        title = "Reminder Time", icon = AppIcons.resolve("clock"), iconColor = Hue.Sun,
                        subtitle = formatTime(reminderHour, reminderMinute),
                        onClick = { showTimePicker = true },
                        showChevron = true,
                    )
                }
                Div()
                SettingsRow(
                    title = "Task Due Alerts", icon = AppIcons.resolve("alarm"), iconColor = Hue.Sun,
                    subtitle = if (taskAlertsEnabled) formatLeadTime(taskAlertLeadMinutes) + " before" else "Off",
                    checked = taskAlertsEnabled,
                    onCheckedChange = { HapticUtils.light(context); viewModel.setTaskAlertsEnabled(it) },
                )
                if (taskAlertsEnabled) {
                    MomentumSegmented(
                        options = listOf(5 to "5 min", 30 to "30 min", 60 to "1 hr", 360 to "6 hr"),
                        selected = taskAlertLeadMinutes,
                        onSelect = { viewModel.setTaskAlertLeadMinutes(it) },
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs).padding(bottom = Spacing.md),
                    )
                }
                Div()
                SettingsRow(
                    title = "Journal Reminder", icon = AppIcons.resolve("journal"), iconColor = Hue.Journal,
                    subtitle = if (journalReminder) "On days with no entry yet" else "Off",
                    checked = journalReminder,
                    onCheckedChange = { enabled ->
                        HapticUtils.light(context)
                        if (enabled && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                            journalPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.setJournalReminder(enabled)
                        }
                    },
                )
                if (journalReminder) {
                    Div()
                    SettingsRow(
                        title = "Journal Reminder Time", icon = AppIcons.resolve("clock"), iconColor = Hue.Journal,
                        subtitle = formatTime(journalReminderMinutes / 60, journalReminderMinutes % 60),
                        onClick = { showJournalTimePicker = true },
                        showChevron = true,
                    )
                }
                Div()
                SettingsRow(
                    title = "Notification types", icon = AppIcons.resolve("bell"), iconColor = Hue.Sun,
                    subtitle = "Daily summary, task alerts, habit and journal reminders",
                    onClick = { com.momentum.app.util.NotificationChannels.openSystemSettings(context) },
                    showChevron = true,
                )
            }

            // ── Privacy ───────────────────────────────────────────
            SettingsSection("Privacy") {
                val lockAvailable = remember { JournalLock.isAvailable(context) }
                SettingsRow(
                    title = "Lock journal", icon = AppIcons.resolve("lock"), iconColor = Hue.Journal,
                    subtitle = when {
                        !lockAvailable && journalLock -> "Not in force: this phone has no screen lock"
                        !lockAvailable -> "Set a screen lock on this phone first"
                        journalLock -> "Opens with fingerprint or screen lock"
                        else -> "Off"
                    },
                    checked = journalLock,
                    onCheckedChange = { on ->
                        HapticUtils.light(context)
                        // Turning it on or off both need the owner, so the lock cannot be
                        // switched off by whoever happens to hold the phone.
                        if (lockAvailable) {
                            JournalLock.authenticate(context, if (on) "Lock journal" else "Turn off journal lock") { ok ->
                                if (ok) viewModel.setJournalLock(on)
                            }
                        } else if (!on) {
                            // Nothing to confirm against, and the lock is not holding anyway.
                            viewModel.setJournalLock(false)
                        }
                    },
                )
            }

            // ── Data ──────────────────────────────────────────────
            SettingsSection("Data") {
                SettingsRow(
                    title = "Cloud Sync", icon = AppIcons.resolve("cloud"), iconColor = Hue.Sky,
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
                    title = "Export", icon = AppIcons.resolve("upload"), iconColor = Hue.Sky,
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
                    title = "Import", icon = AppIcons.resolve("download"), iconColor = Hue.Sky,
                    subtitle = "Restore from a backup",
                    onClick = {
                        HapticUtils.light(context)
                        // A zip from this version, or a JSON backup from an earlier one.
                        importLauncher.launch(
                            arrayOf("application/zip", "application/x-zip-compressed", "application/json", "application/octet-stream"),
                        )
                    },
                    showChevron = true,
                )
            }

            // ── About ─────────────────────────────────────────────
            SettingsSection("About") {
                SettingsRow(
                    title = "Version", icon = AppIcons.resolve("info"), iconColor = Hue.Teal,
                    subtitle = "v${com.momentum.app.BuildConfig.VERSION_NAME}",
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (now - lastTapTime < 500) {
                            tapCount++
                        } else {
                            tapCount = 1
                        }
                        lastTapTime = now
                        if (tapCount >= 3 && !midnightUnlocked) {
                            HapticUtils.success(context); Sfx.play(SoundEvent.CREATED)
                            viewModel.unlockMidnight()
                            Toast.makeText(context, "\uD83C\uDF19 Midnight theme unlocked!", Toast.LENGTH_LONG).show()
                        }
                    },
                )
                Div()
                SettingsRow(
                    title = "Terms of Service", icon = AppIcons.resolve("file-text"), iconColor = Hue.Teal,
                    onClick = onNavigateToTerms,
                    showChevron = true,
                )
                Div()
                SettingsRow(
                    title = "Privacy Policy", icon = AppIcons.resolve("shield"), iconColor = Hue.Teal,
                    onClick = onNavigateToPrivacy,
                    showChevron = true,
                )
                Div()
                SettingsRow(
                    title = "Rate this app", icon = AppIcons.resolve("star"), iconColor = Hue.Teal,
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.momentum.app"))
                        )
                    },
                    showChevron = true,
                )
                Div()
                SettingsRow(
                    title = "Send Feedback", icon = AppIcons.resolve("mail"), iconColor = Hue.Teal,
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
            Spacer(Modifier.height(Spacing.sm))
            OutlinedButton(
                onClick = { viewModel.requestDeleteAll() },
                modifier = Modifier.fillMaxWidth().height(ComponentSize.buttonHeight),
                shape = Ui.control,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text("Delete all data", style = MaterialTheme.typography.labelLarge)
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

    if (showJournalTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = journalReminderMinutes / 60,
            initialMinute = journalReminderMinutes % 60,
        )
        AlertDialog(
            onDismissRequest = { showJournalTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setJournalReminderTime(timeState.hour, timeState.minute)
                    showJournalTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showJournalTimePicker = false }) { Text("Cancel") }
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
            isDanger = true,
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
        onBackupNow = { HapticUtils.success(context); Sfx.play(SoundEvent.CREATED); viewModel.backupNow() },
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
            HapticUtils.success(context); Sfx.play(SoundEvent.CREATED)
            Toast.makeText(context, "Data restored", Toast.LENGTH_SHORT).show()
        },
    )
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
            .clip(Ui.field)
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

/** A titled group of settings: a small label with its card directly beneath. */
@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Spacing.xs),
        )
        val shape = Ui.card
        Surface(
            modifier = Modifier.fillMaxWidth().raised(shape),
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = cardBorder(),
        ) {
            Column(modifier = Modifier.padding(vertical = Spacing.xs), content = content)
        }
    }
}

/** Divider between rows, inset to line up with the row text. */
@Composable
private fun Div() {
    MomentumDivider(
        withPadding = false,
        modifier = Modifier.padding(start = Spacing.lg + 40.dp + Spacing.md, end = Spacing.lg),
    )
}

/**
 * One settings row: a tinted icon, a title with an optional value under it, and either a
 * switch or a chevron at the end. Pass [checked] and [onCheckedChange] for a switch row.
 */
@Composable
private fun SettingsRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: androidx.compose.ui.graphics.Color,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    showChevron: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                when {
                    // A switch row toggles from anywhere on the row, not just the switch.
                    checked != null && onCheckedChange != null ->
                        Modifier.toggleable(
                            value = checked, role = Role.Switch,
                            onValueChange = { Sfx.play(SoundEvent.TOGGLE); onCheckedChange(it) },
                        )
                    onClick != null -> Modifier.clickable { Sfx.play(SoundEvent.TAP); onClick() }
                    else -> Modifier
                }
            )
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon = icon, color = iconColor, size = 40.dp)
        Spacer(Modifier.width(Spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (checked != null) {
            Spacer(Modifier.width(Spacing.sm))
            // The row handles the tap; the switch only shows the state.
            Switch(checked = checked, onCheckedChange = null, colors = momentumSwitchColors())
        } else if (showChevron) {
            Icon(
                AppIcons.resolve("chevron-right"),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(IconSize.md),
            )
        }
    }
}
