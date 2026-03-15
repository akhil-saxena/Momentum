package com.momentum.app.util

import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase

/**
 * Centralized analytics wrapper around Firebase Analytics.
 * All event names and parameter keys are defined here to prevent
 * typos and make it easy to audit tracked events.
 */
object Analytics {

    private val fa: FirebaseAnalytics by lazy { Firebase.analytics }

    // Screen views
    fun screenView(screenName: String) {
        fa.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, Bundle().apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
        })
    }

    // Goal events
    fun goalCreated(unit: String, hasDeadline: Boolean, hasTarget: Boolean) {
        fa.logEvent("goal_created", Bundle().apply {
            putString("unit", unit)
            putBoolean("has_deadline", hasDeadline)
            putBoolean("has_target", hasTarget)
        })
    }
    fun goalEdited() { fa.logEvent("goal_edited", null) }
    fun goalArchived() { fa.logEvent("goal_archived", null) }
    fun goalDeleted() { fa.logEvent("goal_deleted", null) }

    // Log events
    fun progressLogged(source: String) {
        fa.logEvent("progress_logged", Bundle().apply {
            putString("source", source)
        })
    }
    fun logEdited() { fa.logEvent("log_edited", null) }
    fun logDeleted() { fa.logEvent("log_deleted", null) }

    // Timer events
    fun timerStarted() { fa.logEvent("timer_started", null) }
    fun timerStopped(durationSeconds: Long) {
        fa.logEvent("timer_stopped", Bundle().apply {
            putLong("duration_seconds", durationSeconds)
        })
    }

    // Task events
    fun taskCreated(hasGoal: Boolean, isRecurring: Boolean) {
        fa.logEvent("task_created", Bundle().apply {
            putBoolean("has_goal", hasGoal)
            putBoolean("is_recurring", isRecurring)
        })
    }
    fun taskCompleted() { fa.logEvent("task_completed", null) }
    fun taskDeleted() { fa.logEvent("task_deleted", null) }

    // Milestone events
    fun milestoneCreated() { fa.logEvent("milestone_created", null) }
    fun milestoneAchieved() { fa.logEvent("milestone_achieved", null) }

    // Badge events
    fun badgeEarned(badgeId: String) {
        fa.logEvent("badge_earned", Bundle().apply {
            putString("badge_id", badgeId)
        })
    }

    // Backup events
    fun backupExported(destination: String) {
        fa.logEvent("backup_exported", Bundle().apply {
            putString("destination", destination)
        })
    }
    fun backupRestored(source: String) {
        fa.logEvent("backup_restored", Bundle().apply {
            putString("source", source)
        })
    }

    // Settings events
    fun themeChanged(mode: String) {
        fa.logEvent("theme_changed", Bundle().apply {
            putString("mode", mode)
        })
    }

    // Widget events
    fun widgetQuickLog() { fa.logEvent("widget_quick_log", null) }
}
