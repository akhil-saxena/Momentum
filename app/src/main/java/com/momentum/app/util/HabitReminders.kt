package com.momentum.app.util

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.momentum.app.MainActivity
import com.momentum.app.R
import com.momentum.app.data.dao.HabitDao
import com.momentum.app.data.model.HabitEntity
import com.momentum.app.data.model.HabitLogEntity
import com.momentum.app.engine.HabitEngine
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "habit_reminder"
private const val KEY_HABIT_ID = "habit_id"
private const val SNOOZE_MINUTES = 60L
private fun workName(habitId: String) = "habit_reminder_$habitId"
private fun notificationId(habitId: String) = ("habit_" + habitId).hashCode()

/**
 * Schedules each habit's reminder with WorkManager.
 *
 * A habit with a reminder time has exactly one piece of pending work: its next reminder, on its
 * next scheduled day. When that fires, [HabitReminderWorker] queues the one after. WorkManager
 * keeps pending work across reboots, and [rescheduleAll] at app start repairs anything lost
 * (a restored backup, a changed time zone).
 */
@Singleton
class HabitReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val habitDao: HabitDao,
) {
    /** Queues the habit's next reminder, or cancels it if the habit should not have one. */
    fun schedule(habit: HabitEntity) {
        val time = habit.reminderTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
        val start = runCatching { LocalDate.parse(habit.startDate) }.getOrNull()
        val now = LocalDateTime.now()
        val next = if (time != null && start != null && habit.archivedAt == null) {
            HabitEngine.nextReminder(habit.days, start, time, now)
        } else null
        if (next == null) {
            cancel(habit.id)
            return
        }
        val request = OneTimeWorkRequestBuilder<HabitReminderWorker>()
            .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_HABIT_ID to habit.id))
            .addTag(TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(workName(habit.id), ExistingWorkPolicy.REPLACE, request)
    }

    /** Shows the habit's reminder once more, [minutes] from now, without touching its schedule. */
    fun snooze(habitId: String, minutes: Long = SNOOZE_MINUTES) {
        val request = OneTimeWorkRequestBuilder<HabitReminderWorker>()
            .setInitialDelay(minutes, TimeUnit.MINUTES)
            .setInputData(workDataOf(KEY_HABIT_ID to habitId))
            .addTag(TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("habit_snooze_$habitId", ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(habitId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(habitId))
        WorkManager.getInstance(context).cancelUniqueWork("habit_snooze_$habitId")
    }

    /** Drops every pending reminder and queues them again from the database. */
    suspend fun rescheduleAll() {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG)
        habitDao.getAll().forEach { schedule(it) }
    }
}

/**
 * Shows a habit's reminder, then queues the next one. Nothing is shown if the habit is already
 * done for the day, or has been archived, deleted or had its reminder removed since.
 */
@HiltWorker
class HabitReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val habitDao: HabitDao,
    private val scheduler: HabitReminderScheduler,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val habitId = inputData.getString(KEY_HABIT_ID) ?: return Result.success()
        val habit = habitDao.getById(habitId) ?: return Result.success()
        if (habit.archivedAt != null || habit.reminderTime == null) return Result.success()

        val today = LocalDate.now()
        val start = runCatching { LocalDate.parse(habit.startDate) }.getOrDefault(today)
        val count = habitDao.getLog(habitId, today.toString())?.count ?: 0
        if (HabitEngine.isScheduled(habit.days, start, today) && count < habit.targetCount) {
            HabitNotifications.remind(applicationContext, habit, count, HabitNotifications.streak(habit, habitDao))
        }
        // Last step on purpose: this replaces the work that is running now with the next one.
        scheduler.schedule(habit)
        return Result.success()
    }
}

/** Builds and shows the notifications for a habit: the reminder, and the note that it is done. */
object HabitNotifications {
    const val ACTION_DONE = "com.momentum.goals.HABIT_DONE"
    const val ACTION_SNOOZE = "com.momentum.goals.HABIT_SNOOZE"

    /** The habit's current streak, as shown in its notifications. */
    suspend fun streak(habit: HabitEntity, habitDao: HabitDao): Int {
        val today = LocalDate.now()
        val start = runCatching { LocalDate.parse(habit.startDate) }.getOrDefault(today)
        val done = habitDao.getLogsFor(habit.id)
            .filter { it.count >= habit.targetCount }
            .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
            .toSet()
        return HabitEngine.stats(habit.days, start, done, today).currentStreak
    }

    private fun base(context: Context, habit: HabitEntity): Notification.Builder {
        NotificationChannels.register(context)
        val color = NotificationArt.parseColor(habit.color, context.getColor(R.color.notification_accent))
        val open = PendingIntent.getActivity(
            context, notificationId(habit.id),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("habit_id", habit.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(context, NotificationChannels.HABIT_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_momentum)
            .setColor(color)
            .setLargeIcon(NotificationArt.badge(context, com.momentum.app.widget.WidgetIcons.resFor(habit.icon), color))
            .setContentTitle(habit.name)
            .setSubText("Habit")
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
    }

    private fun action(context: Context, habit: HabitEntity, action: String, label: String): Notification.Action {
        val intent = Intent(context, NotificationActionReceiver::class.java)
            .setAction(action)
            .putExtra(KEY_HABIT_ID, habit.id)
        val pending = PendingIntent.getBroadcast(
            context, (action + habit.id).hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Action.Builder(null, label, pending).build()
    }

    /** The reminder itself: what is left to do, the streak at stake, and two quick answers. */
    fun remind(context: Context, habit: HabitEntity, count: Int, streak: Int) {
        val counted = habit.targetCount > 1
        val text = when {
            counted && count > 0 -> "$count of ${habit.targetCount} ${habit.unit} so far today".replace("  ", " ")
            counted -> "${habit.targetCount} ${habit.unit} to go today".replace("  ", " ")
            streak > 1 -> "You are on a $streak-day streak. Keep it going."
            else -> "A good moment for today's habit."
        }
        val builder = base(context, habit)
            .setContentText(text)
            .addAction(action(context, habit, ACTION_DONE, if (counted) "Add one" else "Mark done"))
            .addAction(action(context, habit, ACTION_SNOOZE, "In an hour"))
        if (counted) builder.setProgress(habit.targetCount, count, false)
        context.getSystemService(NotificationManager::class.java).notify(notificationId(habit.id), builder.build())
    }

    /** Replaces the reminder with a short "done" note that clears itself after a few seconds. */
    fun confirmDone(context: Context, habit: HabitEntity, streak: Int) {
        val builder = base(context, habit)
            .setContentText(if (streak > 1) "Done for today. $streak days in a row." else "Done for today.")
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(4000)
        context.getSystemService(NotificationManager::class.java).notify(notificationId(habit.id), builder.build())
    }

    fun dismiss(context: Context, habitId: String) {
        context.getSystemService(NotificationManager::class.java).cancel(notificationId(habitId))
    }
}

/**
 * Handles the buttons on Momentum's notifications without opening the app: logging a habit,
 * putting a habit reminder off for an hour, ticking off a task, and moving a task to tomorrow.
 */
@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {
    @Inject lateinit var habitDao: HabitDao
    @Inject lateinit var habitReminders: HabitReminderScheduler
    @Inject lateinit var taskRepository: com.momentum.app.data.repository.TaskRepository
    @Inject lateinit var widgetSync: com.momentum.app.widget.WidgetSync

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    HabitNotifications.ACTION_DONE -> habitDone(context, intent.getStringExtra(KEY_HABIT_ID))
                    HabitNotifications.ACTION_SNOOZE -> intent.getStringExtra(KEY_HABIT_ID)?.let { id ->
                        habitReminders.snooze(id)
                        HabitNotifications.dismiss(context, id)
                    }
                    TaskNotifications.ACTION_DONE -> intent.getStringExtra(TaskNotifications.KEY_TASK_ID)?.let { id ->
                        taskRepository.completeWithRecurrence(id)
                        TaskNotifications.dismiss(context, id)
                        widgetSync.sync()
                    }
                    TaskNotifications.ACTION_TOMORROW -> intent.getStringExtra(TaskNotifications.KEY_TASK_ID)?.let { id ->
                        // Same time of day, a day later; the repository re-times the alert.
                        taskRepository.moveToDate(listOf(id), TaskReschedule.tomorrow(DateUtils.today()))
                        TaskNotifications.dismiss(context, id)
                        widgetSync.sync()
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun habitDone(context: Context, habitId: String?) {
        val habit = habitId?.let { habitDao.getById(it) } ?: return
        val today = LocalDate.now().toString()
        val count = ((habitDao.getLog(habit.id, today)?.count ?: 0) + 1).coerceAtMost(habit.targetCount)
        habitDao.upsertLog(HabitLogEntity(habit.id, today, count))
        val streak = HabitNotifications.streak(habit, habitDao)
        if (count >= habit.targetCount) HabitNotifications.confirmDone(context, habit, streak)
        else HabitNotifications.remind(context, habit, count, streak) // counted habit: show the new count
        // The habits widget shows today's count too.
        widgetSync.sync()
    }
}
