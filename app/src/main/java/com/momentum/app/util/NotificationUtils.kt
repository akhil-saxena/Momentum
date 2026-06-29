package com.momentum.app.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.work.*
import com.momentum.app.MainActivity
import com.momentum.app.R
import com.momentum.app.data.db.MomentumDatabase
import java.util.concurrent.TimeUnit

/**
 * Manages daily reminder notifications for the Momentum app.
 *
 * Provides methods to create the notification channel, schedule a repeating daily
 * reminder via WorkManager, cancel scheduled reminders, and retrieve the channel ID.
 * The actual notification building and delivery is handled by [ReminderWorker].
 */
object NotificationUtils {

    private const val CHANNEL_ID = "momentum_reminders"
    private const val CHANNEL_NAME = "Daily Reminders"
    private const val WORK_TAG = "momentum_daily_reminder"

    /**
     * Creates the notification channel for daily reminders. Safe to call multiple times;
     * the system ignores the call if the channel already exists.
     *
     * @param context the context used to access [NotificationManager]
     */
    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Reminds you to log progress on your goals"
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    /**
     * Schedules a daily reminder notification at the specified time.
     *
     * Uses WorkManager with a [PeriodicWorkRequest] that repeats every 24 hours.
     * The initial delay is calculated to fire at the next occurrence of [hour]:[minute].
     * If the target time has already passed today, it schedules for tomorrow.
     *
     * @param context the context used to access WorkManager
     * @param hour the hour of day (0-23) for the reminder
     * @param minute the minute of the hour (0-59) for the reminder
     */
    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int) {
        val now = java.util.Calendar.getInstance()
        val target = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, hour)
            set(java.util.Calendar.MINUTE, minute)
            set(java.util.Calendar.SECOND, 0)
        }
        if (target.before(now)) {
            target.add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        val delay = target.timeInMillis - now.timeInMillis

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(WORK_TAG)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_TAG,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    /**
     * Cancels all scheduled daily reminder workers.
     *
     * @param context the context used to access WorkManager
     */
    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelAllWorkByTag(WORK_TAG)
    }

    /** @return the notification channel ID used for daily reminders. */
    fun getChannelId(): String = CHANNEL_ID
}

/**
 * WorkManager worker that builds and posts the daily reminder notification.
 *
 * Queries the database to include the count of active goals in the notification text,
 * providing context to the user about what they should log. Tapping the notification
 * opens [MainActivity].
 *
 * @param context the application context provided by WorkManager
 * @param params the worker parameters provided by WorkManager
 */
class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    /**
     * Builds and displays the daily reminder notification.
     *
     * @return [Result.success] after posting the notification
     */
    override suspend fun doWork(): Result {
        NotificationUtils.createChannel(applicationContext)

        val db = Room.databaseBuilder(
            applicationContext,
            MomentumDatabase::class.java,
            "momentum.db",
        ).build()
        val goalCount = try {
            db.projectDao().getActiveProjectCount()
        } catch (_: Exception) {
            0
        } finally {
            // Close to avoid leaking a DB connection/file handle on every daily fire.
            db.close()
        }

        val contentText = if (goalCount > 0) {
            "Time to log your progress! You have $goalCount goal${if (goalCount != 1) "s" else ""} to work on today."
        } else {
            "Time to log your progress!"
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = android.app.Notification.Builder(applicationContext, NotificationUtils.getChannelId())
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Momentum")
            .setContentText(contentText)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.notify(1, notification)
        return Result.success()
    }
}
