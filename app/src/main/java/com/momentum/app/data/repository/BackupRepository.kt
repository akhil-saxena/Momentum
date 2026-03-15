package com.momentum.app.data.repository

import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.util.ExportUtils
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository coordinating full-database backup and restore via Google Drive.
 *
 * Uses [ExportUtils] to serialize/deserialize the database as JSON and
 * [GoogleDriveRepository] to upload, list, download, and rotate backup files.
 */
@Singleton
class BackupRepository @Inject constructor(
    private val database: MomentumDatabase,
    private val driveRepo: GoogleDriveRepository,
) {
    /**
     * Exports the entire database to JSON and uploads it to Google Drive.
     * Old backups beyond the retention count (7) are automatically deleted.
     *
     * @return the uploaded backup file name on success.
     */
    suspend fun performBackup(): Result<String> = runCatching {
        require(driveRepo.isInitialized()) { "Google Drive not connected. Please sign in first." }
        val json = ExportUtils.exportJson(database)
        val folderId = driveRepo.getOrCreateFolder()
        val fileName = "momentum-backup-${java.time.LocalDate.now()}.json"
        driveRepo.uploadBackup(folderId, fileName, json)
        driveRepo.rotateBackups(folderId, keepCount = 7)
        fileName
    }

    /**
     * Lists all backup files stored in the Momentum Drive folder.
     *
     * @return a list of Google Drive file metadata for each backup.
     */
    suspend fun listBackups() = runCatching {
        val folderId = driveRepo.getOrCreateFolder()
        driveRepo.listBackups(folderId)
    }

    /**
     * Downloads a backup file from Google Drive and imports it into the local database.
     * This replaces all existing data.
     *
     * @param fileId the Google Drive file ID of the backup to restore.
     */
    suspend fun restoreFromBackup(fileId: String): Result<Unit> = runCatching {
        val json = driveRepo.downloadBackup(fileId)
        ExportUtils.importJson(database, json)
    }
}
