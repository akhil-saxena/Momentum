package com.momentum.app.util

import kotlinx.coroutines.flow.first
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.momentum.app.MainActivity
import com.momentum.app.R
import com.momentum.app.data.dao.ProjectDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Manages daily reminder notifications for the Momentum app.
 *
 * Provides methods to create the notification channel, schedule a repeating daily
 * reminder via WorkManager, cancel scheduled reminders, and retrieve the channel ID.
 * The actual notification building and delivery is handled by [ReminderWorker].
 */
object NotificationUtils {

    private const val WORK_TAG = "momentum_daily_reminder"

    /** Registers the app's notification categories; see [NotificationChannels]. */
    fun createChannel(context: Context) = NotificationChannels.register(context)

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
            set(java.util.Calendar.MILLISECOND, 0)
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

    /** @return the notification channel ID used for the daily summary. */
    fun getChannelId(): String = NotificationChannels.DAILY_SUMMARY
}

/**
 * WorkManager worker that builds and posts the daily reminder notification.
 *
 * Queries the database to include the count of active goals in the notification text,
 * providing context to the user about what they should log. Tapping the notification
 * opens [MainActivity].
 *
 * The [ProjectDao] is Hilt-injected rather than obtained from a locally-built Room instance:
 * a private `Room.databaseBuilder(...)` here carried no migrations, so after any schema bump
 * the reminder would fail to open the database and always report zero goals.
 *
 * @param context the application context provided by WorkManager
 * @param params the worker parameters provided by WorkManager
 * @param projectDao DAO used to count the user's active goals
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val projectDao: ProjectDao,
    private val taskDao: com.momentum.app.data.dao.TaskDao,
    private val habitDao: com.momentum.app.data.dao.HabitDao,
) : CoroutineWorker(context, params) {

    /**
     * Builds and displays the daily reminder notification.
     *
     * @return [Result.success] after posting the notification
     */
    override suspend fun doWork(): Result {
        NotificationUtils.createChannel(applicationContext)

        // What is still open today, so the reminder says something specific.
        val today = java.time.LocalDate.now()
        val tasksLeft = runCatching {
            taskDao.getActiveTasks().first().count { it.dueDate != null && it.dueDate <= today.toString() }
        }.getOrDefault(0)
        val habitsLeft = runCatching {
            habitDao.getAll().count { habit ->
                val start = runCatching { java.time.LocalDate.parse(habit.startDate) }.getOrDefault(today)
                habit.archivedAt == null &&
                    com.momentum.app.engine.HabitEngine.isScheduled(habit.days, start, today) &&
                    (habitDao.getLog(habit.id, today.toString())?.count ?: 0) < habit.targetCount
            }
        }.getOrDefault(0)
        val goalCount = runCatching { projectDao.getActiveProjectCount() }.getOrDefault(0)

        fun plural(n: Int, word: String) = "$n $word${if (n == 1) "" else "s"}"
        val open = listOfNotNull(
            plural(tasksLeft, "task").takeIf { tasksLeft > 0 },
            plural(habitsLeft, "habit").takeIf { habitsLeft > 0 },
        )
        val title = if (open.isEmpty()) "All clear for today" else "${open.joinToString(" and ")} left today"
        val contentText = when {
            open.isNotEmpty() && goalCount > 0 -> "And ${plural(goalCount, "goal")} to log progress on. A few minutes is enough."
            open.isNotEmpty() -> "A few minutes now keeps the day on track."
            goalCount > 0 -> "Tasks and habits are done. Log today's progress on your ${if (goalCount == 1) "goal" else "goals"}."
            else -> "Nothing waiting. Enjoy the rest of your day."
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
            .setSmallIcon(R.drawable.ic_stat_momentum)
            .setColor(applicationContext.getColor(R.color.notification_accent))
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(android.app.Notification.BigTextStyle().bigText(contentText))
            .setCategory(android.app.Notification.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.notify(1, notification)
        return Result.success()
    }
}
