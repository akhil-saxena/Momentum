package com.momentum.app.util

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.momentum.app.data.repository.BackupRepository
import com.momentum.app.data.repository.GoogleDriveRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * WorkManager worker that performs automatic daily backups to Google Drive.
 *
 * This Hilt-injected worker is scheduled by [com.momentum.app.MomentumApp] to run
 * once every 24 hours when a network connection is available. It delegates the actual
 * backup operation to [BackupRepository] and retries up to 3 times on failure.
 *
 * @param context the application context provided by WorkManager
 * @param workerParams the worker parameters provided by WorkManager
 * @param backupRepo repository that performs the backup serialization and upload
 * @param driveRepo repository used to check Google Drive initialization status
 */
@HiltWorker
class BackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val backupRepo: BackupRepository,
    private val driveRepo: GoogleDriveRepository,
) : CoroutineWorker(context, workerParams) {

    /**
     * Performs the backup work. Retries if Google Drive is not yet initialized
     * or if an exception occurs (up to 3 attempts).
     *
     * @return [Result.success] on successful backup, [Result.retry] for transient failures,
     *         or [Result.failure] after exhausting retry attempts
     */
    override suspend fun doWork(): Result {
        if (!driveRepo.isInitialized()) return Result.retry()

        return try {
            backupRepo.performBackup()
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
