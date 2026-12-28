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
     * or if the backup fails (up to 3 attempts).
     *
     * [BackupRepository.performBackup] wraps its work in `runCatching`, so it returns a failed
     * [kotlin.Result] instead of throwing. Only inspecting exceptions here meant every failed
     * upload was reported as a success and never retried.
     *
     * @return [Result.success] on successful backup, [Result.retry] for transient failures,
     *         or [Result.failure] after exhausting retry attempts
     */
    override suspend fun doWork(): Result {
        if (!driveRepo.isInitialized()) return Result.retry()

        val outcome = try {
            backupRepo.performBackup()
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }

        return when {
            outcome.isSuccess -> Result.success()
            runAttemptCount < MAX_ATTEMPTS -> Result.retry()
            else -> Result.failure()
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 3
    }
}
