package com.momentum.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.momentum.app.MainActivity
import com.momentum.app.R
import com.momentum.app.di.DatabaseEntryPoint
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TasksWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            "com.momentum.goals.WIDGET_REFRESH" -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(android.content.ComponentName(context, TasksWidget::class.java))
                ids.forEach { id ->
                    manager.notifyAppWidgetViewDataChanged(id, R.id.tasks_list)
                    updateWidget(context, manager, id)
                }
            }
            ACTION_COMPLETE_TASK -> {
                val taskId = intent.getStringExtra("task_id") ?: return
                val allTasks = WidgetDataProvider.readTasks(context)
                val wasCompleted = allTasks.find { it.id == taskId }?.isCompleted == true
                val tasks = allTasks.map {
                    if (it.id == taskId) it.copy(isCompleted = !wasCompleted) else it
                }
                WidgetDataProvider.writeTasks(context, tasks)

                // Persist through the singleton (migrated) database. Building a private Room
                // instance here would bypass the migration chain — and it used to be configured
                // with fallbackToDestructiveMigration(), which could wipe the user's entire
                // database if the widget was tapped before the app had migrated the schema.
                // goAsync() keeps the receiver alive until the write commits.
                val pending = goAsync()
                val appContext = context.applicationContext
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        DatabaseEntryPoint.get(appContext).taskDao()
                            .setCompleted(taskId, if (wasCompleted) null else DateUtils.today())
                    } catch (_: Exception) {
                        // Best-effort: the optimistic SharedPreferences update above still stands,
                        // and the next app launch rewrites widget data from the database.
                    } finally {
                        pending.finish()
                    }
                }

                // Refresh
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(android.content.ComponentName(context, TasksWidget::class.java))
                ids.forEach { id ->
                    manager.notifyAppWidgetViewDataChanged(id, R.id.tasks_list)
                    updateWidget(context, manager, id)
                }
            }
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_tasks)
        val goalFilter = WidgetDataProvider.readWidgetGoalId(context, id)
        val tasks = WidgetDataProvider.readTasks(context)
        val activeCount = tasks.count { !it.isCompleted }
        views.setTextViewText(R.id.task_count, "$activeCount")

        // Title reflects filter
        val goals = WidgetDataProvider.readGoals(context)
        val filterName = goalFilter?.let { gf -> goals.find { it.id == gf }?.name }
        views.setTextViewText(R.id.tasks_title, filterName ?: "Tasks")

        // Open Tasks tab on tap
        val openIntent = Intent(context, MainActivity::class.java).apply { putExtra("open_tab", 1) }
        val openPending = PendingIntent.getActivity(context, 100, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.widget_tasks_root, openPending)

        if (tasks.isEmpty()) {
            views.setViewVisibility(R.id.empty_text, View.VISIBLE)
            views.setViewVisibility(R.id.tasks_list, View.GONE)
        } else {
            views.setViewVisibility(R.id.empty_text, View.GONE)
            views.setViewVisibility(R.id.tasks_list, View.VISIBLE)

            // Scrollable list
            val serviceIntent = Intent(context, TaskListService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra("goal_filter", goalFilter)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.tasks_list, serviceIntent)
            views.setEmptyView(R.id.tasks_list, R.id.empty_text)

            // Template for checkbox clicks
            val clickTemplate = PendingIntent.getBroadcast(
                context, 0,
                Intent(context, TasksWidget::class.java).apply { action = ACTION_COMPLETE_TASK },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            views.setPendingIntentTemplate(R.id.tasks_list, clickTemplate)
        }

        manager.updateAppWidget(id, views)
    }

    companion object {
        const val ACTION_COMPLETE_TASK = "com.momentum.goals.COMPLETE_TASK"
    }
}
