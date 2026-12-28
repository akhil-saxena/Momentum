package com.momentum.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.momentum.app.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class TaskListService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val goalFilter = intent.getStringExtra("goal_filter")
        return TaskListFactory(applicationContext, goalFilter)
    }
}

private class TaskListFactory(
    private val context: Context,
    private val goalFilter: String?,
) : RemoteViewsService.RemoteViewsFactory {
    private var tasks: List<WidgetTaskData> = emptyList()

    override fun onCreate() {}
    override fun onDestroy() {}

    override fun onDataSetChanged() {
        var all = WidgetDataProvider.readTasks(context)
        if (goalFilter != null) {
            all = all.filter { it.goalId == goalFilter }
        }
        tasks = all // keep original order — don't sort by completion
    }

    override fun getCount(): Int = tasks.size
    override fun hasStableIds(): Boolean = true
    override fun getItemId(position: Int): Long = tasks[position].id.hashCode().toLong()
    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1

    override fun getViewAt(position: Int): RemoteViews {
        val task = tasks[position]
        val views = RemoteViews(context.packageName, R.layout.widget_task_row)
        // Other text keeps the night-aware colours from the layout. A finished task is the
        // one colour set here, so it is the only one that waits for the next data refresh
        // to follow a theme change.
        if (task.isCompleted) {
            views.setInt(R.id.task_title, "setPaintFlags", Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG)
            views.setTextColor(R.id.task_title, WidgetTheme.textSecondary(context))
        } else {
            views.setInt(R.id.task_title, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
        }
        views.setTextViewText(R.id.task_title, task.title)

        views.setInt(R.id.task_checkbox, "setBackgroundResource",
            if (task.isCompleted) R.drawable.widget_checkbox_checked else R.drawable.widget_checkbox_unchecked)
        if (task.isCompleted) views.setTextViewText(R.id.task_checkbox, "\u2713") else views.setTextViewText(R.id.task_checkbox, "")

        val accent = androidx.core.content.ContextCompat.getColor(context, R.color.widget_accent)
        val dotColor = if (task.goalColor != null) {
            try { Color.parseColor(task.goalColor) } catch (_: Exception) { accent }
        } else accent
        views.setInt(R.id.task_dot, "setColorFilter", dotColor)

        views.setTextViewText(R.id.task_date, formatDate(task.dueDate))

        // Fill intent for entire row click (checks/unchecks task)
        val fillIntent = Intent().putExtra("task_id", task.id)
        views.setOnClickFillInIntent(R.id.task_row_root, fillIntent)

        return views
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
}
