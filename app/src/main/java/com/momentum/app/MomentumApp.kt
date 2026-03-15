package com.momentum.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.momentum.app.util.BackupWorker
import dagger.hilt.android.HiltAndroidApp
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Application subclass that initializes Hilt and schedules the daily cloud backup.
 *
 * Implements [Configuration.Provider] to supply a custom WorkManager configuration
 * with Hilt-aware worker injection, enabling [BackupWorker] to receive dependencies
 * via constructor injection.
 */
@HiltAndroidApp
class MomentumApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        scheduleDailyBackup()
    }

    /**
     * Enqueues a unique periodic backup worker that runs every 24 hours,
     * requiring an active network connection. Uses [ExistingPeriodicWorkPolicy.KEEP]
     * to avoid rescheduling if the work is already enqueued.
     */
    private fun scheduleDailyBackup() {
        val request = PeriodicWorkRequestBuilder<BackupWorker>(24, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "daily_backup",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
