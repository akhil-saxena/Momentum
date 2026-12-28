package com.momentum.app.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * The kinds of notification Momentum sends. Each is its own Android notification category, so
 * in the system's notification settings the app lists all three by name and each can be
 * silenced, restyled or switched off on its own.
 *
 * All three are registered when the app starts, not when one first fires: otherwise a category
 * would be missing from the system settings until the day it was first used.
 */
object NotificationChannels {
    const val DAILY_SUMMARY = "momentum_reminders"
    const val TASK_ALERTS = "momentum_task_alerts"
    const val HABIT_REMINDERS = "momentum_habit_reminders"
    const val JOURNAL_REMINDER = "momentum_journal_reminder"

    /** Registers every category. Safe to repeat; the system keeps the user's own choices. */
    fun register(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(DAILY_SUMMARY, "Daily summary", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "One note a day, at the time you set, saying what is still open"
                },
                NotificationChannel(TASK_ALERTS, "Task alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "A heads-up shortly before a task is due"
                },
                NotificationChannel(HABIT_REMINDERS, "Habit reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "A nudge for a habit at the time you chose for it"
                },
                NotificationChannel(JOURNAL_REMINDER, "Journal reminder", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "An evening nudge to write in the journal, on days with no entry yet"
                },
            ),
        )
    }

    /** Opens the system screen where this app's notification categories are managed. */
    fun openSystemSettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
