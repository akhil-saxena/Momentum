package com.momentum.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.widget.RemoteViews
import com.momentum.app.MainActivity
import com.momentum.app.R
import com.momentum.app.util.DateUtils
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class TasksWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            "com.momentum.app.WIDGET_REFRESH" -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(android.content.ComponentName(context, TasksWidget::class.java))
                ids.forEach { id -> updateWidget(context, manager, id) }
            }
            ACTION_COMPLETE_TASK -> {
                val taskId = intent.getStringExtra("task_id") ?: return
                val tasks = WidgetDataProvider.readTasks(context).map {
                    if (it.id == taskId) it.copy(isCompleted = true) else it
                }
                WidgetDataProvider.writeTasks(context, tasks)
                Thread {
                    try {
                        val db = androidx.room.Room.databaseBuilder(context.applicationContext, com.momentum.app.data.db.MomentumDatabase::class.java, "momentum.db").fallbackToDestructiveMigration().build()
                        kotlinx.coroutines.runBlocking { db.taskDao().setCompleted(taskId, DateUtils.today()) }
                        db.close()
                    } catch (e: Exception) { android.util.Log.e("TasksWidget", "DB complete failed", e) }
                }.start()
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(android.content.ComponentName(context, TasksWidget::class.java))
                ids.forEach { id -> updateWidget(context, manager, id) }
            }
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_tasks)
        val tasks = WidgetDataProvider.readTasks(context).take(5)

        val bg = WidgetTheme.backgroundColor(context)
        val textPrimary = WidgetTheme.textPrimary(context)
        val textSecondary = WidgetTheme.textSecondary(context)
        views.setInt(R.id.widget_tasks_root, "setBackgroundColor", bg)
        views.setTextColor(R.id.empty_text, textSecondary)

        val openIntent = Intent(context, MainActivity::class.java).apply { putExtra("open_tab", 1) }
        val openPending = PendingIntent.getActivity(context, 100, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.widget_tasks_root, openPending)

        views.removeAllViews(R.id.tasks_container)

        val sorted = tasks.sortedBy { it.isCompleted }
        val activeCount = sorted.count { !it.isCompleted }
        views.setTextViewText(R.id.task_count, "$activeCount")

        if (sorted.isEmpty()) {
            views.setViewVisibility(R.id.empty_text, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.empty_text, View.GONE)
            sorted.forEach { task ->
                val row = RemoteViews(context.packageName, R.layout.widget_task_row)

                if (task.isCompleted) {
                    row.setInt(R.id.task_title, "setPaintFlags", Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG)
                    row.setTextColor(R.id.task_title, textSecondary)
                } else {
                    row.setTextColor(R.id.task_title, textPrimary)
                }
                row.setTextViewText(R.id.task_title, task.title)

                row.setInt(R.id.task_checkbox, "setBackgroundResource",
                    if (task.isCompleted) R.drawable.widget_checkbox_checked else R.drawable.widget_checkbox_unchecked)
                if (task.isCompleted) row.setTextViewText(R.id.task_checkbox, "\u2713")

                val dotColor = if (task.goalColor != null) {
                    try { Color.parseColor(task.goalColor) } catch (_: Exception) { Color.parseColor("#E88D9B") }
                } else Color.parseColor("#E88D9B")
                row.setInt(R.id.task_dot, "setBackgroundColor", dotColor)

                row.setTextViewText(R.id.task_date, formatDate(task.dueDate))
                row.setTextColor(R.id.task_date, textSecondary)

                if (!task.isCompleted) {
                    val completeIntent = Intent(context, TasksWidget::class.java).apply {
                        action = ACTION_COMPLETE_TASK
                        putExtra("task_id", task.id)
                    }
                    val completePending = PendingIntent.getBroadcast(context, task.id.hashCode(), completeIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    row.setOnClickPendingIntent(R.id.task_checkbox, completePending)
                }

                views.addView(R.id.tasks_container, row)
            }
        }

        manager.updateAppWidget(id, views)
    }

    private fun formatDate(date: String?): String {
        if (date == null) return ""
        return try {
            val parsed = LocalDate.parse(date)
            val today = LocalDate.now()
            when {
                parsed == today -> "Today"
                parsed == today.plusDays(1) -> "Tomorrow"
                else -> parsed.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
            }
        } catch (_: Exception) { "" }
    }

    companion object {
        const val ACTION_COMPLETE_TASK = "com.momentum.app.COMPLETE_TASK"
    }
}
