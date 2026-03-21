package com.momentum.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.momentum.app.MainActivity
import com.momentum.app.R

class TasksWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.momentum.app.WIDGET_REFRESH") {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                android.content.ComponentName(context, TasksWidget::class.java)
            )
            ids.forEach { id -> updateWidget(context, manager, id) }
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_tasks)
        val tasks = WidgetDataProvider.readTasks(context).take(5)

        // Open app on tap
        val openIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_tasks_root, openIntent)

        views.removeAllViews(R.id.tasks_container)

        val active = tasks.filter { !it.isCompleted }
        views.setTextViewText(R.id.task_count, "${active.size}")

        if (active.isEmpty()) {
            views.setViewVisibility(R.id.empty_text, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.empty_text, View.GONE)
            active.forEach { task ->
                val row = RemoteViews(context.packageName, R.layout.widget_task_row)
                row.setTextViewText(R.id.task_title, task.title)
                val dotColor = if (task.goalColor != null) {
                    try { Color.parseColor(task.goalColor) } catch (_: Exception) { Color.parseColor("#E88D9B") }
                } else Color.parseColor("#E88D9B")
                row.setInt(R.id.task_dot, "setBackgroundColor", dotColor)
                row.setTextViewText(R.id.task_date, task.dueDate ?: "")
                views.addView(R.id.tasks_container, row)
            }
        }

        manager.updateAppWidget(id, views)
    }
}
