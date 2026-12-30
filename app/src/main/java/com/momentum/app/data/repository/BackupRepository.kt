package com.momentum.app.data.repository

import android.content.Context
import com.momentum.app.util.JournalPhotos
import dagger.hilt.android.qualifiers.ApplicationContext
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
    private val settingsDao: com.momentum.app.data.dao.SettingsDao,
    @ApplicationContext private val context: Context,
) {
    /** The photo folder to put in a backup, or null when the user has left photos out. */
    suspend fun photosForBackup(): java.io.File? =
        if (settingsDao.get(KEY_INCLUDE_PHOTOS) == "false") null else JournalPhotos.folder(context)

    /**
     * Exports the entire database to JSON and uploads it to Google Drive.
     * Old backups beyond the retention count (7) are automatically deleted.
     *
     * @return the uploaded backup file name on success.
     */
    suspend fun performBackup(): Result<String> = runCatching {
        require(driveRepo.isInitialized()) { "Google Drive not connected. Please sign in first." }
        val zip = java.io.ByteArrayOutputStream()
        ExportUtils.exportZip(database, photosForBackup(), zip)
        val folderId = driveRepo.getOrCreateFolder()
        val fileName = "momentum-backup-${java.time.LocalDate.now()}.zip"
        driveRepo.uploadBackup(folderId, fileName, zip.toByteArray(), "application/zip")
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
        // Older backups on Drive are JSON; importBackup reads either kind.
        ExportUtils.importBackup(database, driveRepo.downloadBackup(fileId), JournalPhotos.folder(context))
    }

    companion object {
        /** Setting: "false" leaves photos out of backups. They are included unless it says so. */
        const val KEY_INCLUDE_PHOTOS = "backup_photos"
    }
}
