package com.momentum.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.momentum.app.R
import com.momentum.app.ui.QuickLogActivity
import com.momentum.app.util.formatNum

class LogProgressWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.momentum.app.WIDGET_REFRESH") {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(android.content.ComponentName(context, LogProgressWidget::class.java))
            ids.forEach { id -> updateWidget(context, manager, id) }
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_log)
        val selectedGoalId = WidgetDataProvider.readWidgetGoalId(context, id)
        val allGoals = WidgetDataProvider.readGoals(context)
        val goal = if (selectedGoalId != null) allGoals.find { it.id == selectedGoalId } ?: allGoals.firstOrNull() else allGoals.firstOrNull()

        val bg = WidgetTheme.backgroundColor(context)
        val textPrimary = WidgetTheme.textPrimary(context)
        val textSecondary = WidgetTheme.textSecondary(context)
        views.setInt(R.id.widget_log_root, "setBackgroundColor", bg)
        views.setTextColor(R.id.empty_text, textSecondary)

        if (goal == null) {
            views.setViewVisibility(R.id.empty_text, View.VISIBLE)
            views.setViewVisibility(R.id.goal_name, View.GONE)
            views.setViewVisibility(R.id.goal_progress, View.GONE)
            views.setViewVisibility(R.id.goal_subtitle, View.GONE)
            views.setViewVisibility(R.id.log_button, View.GONE)
        } else {
            views.setViewVisibility(R.id.empty_text, View.GONE)
            views.setViewVisibility(R.id.goal_name, View.VISIBLE)
            views.setViewVisibility(R.id.goal_progress, View.VISIBLE)
            views.setViewVisibility(R.id.goal_subtitle, View.VISIBLE)
            views.setViewVisibility(R.id.log_button, View.VISIBLE)

            views.setTextViewText(R.id.goal_name, goal.name)
            views.setTextColor(R.id.goal_name, textPrimary)
            views.setProgressBar(R.id.goal_progress, 100, (goal.progress * 100).toInt(), false)
            views.setTextViewText(R.id.goal_subtitle, "${formatNum(goal.loggedToday)} ${goal.unit} today")
            views.setTextColor(R.id.goal_subtitle, textSecondary)

            val logIntent = Intent(context, QuickLogActivity::class.java).apply { putExtra("goal_id", goal.id) }
            val logPending = PendingIntent.getActivity(context, goal.id.hashCode(), logIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.log_button, logPending)

            val openIntent = PendingIntent.getActivity(context, 0, Intent(context, com.momentum.app.MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_log_root, openIntent)
        }

        manager.updateAppWidget(id, views)
    }
}
