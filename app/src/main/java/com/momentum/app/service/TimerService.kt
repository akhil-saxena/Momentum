package com.momentum.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.momentum.app.MainActivity
import com.momentum.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Foreground service that manages an active goal timer with a persistent notification.
 *
 * The service runs as a foreground service to survive Activity destruction. It displays
 * an ongoing notification with an updating elapsed-time counter (HH:MM:SS) and a "Stop"
 * action button. Timer state (project ID, start time, running flag) is persisted in
 * [SharedPreferences] so the UI can query it after process recreation.
 *
 * Lifecycle:
 * - Started via [start] with a project ID and start timestamp.
 * - Ticks every second on [Dispatchers.Main], updating the notification.
 * - Stopped via [stop] or the notification "Stop" action.
 * - Cleans up the coroutine scope in [onDestroy].
 *
 * @see start convenience method to launch the service
 * @see stop convenience method to stop the service
 */
class TimerService : Service() {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var tickerJob: Job? = null

    private var startTimeMillis: Long = 0L
    private var projectId: String = ""

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                projectId = intent.getStringExtra(EXTRA_PROJECT_ID) ?: ""
                startTimeMillis = intent.getLongExtra(EXTRA_START_TIME, System.currentTimeMillis())

                // Store active timer info so the ViewModel can read it
                getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                    .putString(KEY_PROJECT_ID, projectId)
                    .putLong(KEY_START_TIME, startTimeMillis)
                    .putBoolean(KEY_IS_RUNNING, true)
                    .apply()

                startForeground(NOTIFICATION_ID, buildNotification(0L))
                startTicker()
            }
            ACTION_STOP -> {
                stopTimer()
            }
        }
        return START_STICKY
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                val elapsed = (System.currentTimeMillis() - startTimeMillis) / 1000
                val manager = getSystemService(NotificationManager::class.java)
                manager.notify(NOTIFICATION_ID, buildNotification(elapsed))
                delay(1000)
            }
        }
    }

    private fun stopTimer() {
        tickerJob?.cancel()

        // Clear persisted state
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_IS_RUNNING, false)
            .apply()

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Momentum Timer",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shows elapsed time while a timer is running"
            setShowBadge(false)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(elapsedSeconds: Long): Notification {
        val hours = elapsedSeconds / 3600
        val minutes = (elapsedSeconds % 3600) / 60
        val seconds = elapsedSeconds % 60
        val timeText = "%02d:%02d:%02d".format(hours, minutes, seconds)

        // Tap notification -> open the goal detail screen
        val tapIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("goal_id", projectId)
        }
        val tapPending = PendingIntent.getActivity(
            this, 0, tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // Stop action
        val stopIntent = Intent(this, TimerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopAction = Notification.Action.Builder(
            null, "Stop", stopPending,
        ).build()

        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Timer running")
            .setContentText(timeText)
            .setContentIntent(tapPending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(stopAction)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.momentum.app.TIMER_START"
        const val ACTION_STOP = "com.momentum.app.TIMER_STOP"
        const val EXTRA_PROJECT_ID = "project_id"
        const val EXTRA_START_TIME = "start_time"

        const val CHANNEL_ID = "momentum_timer"
        const val NOTIFICATION_ID = 2

        const val PREFS_NAME = "momentum_timer"
        const val KEY_PROJECT_ID = "project_id"
        const val KEY_START_TIME = "start_time"
        const val KEY_IS_RUNNING = "is_running"

        /**
         * Starts the timer foreground service for the given project.
         *
         * @param context the context used to start the service
         * @param projectId the ID of the project/goal being timed
         * @param startTimeMillis the epoch timestamp (ms) when the timer started
         */
        fun start(context: Context, projectId: String, startTimeMillis: Long) {
            val intent = Intent(context, TimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PROJECT_ID, projectId)
                putExtra(EXTRA_START_TIME, startTimeMillis)
            }
            context.startForegroundService(intent)
        }

        /**
         * Stops the running timer service.
         *
         * @param context the context used to send the stop intent
         */
        fun stop(context: Context) {
            val intent = Intent(context, TimerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        /**
         * Checks whether a timer is currently running by reading persisted state.
         *
         * @param context the context used to access SharedPreferences
         * @return true if a timer is actively running
         */
        fun isRunning(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getBoolean(KEY_IS_RUNNING, false)
        }

        /**
         * Retrieves the start timestamp of the running timer.
         *
         * @param context the context used to access SharedPreferences
         * @return the epoch timestamp (ms) when the timer was started, or 0 if none
         */
        fun getStartTime(context: Context): Long {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getLong(KEY_START_TIME, 0L)
        }

        /**
         * Retrieves the project ID associated with the running timer.
         *
         * @param context the context used to access SharedPreferences
         * @return the project/goal ID, or an empty string if none
         */
        fun getProjectId(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(KEY_PROJECT_ID, "") ?: ""
        }
    }
}
