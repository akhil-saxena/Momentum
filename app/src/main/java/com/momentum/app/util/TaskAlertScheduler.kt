package com.momentum.app.util

import android.app.NotificationManager
import android.app.PendingIntent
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
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.TaskEntity
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val TASK_ALERT_TAG = "task_alert"
private const val KEY_TASK_ID = "task_id"
private fun workName(taskId: String) = "task_alert_$taskId"

/**
 * Schedules and cancels per-task due-date alert notifications using WorkManager.
 *
 * Previously the "Task Due Alerts" setting was inert (it persisted a flag but nothing was ever
 * scheduled). This wires it up: each task with a due date gets a one-time worker scheduled for
 * `dueDateTime − leadMinutes`. WorkManager persists work across reboots, so alerts survive restarts.
 */
@Singleton
class TaskAlertScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDao: SettingsDao,
    private val taskDao: TaskDao,
) {
    private suspend fun alertsEnabled(): Boolean =
        settingsDao.get("task_alerts_enabled") == "true"

    private suspend fun leadMinutes(): Long =
        settingsDao.get("task_alert_lead_minutes")?.toLongOrNull() ?: 30L

    /** (Re)schedules the alert for one task, or cancels it if it no longer qualifies. */
    suspend fun schedule(task: TaskEntity) {
        val due = task.dueDate
        if (!alertsEnabled() || due == null || task.completedAt != null || task.archivedAt != null) {
            cancel(task.id)
            return
        }
        val triggerMillis = triggerAtMillis(due, task.dueTime, leadMinutes())
        if (triggerMillis == null) {
            cancel(task.id)
            return
        }
        val delay = triggerMillis - System.currentTimeMillis()
        if (delay <= 0L) {
            // Due time (minus lead) is already in the past — nothing to alert.
            cancel(task.id)
            return
        }
        val request = OneTimeWorkRequestBuilder<TaskAlertWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_TASK_ID to task.id))
            .addTag(TASK_ALERT_TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            workName(task.id),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    /** Cancels any scheduled alert for a single task. */
    fun cancel(taskId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(taskId))
    }

    /** Cancels every scheduled task alert. */
    fun cancelAll() {
        WorkManager.getInstance(context).cancelAllWorkByTag(TASK_ALERT_TAG)
    }

    /** Cancels and re-schedules alerts for all active tasks (after the toggle or lead time changes). */
    suspend fun rescheduleAll() {
        cancelAll()
        if (!alertsEnabled()) return
        taskDao.getActiveTasks().first().forEach { schedule(it) }
    }

    private fun triggerAtMillis(dueDate: String, dueTime: String?, lead: Long): Long? = try {
        val date = LocalDate.parse(dueDate)
        // Date-only tasks default to a 9am due time.
        val time = dueTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: LocalTime.of(9, 0)
        LocalDateTime.of(date, time)
            .minusMinutes(lead)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    } catch (_: Exception) {
        null
    }
}

/**
 * Posts the "task due soon" notification when its scheduled time arrives, unless the task was
 * completed/archived in the meantime or alerts were turned off.
 */
@HiltWorker
class TaskAlertWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val taskDao: TaskDao,
    private val settingsDao: SettingsDao,
    private val projectDao: com.momentum.app.data.dao.ProjectDao,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.success()
        if (settingsDao.get("task_alerts_enabled") != "true") return Result.success()
        val task = taskDao.getById(taskId) ?: return Result.success()
        if (task.completedAt != null || task.archivedAt != null) return Result.success()

        NotificationChannels.register(applicationContext)
        val goal = task.goalId?.let { projectDao.getById(it) }
        TaskNotifications.remind(applicationContext, task, goal?.name, goal?.color)
        return Result.success()
    }
}

/** Builds and shows the "task due soon" notification. */
object TaskNotifications {
    const val ACTION_DONE = "com.momentum.goals.TASK_DONE"
    const val ACTION_TOMORROW = "com.momentum.goals.TASK_TOMORROW"
    const val KEY_TASK_ID = "task_id"
    private fun notificationId(taskId: String) = taskId.hashCode()

    /**
     * @param goalName The goal the task belongs to, shown after the due time.
     * @param goalColor That goal's colour, used for the badge; tasks without a goal are amber.
     */
    fun remind(context: Context, task: TaskEntity, goalName: String?, goalColor: String?) {
        val color = NotificationArt.parseColor(goalColor, 0xFFE99A2B.toInt())
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(
            context, notificationId(task.id),
            Intent(context, MainActivity::class.java).apply {
                this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_tab", 1) // Tasks tab
            },
            flags,
        )
        // One request code per button and task, so no two buttons can share a pending intent.
        fun button(action: String) = PendingIntent.getBroadcast(
            context, (action + task.id).hashCode(),
            Intent(context, NotificationActionReceiver::class.java).setAction(action).putExtra(KEY_TASK_ID, task.id),
            flags,
        )
        val due = task.dueTime?.takeIf { it.isNotBlank() }?.let { "Due at ${formatClockTime(it)}" } ?: "Due today"
        val notification = android.app.Notification.Builder(context, NotificationChannels.TASK_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_momentum)
            .setColor(color)
            .setLargeIcon(NotificationArt.badge(context, R.drawable.ic_notify_check, color))
            .setContentTitle(task.title)
            .setContentText(listOfNotNull(due, goalName).joinToString(" \u00B7 "))
            .setSubText("Task")
            .setCategory(android.app.Notification.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(android.app.Notification.Action.Builder(null, "Mark done", button(ACTION_DONE)).build())
            .addAction(android.app.Notification.Action.Builder(null, "Tomorrow", button(ACTION_TOMORROW)).build())
            .build()
        context.getSystemService(NotificationManager::class.java).notify(notificationId(task.id), notification)
    }

    fun dismiss(context: Context, taskId: String) {
        context.getSystemService(NotificationManager::class.java).cancel(notificationId(taskId))
    }
}
