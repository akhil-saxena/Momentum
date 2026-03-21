package com.momentum.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.momentum.app.MainActivity
import com.momentum.app.R
import com.momentum.app.util.TimeOfDay
import com.momentum.app.util.formatNum

class GoalDetailsWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.momentum.app.WIDGET_REFRESH") {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(android.content.ComponentName(context, GoalDetailsWidget::class.java))
            ids.forEach { id -> updateWidget(context, manager, id) }
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_goals)
        val goals = WidgetDataProvider.readGoals(context).take(3)
        val timeOfDay = TimeOfDay.current()

        // Apply theme colors
        val bg = WidgetTheme.backgroundColor(context)
        val textPrimary = WidgetTheme.textPrimary(context)
        val textSecondary = WidgetTheme.textSecondary(context)
        views.setInt(R.id.widget_goals_root, "setBackgroundColor", bg)
        views.setTextColor(R.id.greeting, textPrimary)
        views.setTextViewText(R.id.greeting, "${timeOfDay.emoji} ${timeOfDay.greeting}")
        views.setTextColor(R.id.empty_text, textSecondary)

        val openIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_goals_root, openIntent)

        views.removeAllViews(R.id.goals_container)

        if (goals.isEmpty()) {
            views.setViewVisibility(R.id.empty_text, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.empty_text, View.GONE)
            goals.forEach { goal ->
                val row = RemoteViews(context.packageName, R.layout.widget_goal_row)
                row.setTextViewText(R.id.goal_name, goal.name)
                row.setTextColor(R.id.goal_name, textPrimary)
                row.setTextViewText(R.id.goal_percent, "${(goal.progress * 100).toInt()}%")
                row.setTextColor(R.id.goal_percent, textSecondary)
                row.setProgressBar(R.id.goal_progress, 100, (goal.progress * 100).toInt(), false)
                try { row.setInt(R.id.goal_dot, "setBackgroundColor", android.graphics.Color.parseColor(goal.color)) } catch (_: Exception) {}
                row.setTextViewText(R.id.goal_subtitle, "${formatNum(goal.loggedToday)} ${goal.unit} today")
                row.setTextColor(R.id.goal_subtitle, textSecondary)

                val goalIntent = Intent(context, MainActivity::class.java).apply { putExtra("goal_id", goal.id) }
                val goalPending = PendingIntent.getActivity(context, goal.id.hashCode(), goalIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                row.setOnClickPendingIntent(R.id.goal_name, goalPending)
                views.addView(R.id.goals_container, row)
            }
        }

        manager.updateAppWidget(id, views)
    }
}
