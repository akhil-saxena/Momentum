package com.momentum.app.data.repository

import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.util.ExportUtils
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepository @Inject constructor(
    private val database: MomentumDatabase,
    private val driveRepo: GoogleDriveRepository,
) {
    suspend fun performBackup(): Result<String> = runCatching {
        require(driveRepo.isInitialized()) { "Google Drive not connected. Please sign in first." }
        val json = ExportUtils.exportJson(database)
        val folderId = driveRepo.getOrCreateFolder()
        val fileName = "momentum-backup-${java.time.LocalDate.now()}.json"
        driveRepo.uploadBackup(folderId, fileName, json)
        driveRepo.rotateBackups(folderId, keepCount = 7)
        fileName
    }

    suspend fun listBackups() = runCatching {
        val folderId = driveRepo.getOrCreateFolder()
        driveRepo.listBackups(folderId)
    }

    suspend fun restoreFromBackup(fileId: String): Result<Unit> = runCatching {
        val json = driveRepo.downloadBackup(fileId)
        ExportUtils.importJson(database, json)
    }
}
