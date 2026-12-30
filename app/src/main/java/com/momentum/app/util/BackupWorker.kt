package com.momentum.app.util

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.momentum.app.data.repository.BackupRepository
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
 */
@HiltWorker
class BackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val backupRepo: BackupRepository,
) : CoroutineWorker(context, workerParams) {

    /**
     * Performs the backup work, retrying up to 3 times if it fails. Does nothing when no Drive
     * account is connected, and does not retry when only the person can fix it, by allowing
     * access to Drive.
     *
     * [BackupRepository.performBackup] wraps its work in `runCatching`, so it returns a failed
     * [kotlin.Result] instead of throwing. Only inspecting exceptions here meant every failed
     * upload was reported as a success and never retried.
     *
     * @return [Result.success] on successful backup, [Result.retry] for transient failures,
     *         or [Result.failure] after exhausting retry attempts
     */
    override suspend fun doWork(): Result {
        if (!backupRepo.connect()) return Result.success()

        val outcome = try {
            backupRepo.performBackup()
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }

        return when {
            outcome.isSuccess -> Result.success()
            DriveErrors.needsPermission(outcome.exceptionOrNull()) -> Result.failure()
            runAttemptCount < MAX_ATTEMPTS -> Result.retry()
            else -> Result.failure()
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 3
    }
}
