package com.momentum.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.momentum.app.MainActivity
import com.momentum.app.R
import com.momentum.app.ui.QuickLogActivity

class QuickActionsWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_quick_actions)

        // Colours are night-aware resources in the layout, so the launcher re-resolves them
        // when the system theme changes; setting them here would freeze the current theme.
        // Log Progress → QuickLogActivity (first goal)
        val firstGoal = WidgetDataProvider.readGoals(context).firstOrNull()
        val logIntent = if (firstGoal != null) {
            Intent(context, QuickLogActivity::class.java).apply { putExtra("goal_id", firstGoal.id) }
        } else {
            Intent(context, MainActivity::class.java)
        }
        val logPending = PendingIntent.getActivity(context, 301, logIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.btn_new_log, logPending)

        // New Task → Tasks tab with sheet open
        val taskIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("open_tab", 1)
            putExtra("open_new_task", true)
        }
        val taskPending = PendingIntent.getActivity(context, 302, taskIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.btn_new_task, taskPending)

        manager.updateAppWidget(id, views)
    }
}
