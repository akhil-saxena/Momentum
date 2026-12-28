package com.momentum.app.util

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.momentum.app.MainActivity
import com.momentum.app.R
import com.momentum.app.data.dao.NoteDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * An optional evening nudge to write in the journal. It fires once a day at the time chosen
 * in Settings and stays quiet on days that already have an entry.
 */
object JournalReminder {
    /** Settings key; "true" turns the reminder on. */
    const val KEY_ENABLED = "journal_reminder_enabled"

    /** Settings key for the time, as minutes after midnight. */
    const val KEY_MINUTES = "journal_reminder_minutes"

    /** 9 pm: late enough that the day is mostly over. */
    const val DEFAULT_MINUTES = 21 * 60

    /** Intent extra on the notification's tap: open today's journal entry. */
    const val EXTRA_OPEN_JOURNAL = "open_journal"

    private const val WORK_NAME = "momentum_journal_reminder"
    private const val NOTIFICATION_ID = 4

    /** How long from [now] until the next [minutesOfDay]; a time already past means tomorrow. */
    fun delayUntil(minutesOfDay: Int, now: LocalDateTime): Duration {
        var target = now.toLocalDate().atStartOfDay().plusMinutes(minutesOfDay.toLong())
        if (!target.isAfter(now)) target = target.plusDays(1)
        return Duration.between(now, target)
    }

    /** Schedules the reminder daily at [minutesOfDay], replacing any earlier time. */
    fun schedule(context: Context, minutesOfDay: Int) {
        val request = PeriodicWorkRequestBuilder<JournalReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayUntil(minutesOfDay, LocalDateTime.now()).toMillis(), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    internal fun notify(context: Context) {
        NotificationChannels.register(context)
        val open = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_JOURNAL, true)
        }
        val tap = PendingIntent.getActivity(
            context, NOTIFICATION_ID, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = "A few lines is plenty. Tap to write today's entry."
        val notification = Notification.Builder(context, NotificationChannels.JOURNAL_REMINDER)
            .setSmallIcon(R.drawable.ic_stat_momentum)
            .setColor(context.getColor(R.color.notification_accent))
            .setContentTitle("How was today?")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }
}

/** Posts the journal reminder, unless today already has an entry. */
@HiltWorker
class JournalReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val noteDao: NoteDao,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val written = runCatching { noteDao.getEntry(LocalDate.now().toString()) != null }.getOrDefault(false)
        if (!written) JournalReminder.notify(applicationContext)
        return Result.success()
    }
}
