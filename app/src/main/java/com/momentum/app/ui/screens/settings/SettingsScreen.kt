package com.momentum.app.ui.screens.settings

import com.momentum.app.ui.components.ActionSheet
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.ui.components.Choice
import com.momentum.app.ui.components.ChoiceSheet
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.util.Haptics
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
import com.momentum.app.ui.components.MomentumDivider
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.theme.raised
import com.momentum.app.ui.theme.momentumSwitchColors
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.SoundPack
import com.momentum.app.ui.sound.blurb
import com.momentum.app.util.Analytics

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
    onNavigateToDock: () -> Unit = {},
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
            Toast.makeText(toastContext, "Allow notifications for Momentum to get reminders", Toast.LENGTH_LONG).show()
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
    val themeChoices = buildList {
        add(Choice("system", "System", "Follows your phone"))
        add(Choice("light", "Light"))
        add(Choice("dark", "Dark"))
        if (midnightUnlocked) add(Choice("midnight", "Midnight", "True black, for OLED screens"))
    }
    var showTimePicker by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showWeekSheet by remember { mutableStateOf(false) }
    var showSoundSheet by remember { mutableStateOf(false) }
    var showHapticSheet by remember { mutableStateOf(false) }
    var showLeadSheet by remember { mutableStateOf(false) }
    var showLegalSheet by remember { mutableStateOf(false) }
    var showMidnightUnlocked by remember { mutableStateOf(false) }
    val hapticLevel by viewModel.hapticLevel.collectAsStateWithLifecycle()
    val backupPhotos by viewModel.backupPhotos.collectAsStateWithLifecycle()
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
            Toast.makeText(context, "Allow notifications for Momentum to get reminders", Toast.LENGTH_LONG).show()
        }
    }

    // Local JSON import launcher
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importJsonBackup(context, uri)
            Haptics.done(); Sfx.play(SoundEvent.CREATED)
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
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            // ── Appearance ───────────────────────────────────────
            // Each choice is one line with its current value; tapping it opens the options.
            SettingsSection("Appearance") {
                SettingsRow(
                    title = "Theme", icon = AppIcons.resolve("palette"), iconColor = Hue.Grape,
                    value = themeChoices.firstOrNull { it.value == themeMode }?.label,
                    onClick = { showThemeSheet = true },
                )
                Div()
                SettingsRow(
                    title = "Week starts on", icon = AppIcons.resolve("calendar"), iconColor = Hue.Grape,
                    value = if (weekStart == WeekStart.MONDAY) "Monday" else "Sunday",
                    onClick = { showWeekSheet = true },
                )
                Div()
                SettingsRow(
                    title = "Arrange the bar", icon = AppIcons.resolve("grid"), iconColor = Hue.Grape,
                    onClick = onNavigateToDock,
                    showChevron = true,
                )
            }

            // ── Sound and touch ──────────────────────────────────
            SettingsSection("Sound and touch") {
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
                    onCheckedChange = { viewModel.setSoundEnabled(it) },
                )
                if (soundEnabled) {
                    Div()
                    SettingsRow(
                        title = "Sound style", icon = AppIcons.resolve("music"), iconColor = Hue.Berry,
                        value = soundPack.label,
                        onClick = { showSoundSheet = true },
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
                Div()
                SettingsRow(
                    title = "Touch feedback", icon = AppIcons.resolve("vibration"), iconColor = Hue.Berry,
                    value = hapticLevel.label,
                    onClick = { showHapticSheet = true },
                )
            }

            // ── Reminders ─────────────────────────────────────────
            SettingsSection("Reminders") {
                SettingsRow(
                    title = "Daily summary", icon = AppIcons.resolve("bell"), iconColor = Hue.Sun,
                    subtitle = if (notificationsEnabled) "On" else "Off",
                    checked = notificationsEnabled,
                    onCheckedChange = { enabled ->
                        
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
                        title = "Summary time", icon = AppIcons.resolve("clock"), iconColor = Hue.Sun,
                        subtitle = formatTime(reminderHour, reminderMinute),
                        onClick = { showTimePicker = true },
                        showChevron = true,
                    )
                }
                Div()
                SettingsRow(
                    title = "Task reminders", icon = AppIcons.resolve("alarm"), iconColor = Hue.Sun,
                    subtitle = if (taskAlertsEnabled) "On" else "Off",
                    checked = taskAlertsEnabled,
                    onCheckedChange = { viewModel.setTaskAlertsEnabled(it) },
                )
                if (taskAlertsEnabled) {
                    Div()
                    SettingsRow(
                        title = "Remind me", icon = AppIcons.resolve("clock"), iconColor = Hue.Sun,
                        value = formatLeadTime(taskAlertLeadMinutes) + " before",
                        onClick = { showLeadSheet = true },
                    )
                }
                Div()
                SettingsRow(
                    title = "Journal reminder", icon = AppIcons.resolve("journal"), iconColor = Hue.Journal,
                    subtitle = if (journalReminder) "On days with no entry yet" else "Off",
                    checked = journalReminder,
                    onCheckedChange = { enabled ->
                        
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
                        title = "Journal reminder time", icon = AppIcons.resolve("clock"), iconColor = Hue.Journal,
                        subtitle = formatTime(journalReminderMinutes / 60, journalReminderMinutes % 60),
                        onClick = { showJournalTimePicker = true },
                        showChevron = true,
                    )
                }
                Div()
                SettingsRow(
                    title = "Notification types", icon = AppIcons.resolve("bell"), iconColor = Hue.Sun,
                    subtitle = "Choose which ones you get",
                    onClick = { com.momentum.app.util.NotificationChannels.openSystemSettings(context) },
                    showChevron = true,
                )
            }

            // ── Your data ─────────────────────────────────────────
            SettingsSection("Your data") {
                val lockAvailable = remember { JournalLock.isAvailable(context) }
                SettingsRow(
                    title = "Lock journal", icon = AppIcons.resolve("lock"), iconColor = Hue.Journal,
                    subtitle = when {
                        !lockAvailable && journalLock -> "Not working: this phone has no screen lock"
                        !lockAvailable -> "Set a screen lock on this phone first"
                        journalLock -> "Opens with fingerprint or screen lock"
                        else -> "Off"
                    },
                    checked = journalLock,
                    onCheckedChange = { on ->
                        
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
                Div()
                SettingsRow(
                    title = "Backup and export", icon = AppIcons.resolve("cloud"), iconColor = Hue.Sky,
                    subtitle = driveEmail?.let { "Google Drive \u00B7 daily at ${formatTime(syncHour, syncMinute)}" }
                        ?: "Google Drive, a file, or an export",
                    onClick = { showDriveSheet = true },
                    showChevron = true,
                )
                Div()
                SettingsRow(
                    title = "Delete all data", icon = AppIcons.resolve("trash-2"), iconColor = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { viewModel.requestDeleteAll() },
                )
            }

            // ── About ─────────────────────────────────────────────
            SettingsSection("About") {
                SettingsRow(
                    title = "Rate Momentum", icon = AppIcons.resolve("star"), iconColor = Hue.Teal,
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}"))
                        )
                    },
                    showChevron = true,
                )
                Div()
                SettingsRow(
                    title = "Send feedback", icon = AppIcons.resolve("mail"), iconColor = Hue.Teal,
                    onClick = {
                        // Straight to a new email in the user's mail app, with the version filled in.
                        val email = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:")
                            putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_EMAIL))
                            putExtra(Intent.EXTRA_SUBJECT, "Momentum feedback (v${com.momentum.app.BuildConfig.VERSION_NAME})")
                        }
                        runCatching { context.startActivity(email) }.onFailure {
                            Toast.makeText(context, "No email app found. Write to $FEEDBACK_EMAIL", Toast.LENGTH_LONG).show()
                        }
                    },
                    showChevron = true,
                )
                Div()
                SettingsRow(
                    title = "Terms and privacy", icon = AppIcons.resolve("shield"), iconColor = Hue.Teal,
                    onClick = { showLegalSheet = true },
                    showChevron = true,
                )
            }

            // The version closes the page. Three quick taps on it unlock the Midnight theme.
            Text(
                "Momentum ${com.momentum.app.BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                    ) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapTime < 500) tapCount++ else tapCount = 1
                        lastTapTime = now
                        if (tapCount >= 3 && !midnightUnlocked) {
                            Haptics.done(); Sfx.play(SoundEvent.CREATED)
                            viewModel.unlockMidnight()
                            showMidnightUnlocked = true
                        }
                    }
                    .padding(vertical = Spacing.sm),
            )
        }
    }

    // A locked journal is not handed out without its owner.
    val exportJournal: (Boolean) -> Unit = { pdf ->
        if (journalLock && JournalLock.isAvailable(context)) {
            JournalLock.authenticate(context, "Export journal") { ok -> if (ok) viewModel.exportJournal(context, pdf) }
        } else viewModel.exportJournal(context, pdf)
    }
    ActionSheet(
        visible = showLegalSheet,
        title = "Terms and privacy",
        onDismiss = { showLegalSheet = false },
        actions = listOf(
            SheetAction("Privacy policy", AppIcons.resolve("shield"), onClick = onNavigateToPrivacy),
            SheetAction("Terms of service", AppIcons.resolve("file-text"), onClick = onNavigateToTerms),
        ),
    )

    // ── Choices ───────────────────────────────────────────────────────
    ChoiceSheet(
        visible = showThemeSheet, title = "Theme", options = themeChoices, selected = themeMode,
        onSelect = { viewModel.setThemeMode(it) }, onDismiss = { showThemeSheet = false },
    )
    ChoiceSheet(
        visible = showWeekSheet, title = "Week starts on",
        options = listOf(Choice(WeekStart.SUNDAY, "Sunday"), Choice(WeekStart.MONDAY, "Monday")),
        selected = weekStart,
        onSelect = { viewModel.setWeekStart(it) }, onDismiss = { showWeekSheet = false },
    )
    ChoiceSheet(
        visible = showSoundSheet, title = "Sound style",
        hint = "Tap one to hear it",
        options = SoundPack.entries.map { Choice(it, it.label, it.blurb) },
        selected = soundPack,
        // Play a short run of the pack's sounds, so the choice is heard rather than guessed.
        onSelect = { viewModel.setSoundPack(it); viewModel.previewSounds() },
        onDismiss = { showSoundSheet = false },
        closeOnSelect = false,
    )
    ChoiceSheet(
        visible = showHapticSheet, title = "Touch feedback",
        hint = "Felt only when something is done, picked up or deleted, and never while the phone is on silent. Tap one to feel it.",
        options = Haptics.Level.entries.map { Choice(it, it.label) },
        selected = hapticLevel,
        onSelect = { viewModel.setHapticLevel(it) },
        onDismiss = { showHapticSheet = false },
        closeOnSelect = false,
    )
    ChoiceSheet(
        visible = showLeadSheet, title = "Remind me before a task is due",
        options = listOf(5, 30, 60, 360).map { Choice(it, formatLeadTime(it) + " before") },
        selected = taskAlertLeadMinutes,
        onSelect = { viewModel.setTaskAlertLeadMinutes(it) }, onDismiss = { showLeadSheet = false },
    )
    if (showMidnightUnlocked) {
        MomentumDialog(
            title = "Midnight theme unlocked",
            text = "You found it. Midnight is a true-black theme that suits OLED screens, now listed under Theme.",
            confirmText = "Use it now",
            dismissText = "Later",
            onConfirm = { viewModel.setThemeMode("midnight"); showMidnightUnlocked = false },
            onDismiss = { showMidnightUnlocked = false },
        )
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
            text = "This deletes everything in Momentum on this phone: goals, tasks, habits, notes, the journal and your settings. It cannot be undone.",
            confirmText = "Continue",
            dismissText = "Cancel",
            onConfirm = { viewModel.confirmDeleteStep1() },
            onDismiss = { viewModel.cancelDelete() },
            isDanger = true,
        )
    }
    if (deleteStep == 2) {
        MomentumDialog(
            title = "Delete everything?",
            text = "There is no undo for this. Only a backup can bring it back.",
            confirmText = "Delete everything",
            dismissText = "Cancel",
            onConfirm = { viewModel.executeDeleteAll() },
            onDismiss = { viewModel.cancelDelete() },
            isDanger = true,
        )
    }

    // ── Google Drive sheet ────────────────────────────────────────────
    val backupMessage by viewModel.backupMessage.collectAsStateWithLifecycle()

    // Drive access is missing: Google's own screen asks for it, then the backup carries on.
    val drivePermissionScreen by viewModel.drivePermissionScreen.collectAsStateWithLifecycle()
    val drivePermissionLauncher = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) viewModel.backupNow(askForPermission = false)
    }
    LaunchedEffect(drivePermissionScreen) {
        drivePermissionScreen?.let {
            viewModel.onDrivePermissionScreenOpened()
            drivePermissionLauncher.launch(it)
        }
    }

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
        onBackupNow = { Haptics.done(); Sfx.play(SoundEvent.CREATED); viewModel.backupNow() },
        onSyncTimeChanged = { h, m -> viewModel.setSyncTime(h, m) },
        includePhotos = backupPhotos,
        onIncludePhotosChange = { viewModel.setBackupPhotos(it) },
        onSaveFile = {
            viewModel.exportJsonBackup(context) { intent ->
                context.startActivity(android.content.Intent.createChooser(intent, "Save backup"))
            }
        },
        onExport = { kind ->
            when (kind) {
                ExportKind.JOURNAL_PDF -> exportJournal(true)
                ExportKind.JOURNAL_TEXT -> exportJournal(false)
                ExportKind.GOALS_CSV -> viewModel.exportCsv(context) { intent ->
                    context.startActivity(android.content.Intent.createChooser(intent, "Export goal progress"))
                }
            }
        },
        onRestoreFile = {
            // A zip from this version, or a JSON backup from an earlier one.
            importLauncher.launch(
                arrayOf("application/zip", "application/x-zip-compressed", "application/json", "application/octet-stream"),
            )
        },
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
            Haptics.done(); Sfx.play(SoundEvent.CREATED)
            Toast.makeText(context, "Backup restored", Toast.LENGTH_SHORT).show()
        },
    )
}



/** Where feedback goes; the same address the privacy policy gives. */
internal const val FEEDBACK_EMAIL = "akhilssaxena@gmail.com"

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
    /** The current choice, shown at the end of the row; the row then opens its options. */
    value: String? = null,
    titleColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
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
            .padding(horizontal = Spacing.lg, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon = icon, color = iconColor, size = 40.dp)
        Spacer(Modifier.width(Spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = titleColor)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (checked != null) {
            Spacer(Modifier.width(Spacing.sm))
            // The row handles the tap; the switch only shows the state.
            Switch(checked = checked, onCheckedChange = null, colors = momentumSwitchColors())
        } else if (value != null) {
            Spacer(Modifier.width(Spacing.sm))
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(Spacing.xs))
            Icon(
                AppIcons.resolve("chevron-right"),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(IconSize.sm),
            )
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
