package com.momentum.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.content.ContextCompat
import com.momentum.app.MainActivity
import com.momentum.app.R
import com.momentum.app.data.model.HabitLogEntity
import com.momentum.app.di.DatabaseEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Home-screen widget listing today's habits. Tapping a row logs the habit once, exactly as
 * tapping its ring does in the app: a plain habit is done, a counted one goes up by one, and
 * a finished one is cleared.
 */
class HabitsWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            WidgetSync.ACTION_REFRESH -> redraw(context)
            ACTION_STEP_HABIT -> {
                val habitId = intent.getStringExtra("habit_id") ?: return
                // Show the change at once from the widget's own snapshot, then make it real.
                val habits = WidgetDataProvider.readHabits(context)
                val habit = habits.find { it.id == habitId } ?: return
                val next = if (habit.done) 0 else habit.count + 1
                WidgetDataProvider.writeHabits(
                    context,
                    habits.map {
                        if (it.id != habitId) it
                        else it.copy(
                            count = next,
                            // Finishing or clearing today moves the streak by today's one day.
                            streak = when {
                                next >= it.target && !it.done -> it.streak + 1
                                next == 0 && it.done -> (it.streak - 1).coerceAtLeast(0)
                                else -> it.streak
                            },
                        )
                    },
                )
                redraw(context)

                val pending = goAsync()
                val appContext = context.applicationContext
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = DatabaseEntryPoint.get(appContext).habitDao()
                        val today = LocalDate.now().toString()
                        if (next == 0) dao.deleteLog(habitId, today)
                        else dao.upsertLog(HabitLogEntity(habitId, today, next))
                    } catch (_: Exception) {
                        // Best effort: the next sync from the app corrects the snapshot.
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    private fun redraw(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        manager.getAppWidgetIds(ComponentName(context, HabitsWidget::class.java)).forEach { id ->
            manager.notifyAppWidgetViewDataChanged(id, R.id.habits_list)
            updateWidget(context, manager, id)
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_habits)
        val habits = WidgetDataProvider.readHabits(context)
        views.setTextViewText(
            R.id.habits_count,
            if (habits.isEmpty()) "" else "${habits.count { it.done }}/${habits.size}",
        )

        // The header opens the app on the Goals tab, on its Habits side.
        val open = PendingIntent.getActivity(
            context, 400,
            Intent(context, MainActivity::class.java).apply {
                putExtra("open_tab", 2)
                putExtra("open_habits", true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_habits_root, open)

        if (habits.isEmpty()) {
            views.setViewVisibility(R.id.empty_text, View.VISIBLE)
            views.setViewVisibility(R.id.habits_list, View.GONE)
        } else {
            views.setViewVisibility(R.id.empty_text, View.GONE)
            views.setViewVisibility(R.id.habits_list, View.VISIBLE)
            val service = Intent(context, HabitListService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.habits_list, service)
            views.setEmptyView(R.id.habits_list, R.id.empty_text)
            views.setPendingIntentTemplate(
                R.id.habits_list,
                PendingIntent.getBroadcast(
                    context, 0,
                    Intent(context, HabitsWidget::class.java).apply { action = ACTION_STEP_HABIT },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                ),
            )
        }
        manager.updateAppWidget(id, views)
    }

    companion object {
        const val ACTION_STEP_HABIT = "com.momentum.goals.STEP_HABIT"
    }
}

/** Supplies the rows of the Habits widget. */
class HabitListService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = HabitListFactory(applicationContext)
}

private class HabitListFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    private var habits: List<WidgetHabitData> = emptyList()

    override fun onCreate() {}
    override fun onDestroy() {}
    override fun onDataSetChanged() {
        habits = WidgetDataProvider.readHabits(context)
    }
    override fun getCount(): Int = habits.size
    override fun hasStableIds(): Boolean = true
    override fun getItemId(position: Int): Long = habits[position].id.hashCode().toLong()
    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1

    override fun getViewAt(position: Int): RemoteViews {
        val habit = habits[position]
        val views = RemoteViews(context.packageName, R.layout.widget_habit_row)

        WidgetTheme.setCheck(
            views, R.id.habit_check_bg, R.id.habit_check_count, R.id.habit_check_tick,
            done = habit.done,
            count = habit.count.takeIf { habit.target > 1 && it > 0 },
        )

        views.setImageViewResource(R.id.habit_icon, WidgetIcons.resFor(habit.icon))
        val color = try {
            Color.parseColor(habit.color)
        } catch (_: Exception) {
            ContextCompat.getColor(context, R.color.widget_accent)
        }
        views.setInt(R.id.habit_icon, "setColorFilter", color)

        views.setTextViewText(R.id.habit_name, habit.name)
        views.setInt(
            R.id.habit_name, "setPaintFlags",
            if (habit.done) Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG else Paint.ANTI_ALIAS_FLAG,
        )
        WidgetTheme.setTextColor(
            views, context, R.id.habit_name,
            if (habit.done) R.color.widget_text_secondary else R.color.widget_text_primary,
        )

        views.setTextViewText(
            R.id.habit_detail,
            when {
                habit.target > 1 && !habit.done -> "${habit.count}/${habit.target}"
                habit.streak > 0 -> "${habit.streak}d"
                else -> ""
            },
        )

        views.setOnClickFillInIntent(R.id.habit_row_root, Intent().putExtra("habit_id", habit.id))
        return views
    }
}
