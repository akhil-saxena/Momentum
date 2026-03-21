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
import com.momentum.app.util.TimeOfDay

class GoalDetailsWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.momentum.app.WIDGET_REFRESH") {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(android.content.ComponentName(context, GoalDetailsWidget::class.java))
            ids.forEach { id ->
                manager.notifyAppWidgetViewDataChanged(id, R.id.goals_list)
                updateWidget(context, manager, id)
            }
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_goals)
        val goals = WidgetDataProvider.readGoals(context)
        val timeOfDay = TimeOfDay.current()

        views.setInt(R.id.widget_goals_root, "setBackgroundColor", WidgetTheme.backgroundColor(context))
        views.setTextViewText(R.id.greeting, "${timeOfDay.emoji} ${timeOfDay.greeting}")
        views.setTextColor(R.id.greeting, WidgetTheme.textPrimary(context))

        // Open app on header tap
        val openIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.greeting, openIntent)

        if (goals.isEmpty()) {
            views.setViewVisibility(R.id.empty_text, View.VISIBLE)
            views.setViewVisibility(R.id.goals_list, View.GONE)
        } else {
            views.setViewVisibility(R.id.empty_text, View.GONE)
            views.setViewVisibility(R.id.goals_list, View.VISIBLE)

            // Set up scrollable list
            val serviceIntent = Intent(context, GoalListService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.goals_list, serviceIntent)
            views.setEmptyView(R.id.goals_list, R.id.empty_text)

            // Template for list item clicks → open goal detail
            val clickTemplate = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            views.setPendingIntentTemplate(R.id.goals_list, clickTemplate)
        }

        manager.updateAppWidget(id, views)
    }
}
