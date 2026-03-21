package com.momentum.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.momentum.app.MainActivity
import com.momentum.app.R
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
                val ids = manager.getAppWidgetIds(
                    android.content.ComponentName(context, TasksWidget::class.java)
                )
                ids.forEach { id -> updateWidget(context, manager, id) }
            }
            ACTION_COMPLETE_TASK -> {
                val taskId = intent.getStringExtra("task_id") ?: return
                // Update SharedPrefs for widget (optimistic)
                val tasks = WidgetDataProvider.readTasks(context).map {
                    if (it.id == taskId) it.copy(isCompleted = true) else it
                }
                WidgetDataProvider.writeTasks(context, tasks)

                // Also update Room DB so the app sees the change
                Thread {
                    try {
                        val db = androidx.room.Room.databaseBuilder(
                            context.applicationContext,
                            com.momentum.app.data.db.MomentumDatabase::class.java,
                            "momentum.db",
                        ).fallbackToDestructiveMigration().build()
                        kotlinx.coroutines.runBlocking {
                            db.taskDao().setCompleted(taskId, com.momentum.app.util.DateUtils.today())
                        }
                        db.close()
                    } catch (e: Exception) {
                        android.util.Log.e("TasksWidget", "DB complete failed", e)
                    }
                }.start()

                // Refresh widget
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    android.content.ComponentName(context, TasksWidget::class.java)
                )
                ids.forEach { id -> updateWidget(context, manager, id) }
            }
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_tasks)
        val tasks = WidgetDataProvider.readTasks(context).take(5)

        // Open Tasks tab on tap (tab index 1)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("open_tab", 1) // Tasks tab
        }
        val openPending = PendingIntent.getActivity(
            context, 100, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_tasks_root, openPending)

        views.removeAllViews(R.id.tasks_container)

        // Sort: incomplete first, completed at end
        val sorted = tasks.sortedBy { it.isCompleted }
        val activeCount = sorted.count { !it.isCompleted }
        views.setTextViewText(R.id.task_count, "$activeCount")

        if (sorted.isEmpty()) {
            views.setViewVisibility(R.id.empty_text, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.empty_text, View.GONE)
            sorted.forEach { task ->
                val row = RemoteViews(context.packageName, R.layout.widget_task_row)

                // Title — strikethrough if completed
                if (task.isCompleted) {
                    row.setInt(R.id.task_title, "setPaintFlags",
                        android.graphics.Paint.STRIKE_THRU_TEXT_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)
                    row.setTextColor(R.id.task_title, Color.parseColor("#AAAAAA"))
                }
                row.setTextViewText(R.id.task_title, task.title)

                // Checkbox — filled if completed
                row.setInt(R.id.task_checkbox, "setBackgroundResource",
                    if (task.isCompleted) R.drawable.widget_checkbox_checked else R.drawable.widget_checkbox_unchecked)
                if (task.isCompleted) {
                    row.setTextViewText(R.id.task_checkbox, "\u2713")
                }

                // Goal color dot
                val dotColor = if (task.goalColor != null) {
                    try { Color.parseColor(task.goalColor) } catch (_: Exception) { Color.parseColor("#E88D9B") }
                } else Color.parseColor("#E88D9B")
                row.setInt(R.id.task_dot, "setBackgroundColor", dotColor)

                row.setTextViewText(R.id.task_date, formatDate(task.dueDate))

                // Checkbox tap → complete (only for incomplete)
                if (!task.isCompleted) {
                    val completeIntent = Intent(context, TasksWidget::class.java).apply {
                        action = ACTION_COMPLETE_TASK
                        putExtra("task_id", task.id)
                    }
                    val completePending = PendingIntent.getBroadcast(
                        context, task.id.hashCode(), completeIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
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
