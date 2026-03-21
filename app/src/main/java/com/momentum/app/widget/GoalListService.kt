package com.momentum.app.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.momentum.app.R
import com.momentum.app.util.formatNum

class GoalListService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        GoalListFactory(applicationContext)
}

private class GoalListFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    private var goals: List<WidgetGoalData> = emptyList()

    override fun onCreate() {}
    override fun onDestroy() {}

    override fun onDataSetChanged() {
        goals = WidgetDataProvider.readGoals(context)
    }

    override fun getCount(): Int = goals.size
    override fun hasStableIds(): Boolean = true
    override fun getItemId(position: Int): Long = goals[position].id.hashCode().toLong()
    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1

    override fun getViewAt(position: Int): RemoteViews {
        val goal = goals[position]
        val views = RemoteViews(context.packageName, R.layout.widget_goal_row)
        val textPrimary = WidgetTheme.textPrimary(context)
        val textSecondary = WidgetTheme.textSecondary(context)

        views.setTextViewText(R.id.goal_name, goal.name)
        views.setTextColor(R.id.goal_name, textPrimary)
        views.setTextViewText(R.id.goal_percent, "${(goal.progress * 100).toInt()}%")
        views.setTextColor(R.id.goal_percent, textSecondary)
        views.setProgressBar(R.id.goal_progress, 100, (goal.progress * 100).toInt(), false)
        try { views.setInt(R.id.goal_dot, "setBackgroundColor", android.graphics.Color.parseColor(goal.color)) } catch (_: Exception) {}
        views.setTextViewText(R.id.goal_subtitle, "${formatNum(goal.loggedToday)} ${goal.unit} today")
        views.setTextColor(R.id.goal_subtitle, textSecondary)

        // Fill intent for click — GoalDetailsWidget sets the template
        val fillIntent = Intent().putExtra("goal_id", goal.id)
        views.setOnClickFillInIntent(R.id.goal_name, fillIntent)

        return views
    }
}
