package com.momentum.app.ui.screens.settings

import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.theme.WeekStart
import com.momentum.app.util.Haptics
import com.momentum.app.util.JournalLock
import com.momentum.app.util.JournalReminder
import com.momentum.app.ui.theme.defaultWeekStart
import android.content.Context
import com.momentum.app.util.DriveErrors
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.data.repository.BackupRepository
import com.momentum.app.data.repository.GoogleDriveRepository
import com.momentum.app.ui.sound.SoundManager
import com.momentum.app.ui.sound.SoundPack
import com.momentum.app.util.Analytics
import com.momentum.app.util.CsvExporter
import com.momentum.app.util.NotificationUtils
import com.momentum.app.util.TaskAlertScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Settings screen.
 * Manages theme mode, notification scheduling, task alert preferences, Google Drive
 * backup/restore integration, and the two-step data deletion flow.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDao: SettingsDao,
    private val database: MomentumDatabase,
    private val driveRepo: GoogleDriveRepository,
    private val backupRepo: BackupRepository,
    val soundManager: SoundManager,
    private val csvExporter: CsvExporter,
    private val taskAlertScheduler: TaskAlertScheduler,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    // Dev stats easter egg
    data class DevStats(
        val totalGoals: Int = 0,
        val activeGoals: Int = 0,
        val archivedGoals: Int = 0,
        val totalTasks: Int = 0,
        val completedTasks: Int = 0,
        val totalLogs: Int = 0,
        val totalAmount: Double = 0.0,
        val firstLogDate: String? = null,
        val daysActive: Int = 0,
        val milestonesCompleted: Int = 0,
        val installDate: String = "",
    )

    private val _devStats = MutableStateFlow<DevStats?>(null)
    val devStats: StateFlow<DevStats?> = _devStats.asStateFlow()

    fun loadDevStats() {
        viewModelScope.launch {
            val projects = database.projectDao().getAllProjects()
            val logs = database.logDao().getAll()
            val tasks = database.taskDao().getAll()
            val milestones = database.milestoneDao().getAll()
            val distinctDays = logs.map { it.date }.distinct().size
            val firstLog = logs.minByOrNull { it.date }?.date
            val installDate = settingsDao.get("onboarding_complete")?.let { "Since launch" } ?: "Unknown"

            _devStats.value = DevStats(
                totalGoals = projects.size,
                activeGoals = projects.count { it.archived == 0 },
                archivedGoals = projects.count { it.archived != 0 },
                totalTasks = tasks.size,
                completedTasks = tasks.count { it.completedAt != null },
                totalLogs = logs.size,
                totalAmount = logs.sumOf { it.amount },
                firstLogDate = firstLog,
                daysActive = distinctDays,
                milestonesCompleted = milestones.count { it.status == "completed" },
                installDate = installDate,
            )
        }
    }

    // Theme state (system / light / dark)
    private val _themeMode = MutableStateFlow("system")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    /** First day of the week: [WeekStart.SUNDAY] or [WeekStart.MONDAY]. */
    private val _weekStart = MutableStateFlow(WeekStart.toSetting(defaultWeekStart()))
    val weekStart: StateFlow<String> = _weekStart.asStateFlow()

    fun setWeekStart(value: String) {
        _weekStart.value = value
        viewModelScope.launch { settingsDao.set(SettingsEntity(WeekStart.KEY, value)) }
    }

    /** Whether the journal asks for the phone's fingerprint or screen lock before opening. */
    private val _journalLock = MutableStateFlow(false)
    val journalLock: StateFlow<Boolean> = _journalLock.asStateFlow()

    fun setJournalLock(on: Boolean) {
        _journalLock.value = on
        viewModelScope.launch { settingsDao.set(SettingsEntity(JournalLock.KEY, on.toString())) }
    }

    // Notification state
    private val _notificationsEnabled = MutableStateFlow(false)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _taskAlertsEnabled = MutableStateFlow(false)
    val taskAlertsEnabled: StateFlow<Boolean> = _taskAlertsEnabled.asStateFlow()

    private val _taskAlertLeadMinutes = MutableStateFlow(30)
    val taskAlertLeadMinutes: StateFlow<Int> = _taskAlertLeadMinutes.asStateFlow()

    private val _reminderHour = MutableStateFlow(20)
    val reminderHour: StateFlow<Int> = _reminderHour.asStateFlow()

    private val _reminderMinute = MutableStateFlow(0)
    val reminderMinute: StateFlow<Int> = _reminderMinute.asStateFlow()

    // Two-step delete state (0 = idle, 1 = first confirm, 2 = final confirm)
    private val _deleteStep = MutableStateFlow(0)
    val deleteStep: StateFlow<Int> = _deleteStep.asStateFlow()

    // Cloud sync time state (default 2:00 AM)
    private val _syncHour = MutableStateFlow(2)
    val syncHour: StateFlow<Int> = _syncHour.asStateFlow()
    private val _syncMinute = MutableStateFlow(0)
    val syncMinute: StateFlow<Int> = _syncMinute.asStateFlow()

    // Sound state
    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _soundPack = MutableStateFlow(SoundPack.SOFT)
    val soundPack: StateFlow<SoundPack> = _soundPack.asStateFlow()

    private val _soundVolume = MutableStateFlow(1f)
    val soundVolume: StateFlow<Float> = _soundVolume.asStateFlow()

    // Midnight theme easter egg
    private val _midnightUnlocked = MutableStateFlow(false)
    val midnightUnlocked: StateFlow<Boolean> = _midnightUnlocked.asStateFlow()

    // Drive backup state
    private val _driveEmail = MutableStateFlow<String?>(null)
    val driveEmail: StateFlow<String?> = _driveEmail.asStateFlow()

    private val _lastBackupTime = MutableStateFlow<String?>(null)
    val lastBackupTime: StateFlow<String?> = _lastBackupTime.asStateFlow()

    private val _isBackingUp = MutableStateFlow(false)
    val isBackingUp: StateFlow<Boolean> = _isBackingUp.asStateFlow()

    init {
        viewModelScope.launch {
            _weekStart.value = WeekStart.toSetting(WeekStart.parse(settingsDao.get(WeekStart.KEY)))
            _journalLock.value = settingsDao.get(JournalLock.KEY) == "true"
            val savedTheme = settingsDao.get("theme_mode")
            _themeMode.value = savedTheme ?: "system"
            _notificationsEnabled.value = settingsDao.get("notifications_enabled") == "true"
            _hapticLevel.value = Haptics.Level.parse(settingsDao.get(Haptics.KEY))
            _backupPhotos.value = settingsDao.get(BackupRepository.KEY_INCLUDE_PHOTOS) != "false"
            _journalReminder.value = settingsDao.get(JournalReminder.KEY_ENABLED) == "true"
            _journalReminderMinutes.value =
                settingsDao.get(JournalReminder.KEY_MINUTES)?.toIntOrNull() ?: JournalReminder.DEFAULT_MINUTES
            _taskAlertsEnabled.value = settingsDao.get("task_alerts_enabled") == "true"
            _taskAlertLeadMinutes.value = settingsDao.get("task_alert_lead_minutes")?.toIntOrNull() ?: 30
            _reminderHour.value = settingsDao.get("reminder_hour")?.toIntOrNull() ?: 20
            _reminderMinute.value = settingsDao.get("reminder_minute")?.toIntOrNull() ?: 0

            // Load saved sync time
            _syncHour.value = settingsDao.get("sync_hour")?.toIntOrNull() ?: 2
            _syncMinute.value = settingsDao.get("sync_minute")?.toIntOrNull() ?: 0

            // Load sound preferences from SoundManager
            _soundEnabled.value = soundManager.isEnabled()
            _soundPack.value = soundManager.getCurrentPack()
            _soundVolume.value = soundManager.getVolume()

            // Load midnight unlock state
            _midnightUnlocked.value = settingsDao.get("midnight_unlocked") == "true"

            // Load saved Drive email and initialize
            val savedEmail = settingsDao.get("drive_email")
            if (!savedEmail.isNullOrEmpty()) {
                _driveEmail.value = savedEmail
                driveRepo.initialize(savedEmail)
            }
            _lastBackupTime.value = settingsDao.get("last_backup_time")
        }
    }

    /** Sets the app theme to "system", "light", or "dark" and persists the choice. */
    fun setThemeMode(mode: String) {
        _themeMode.value = mode
        Analytics.themeChanged(mode)
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("theme_mode", mode))
        }
        // Refresh widgets so they pick up the new theme
        context.sendBroadcast(android.content.Intent("com.momentum.goals.WIDGET_REFRESH")
            .setPackage(context.packageName))
    }

    /** Unlocks the secret Midnight AMOLED theme. */
    fun unlockMidnight() {
        _midnightUnlocked.value = true
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("midnight_unlocked", "true"))
        }
    }

    /** Enables or disables the daily reminder notification and schedules/cancels it. */
    fun setNotificationsEnabled(enabled: Boolean) {
        _notificationsEnabled.value = enabled
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("notifications_enabled", enabled.toString()))
            if (enabled) {
                NotificationUtils.createChannel(context)
                NotificationUtils.scheduleDailyReminder(context, _reminderHour.value, _reminderMinute.value)
            } else {
                NotificationUtils.cancelAll(context)
            }
        }
    }

    /** How strong touch feedback is; [Haptics.Level.OFF] turns it off. */
    private val _backupPhotos = MutableStateFlow(true)

    /** Whether backups carry the journal's and notes' photos. */
    val backupPhotos: StateFlow<Boolean> = _backupPhotos.asStateFlow()

    fun setBackupPhotos(include: Boolean) {
        _backupPhotos.value = include
        viewModelScope.launch { settingsDao.set(SettingsEntity(BackupRepository.KEY_INCLUDE_PHOTOS, include.toString())) }
    }

    private val _hapticLevel = MutableStateFlow(Haptics.Level.NORMAL)
    val hapticLevel: StateFlow<Haptics.Level> = _hapticLevel.asStateFlow()

    fun setHapticLevel(level: Haptics.Level) {
        _hapticLevel.value = level
        Haptics.level = level
        // Let the choice be felt straight away.
        Haptics.preview(level)
        viewModelScope.launch { settingsDao.set(SettingsEntity(Haptics.KEY, level.name)) }
    }

    /** Whether the evening journal reminder is on, and its time as minutes after midnight. */
    private val _journalReminder = MutableStateFlow(false)
    val journalReminder: StateFlow<Boolean> = _journalReminder.asStateFlow()
    private val _journalReminderMinutes = MutableStateFlow(JournalReminder.DEFAULT_MINUTES)
    val journalReminderMinutes: StateFlow<Int> = _journalReminderMinutes.asStateFlow()

    fun setJournalReminder(enabled: Boolean) {
        _journalReminder.value = enabled
        viewModelScope.launch {
            settingsDao.set(SettingsEntity(JournalReminder.KEY_ENABLED, enabled.toString()))
            if (enabled) JournalReminder.schedule(context, _journalReminderMinutes.value) else JournalReminder.cancel(context)
        }
    }

    fun setJournalReminderTime(hour: Int, minute: Int) {
        val minutes = hour * 60 + minute
        _journalReminderMinutes.value = minutes
        viewModelScope.launch {
            settingsDao.set(SettingsEntity(JournalReminder.KEY_MINUTES, minutes.toString()))
            if (_journalReminder.value) JournalReminder.schedule(context, minutes)
        }
    }

    /** Enables or disables task due-date alert notifications and (re)schedules accordingly. */
    fun setTaskAlertsEnabled(enabled: Boolean) {
        _taskAlertsEnabled.value = enabled
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("task_alerts_enabled", enabled.toString()))
            if (enabled) {
                taskAlertScheduler.rescheduleAll()
            } else {
                taskAlertScheduler.cancelAll()
            }
        }
    }

    /** Sets how far in advance task alerts fire, and reschedules existing alerts. */
    fun setTaskAlertLeadMinutes(minutes: Int) {
        _taskAlertLeadMinutes.value = minutes
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("task_alert_lead_minutes", minutes.toString()))
            taskAlertScheduler.rescheduleAll()
        }
    }

    /** Updates the daily reminder time and reschedules the notification if enabled. */
    fun setReminderTime(hour: Int, minute: Int) {
        _reminderHour.value = hour
        _reminderMinute.value = minute
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("reminder_hour", hour.toString()))
            settingsDao.set(SettingsEntity("reminder_minute", minute.toString()))
            if (_notificationsEnabled.value) {
                NotificationUtils.scheduleDailyReminder(context, hour, minute)
            }
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        _soundEnabled.value = enabled
        soundManager.setEnabled(enabled)
    }

    private var soundPreview: kotlinx.coroutines.Job? = null

    /**
     * Plays a short run of the current pack: a tap, a switch, then a task and a habit being
     * done, so a style can be judged by ear. Waits a moment first, since a pack that has
     * just been chosen is still loading.
     */
    fun previewSounds() {
        soundPreview?.cancel()
        soundPreview = viewModelScope.launch {
            kotlinx.coroutines.delay(350)
            listOf(SoundEvent.TAP, SoundEvent.TOGGLE, SoundEvent.TASK_COMPLETE, SoundEvent.HABIT_DONE).forEach {
                soundManager.play(it)
                kotlinx.coroutines.delay(380)
            }
        }
    }

    fun setSoundPack(pack: SoundPack) {
        _soundPack.value = pack
        soundManager.setPack(pack)
    }

    fun setSoundVolume(volume: Float) {
        _soundVolume.value = volume
        soundManager.setVolume(volume)
    }

    /** Initiates the two-step delete-all-data flow (step 1 confirmation). */
    fun requestDeleteAll() {
        _deleteStep.value = 1
    }

    fun confirmDeleteStep1() {
        _deleteStep.value = 2
    }

    fun cancelDelete() {
        _deleteStep.value = 0
    }

    private val _deleteComplete = MutableStateFlow(false)
    val deleteComplete: StateFlow<Boolean> = _deleteComplete.asStateFlow()

    /** Permanently deletes all data from the database. */
    fun executeDeleteAll() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            database.clearAllTables()
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                _deleteStep.value = 0
                _deleteComplete.value = true
            }
        }
    }

    /** Updates the daily cloud-sync time and reschedules the backup worker. */
    fun setSyncTime(hour: Int, minute: Int) {
        _syncHour.value = hour
        _syncMinute.value = minute
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("sync_hour", hour.toString()))
            settingsDao.set(SettingsEntity("sync_minute", minute.toString()))
            rescheduleBackupWorker(hour, minute)
        }
    }

    private fun rescheduleBackupWorker(hour: Int, minute: Int) {
        val now = java.time.LocalDateTime.now()
        var target = now.toLocalDate().atTime(hour, minute)
        if (target.isBefore(now)) target = target.plusDays(1)
        val delayMinutes = java.time.Duration.between(now, target).toMinutes()

        val request = androidx.work.PeriodicWorkRequestBuilder<com.momentum.app.util.BackupWorker>(
            24, java.util.concurrent.TimeUnit.HOURS,
        )
            .setInitialDelay(delayMinutes, java.util.concurrent.TimeUnit.MINUTES)
            .setConstraints(
                androidx.work.Constraints.Builder()
                    .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                    .build()
            )
            .build()
        androidx.work.WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "daily_backup",
            androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    // ── Google Drive backup ──────────────────────────────────────────────

    private fun isOnline(): Boolean {
        val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Exposed so the RestorePickerSheet can list and restore backups. */
    fun getBackupRepository(): BackupRepository = backupRepo

    /** Handles Google Sign-In success by storing the email and initializing the Drive repo. */
    fun onSignedIn(email: String) {
        if (!isOnline()) {
            _backupMessage.value = "No connection. Check the internet and try again."
            return
        }
        _driveEmail.value = email
        driveRepo.initialize(email)
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("drive_email", email))
        }
    }

    /** Signs out from Google Drive, clears the stored email, and tears down the Drive client. */
    fun signOut() {
        _driveEmail.value = null
        // Without this the singleton repository stays "initialized" and the periodic
        // BackupWorker keeps uploading to the account the user just disconnected.
        driveRepo.clear()
        _lastBackupTime.value = null
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("drive_email", ""))
        }
    }

    private val _backupMessage = MutableStateFlow<String?>(null)
    val backupMessage: StateFlow<String?> = _backupMessage.asStateFlow()
    fun clearBackupMessage() { _backupMessage.value = null }

    private val _drivePermissionScreen = MutableStateFlow<android.content.Intent?>(null)

    /** Google's screen for allowing Drive access, when a backup needs it opened. */
    val drivePermissionScreen: StateFlow<android.content.Intent?> = _drivePermissionScreen.asStateFlow()
    fun onDrivePermissionScreenOpened() { _drivePermissionScreen.value = null }

    /**
     * Triggers an immediate backup to Google Drive and updates the last-backup timestamp.
     *
     * @param askForPermission open Google's screen if Drive access is missing. False for the
     *   backup that follows that screen, so a second refusal is reported instead of looping.
     */
    fun backupNow(askForPermission: Boolean = true) {
        if (!isOnline()) {
            _backupMessage.value = "No connection. Check the internet and try again."
            return
        }
        viewModelScope.launch {
            _isBackingUp.value = true
            val result = backupRepo.performBackup()
            _isBackingUp.value = false
            if (result.isSuccess) {
                _lastBackupTime.value = backupRepo.lastBackupTime()
                Analytics.backupExported("drive")
                _backupMessage.value = "Backup saved to Google Drive, in Momentum Backups"
            } else {
                val error = result.exceptionOrNull()
                android.util.Log.e("Settings", "Drive backup failed", error)
                _backupMessage.value = DriveErrors.describe(error)
                if (askForPermission) _drivePermissionScreen.value = DriveErrors.permissionScreen(error)
            }
        }
    }

    // ── Export & Share ───────────────────────────────────────────────────

    /** Exports all progress data as CSV and returns a share intent. */
    fun exportCsv(context: Context, onIntent: (android.content.Intent) -> Unit) {
        viewModelScope.launch {
            val intent = csvExporter.exportToCsv(context)
            Analytics.backupExported("csv")
            onIntent(intent)
        }
    }

    /**
     * Writes the whole journal as a PDF (with its photos) or as plain text, and hands the
     * file to the share sheet. Says so if there is nothing to export yet.
     */
    fun exportJournal(context: Context, pdf: Boolean) {
        viewModelScope.launch {
            val entries = database.noteDao().getAllEntries()
            if (entries.isEmpty()) {
                android.widget.Toast.makeText(context, "The journal has no entries yet", android.widget.Toast.LENGTH_SHORT).show()
                return@launch
            }
            val file = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val name = "journal-${java.time.LocalDate.now()}" + if (pdf) ".pdf" else ".txt"
                java.io.File(context.cacheDir, name).also {
                    if (pdf) com.momentum.app.util.JournalExport.writePdf(context, entries, it)
                    else it.writeText(com.momentum.app.util.JournalExport.toText(entries))
                }
            }
            com.momentum.app.util.JournalExport.share(context, file, if (pdf) "application/pdf" else "text/plain")
        }
    }

    /** Exports database as JSON and shares via system share sheet. */
    fun exportJsonBackup(context: Context, onIntent: (android.content.Intent) -> Unit) {
        viewModelScope.launch {
            try {
                val file = java.io.File(context.cacheDir, "momentum_backup_${java.time.LocalDate.now()}.zip")
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    file.outputStream().use { out ->
                        com.momentum.app.util.ExportUtils.exportZip(database, backupRepo.photosForBackup(), out)
                    }
                }
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                Analytics.backupExported("json")
                onIntent(intent)
            } catch (e: Exception) {
                android.util.Log.e("Settings", "Export failed", e)
                _backupMessage.value = "Could not save the backup file: ${e.message ?: e.javaClass.simpleName}"
            }
        }
    }

    /**
     * Imports the database from a JSON backup file URI, replacing all existing data.
     *
     * Reports the outcome through [backupMessage]; previously a failed import was only written
     * to logcat, so from the user's side a bad file looked identical to a successful restore
     * that had wiped nothing.
     */
    fun importJsonBackup(context: Context, uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                } ?: run {
                    _backupMessage.value = "Could not open that file."
                    return@launch
                }
                com.momentum.app.util.ExportUtils.importBackup(
                    database, bytes, com.momentum.app.util.JournalPhotos.folder(context),
                )
                Analytics.backupRestored("json_local")
                _backupMessage.value = "Backup restored."
            } catch (e: com.momentum.app.util.ExportUtils.InvalidBackupException) {
                _backupMessage.value = "Could not restore: ${e.message}"
            } catch (e: Exception) {
                android.util.Log.e("Settings", "Import failed", e)
                _backupMessage.value = "Could not restore: ${e.message ?: e.javaClass.simpleName}"
            }
        }
    }
}
