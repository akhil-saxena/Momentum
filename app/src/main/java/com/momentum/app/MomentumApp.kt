package com.momentum.app

import com.momentum.app.ui.sound.Sfx
import kotlinx.coroutines.launch
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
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
    @Inject lateinit var soundManager: com.momentum.app.ui.sound.SoundManager
    @Inject lateinit var habitReminders: com.momentum.app.util.HabitReminderScheduler

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        Sfx.install(soundManager)
        // Touch feedback starts at the default strength and takes the saved one as soon as
        // the settings have been read; nothing can be tapped in between.
        com.momentum.app.util.Haptics.install(this, com.momentum.app.util.Haptics.Level.NORMAL)
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            runCatching {
                val saved = com.momentum.app.di.DatabaseEntryPoint.get(this@MomentumApp).database().settingsDao()
                    .get(com.momentum.app.util.Haptics.KEY)
                com.momentum.app.util.Haptics.level = com.momentum.app.util.Haptics.Level.parse(saved)
            }
        }
        com.momentum.app.util.NotificationChannels.register(this)
        scheduleDailyBackup()
        registerWidgetThemeListener()
        // Queue habit reminders again from the database: cheap, and it repairs anything a
        // restored backup or a cleared work queue left out.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            runCatching { habitReminders.rescheduleAll() }
        }
    }

    /** Listens for system configuration changes (including dark mode) and refreshes all widgets. */
    private fun registerWidgetThemeListener() {
        registerComponentCallbacks(object : android.content.ComponentCallbacks2 {
            override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
                refreshAllWidgets()
            }
            override fun onLowMemory() {}
            override fun onTrimMemory(level: Int) {}
        })
    }

    private fun refreshAllWidgets() {
        val manager = AppWidgetManager.getInstance(this)
        listOf(
            com.momentum.app.widget.GoalDetailsWidget::class.java,
            com.momentum.app.widget.TasksWidget::class.java,
            com.momentum.app.widget.HabitsWidget::class.java,
            com.momentum.app.widget.LogProgressWidget::class.java,
        ).forEach { widgetClass ->
            val ids = manager.getAppWidgetIds(ComponentName(this, widgetClass))
            if (ids.isNotEmpty()) {
                sendBroadcast(
                    Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                        .setComponent(ComponentName(this, widgetClass))
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                )
            }
        }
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
