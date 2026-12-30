package com.momentum.app.data.repository

import android.content.Context
import com.momentum.app.util.JournalPhotos
import dagger.hilt.android.qualifiers.ApplicationContext
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.util.ExportUtils
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
     * Connects to Drive with the saved account when nothing has done so yet, as when the daily
     * backup starts the app in the background.
     *
     * @return false when no account is connected.
     */
    suspend fun connect(): Boolean {
        if (driveRepo.isInitialized()) return true
        val email = settingsDao.get(KEY_DRIVE_EMAIL)
        if (email.isNullOrEmpty()) return false
        driveRepo.initialize(email)
        return true
    }

    /** When the last backup to Drive finished, as an ISO local date-time. */
    suspend fun lastBackupTime(): String? = settingsDao.get(KEY_LAST_BACKUP)

    /**
     * Exports the entire database to JSON and uploads it to Google Drive.
     *
     * There is one backup per phone, brought up to date each time; see [fileToUpdate].
     * Backups beyond the retention count (7), such as those of earlier versions, are deleted.
     *
     * @return the uploaded backup file name on success.
     */
    suspend fun performBackup(): Result<String> = runCatching { oneAtATime.withLock {
        require(connect()) { "Connect Google Drive first." }
        val zip = java.io.ByteArrayOutputStream()
        ExportUtils.exportZip(database, photosForBackup(), zip)
        val folderId = driveRepo.getOrCreateFolder()
        val fileName = "momentum-backup-${java.time.LocalDate.now()}.zip"
        val existing = fileToUpdate(
            onDrive = driveRepo.listBackups(folderId).map { it.id },
            savedId = settingsDao.get(KEY_BACKUP_FILE),
            hasBackedUpBefore = lastBackupTime() != null,
        )
        val fileId = if (existing != null) {
            driveRepo.updateBackup(existing, fileName, zip.toByteArray(), "application/zip")
            existing
        } else {
            driveRepo.uploadBackup(folderId, fileName, zip.toByteArray(), "application/zip")
        }
        settingsDao.set(SettingsEntity(KEY_BACKUP_FILE, fileId))
        settingsDao.set(SettingsEntity(KEY_LAST_BACKUP, java.time.LocalDateTime.now().toString()))
        driveRepo.rotateBackups(folderId, keepCount = 7)
        fileName
    } }

    // The daily backup and one asked for by hand must not both create the file.
    private val oneAtATime = Mutex()

    /**
     * Lists all backup files stored in the Momentum Drive folder.
     *
     * @return a list of Google Drive file metadata for each backup.
     */
    suspend fun listBackups() = runCatching {
        require(connect()) { "Connect Google Drive first." }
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
        private const val KEY_DRIVE_EMAIL = "drive_email"
        private const val KEY_LAST_BACKUP = "last_backup_time"
        private const val KEY_BACKUP_FILE = "drive_backup_file"

        /**
         * The backup on Drive to bring up to date, or null to start a new one.
         *
         * Only a file this phone made is replaced. A new phone, or an app that has just been
         * emptied, knows of none, so it cannot write over the backup someone is about to restore.
         *
         * @param onDrive ids of the backups on Drive, most recent first.
         * @param savedId the file this phone last wrote.
         * @param hasBackedUpBefore true with no [savedId] when a version that did not keep the
         *   id made the backups; the most recent one is taken over.
         */
        internal fun fileToUpdate(onDrive: List<String>, savedId: String?, hasBackedUpBefore: Boolean): String? =
            if (savedId != null) savedId.takeIf { it in onDrive }
            else onDrive.firstOrNull().takeIf { hasBackedUpBefore }

        /** Setting: "false" leaves photos out of backups. They are included unless it says so. */
        const val KEY_INCLUDE_PHOTOS = "backup_photos"
    }
}
