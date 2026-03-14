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

object NotificationUtils {

    private const val CHANNEL_ID = "momentum_reminders"
    private const val CHANNEL_NAME = "Daily Reminders"
    private const val WORK_TAG = "momentum_daily_reminder"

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

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelAllWorkByTag(WORK_TAG)
    }

    fun getChannelId(): String = CHANNEL_ID
}

class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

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
