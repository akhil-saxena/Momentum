package com.momentum.app.data.repository

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.model.LogEntity
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.util.BackupWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for work-log entry management.
 *
 * Handles creation, editing, deletion, and retrieval of log entries. Also triggers
 * automatic Google Drive backups after a configurable number of new logs.
 */
@Singleton
class LogRepository @Inject constructor(
    private val logDao: LogDao,
    private val settingsDao: SettingsDao,
    @ApplicationContext private val context: Context,
) {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    /**
     * Creates a new log entry for a project and triggers an auto-backup check.
     *
     * @param projectId the project this log belongs to.
     * @param date ISO date string for the log date.
     * @param amount the amount of work logged (in the project's unit).
     * @param note optional free-text note.
     * @param metric optional metric label.
     */
    suspend fun addLog(
        projectId: String,
        date: String,
        amount: Double,
        note: String = "",
        metric: String = "",
    ) {
        val now = LocalDate.now().format(dateFmt)
        logDao.upsert(
            LogEntity(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                date = date,
                amount = amount,
                note = note,
                metric = metric,
                createdAt = now,
            )
        )
        checkAutoBackup()
    }

    /**
     * Increment a counter every time a log is added. When it reaches 10,
     * enqueue a one-time Drive backup (if the user has connected Drive).
     */
    private suspend fun checkAutoBackup() {
        val driveEmail = settingsDao.get("drive_email")
        if (driveEmail.isNullOrEmpty()) return

        val count = (settingsDao.get("logs_since_backup")?.toIntOrNull() ?: 0) + 1
        settingsDao.set(SettingsEntity("logs_since_backup", count.toString()))

        if (count >= 10) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                "significant_change_backup",
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<BackupWorker>()
                    .setConstraints(
                        Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build()
                    )
                    .build(),
            )
            settingsDao.set(SettingsEntity("logs_since_backup", "0"))
        }
    }

    /**
     * Updates the amount and note of an existing log entry.
     *
     * @param id the log entry to update.
     * @param amount the corrected amount.
     * @param note the corrected note.
     */
    suspend fun updateLog(id: String, amount: Double, note: String) {
        val now = LocalDate.now().format(dateFmt)
        logDao.updateLog(id, amount, note, now)
    }

    /** Deletes a log entry by ID. */
    suspend fun deleteLog(id: String) = logDao.delete(id)

    /**
     * Re-inserts a previously deleted log entry (used for undo support).
     *
     * @param log the log entity to restore.
     */
    suspend fun reInsertLog(log: LogEntity) {
        logDao.upsert(log)
    }

    /**
     * Returns a page of log entries for a project.
     *
     * @param projectId the project to query.
     * @param page zero-based page index.
     * @param pageSize number of entries per page (default 20).
     */
    suspend fun getLogsPaginated(
        projectId: String,
        page: Int,
        pageSize: Int = 20,
    ): List<LogEntity> = logDao.getLogsPaginated(projectId, pageSize, page * pageSize)

    /**
     * Returns all log entries for a project on a specific date.
     *
     * @param projectId the project to query.
     * @param date ISO date string (yyyy-MM-dd).
     */
    suspend fun getLogsForDate(projectId: String, date: String): List<LogEntity> =
        logDao.getLogsForDate(projectId, date)

    /**
     * Bulk-inserts multiple log entries (used during CSV import).
     *
     * @param entries the log entries to insert.
     */
    suspend fun batchAddLogs(entries: List<LogEntity>) = logDao.insertAll(entries)

    /**
     * Returns the total number of log entries for a project.
     *
     * @param projectId the project to query.
     */
    suspend fun getLogCount(projectId: String): Int = logDao.getLogCount(projectId)
}
