package com.momentum.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.momentum.app.MainActivity
import com.momentum.app.R

/**
 * Simple 4x1 widget with a "New Task" button that opens the app's Tasks tab
 * with the quick-task sheet pre-opened.
 */
class QuickTaskWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_quick_task)

        views.setInt(R.id.widget_quick_task_root, "setBackgroundColor", WidgetTheme.backgroundColor(context))
        views.setTextColor(R.id.quick_task_label, WidgetTheme.textPrimary(context))

        // Tap button → open app on Tasks tab with new task sheet
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("open_tab", 1)
            putExtra("open_new_task", true)
        }
        val pending = PendingIntent.getActivity(
            context, 200, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.quick_task_button, pending)
        views.setOnClickPendingIntent(R.id.widget_quick_task_root, pending)

        manager.updateAppWidget(id, views)
    }
}
