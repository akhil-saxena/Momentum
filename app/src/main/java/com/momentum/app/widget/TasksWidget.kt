package com.momentum.app.widget

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle

import com.momentum.app.MainActivity

import com.momentum.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Home screen widget (4x2) that displays up to 5 upcoming incomplete tasks.
 *
 * Shows an "Upcoming Tasks" header followed by task titles with due dates.
 * Tapping opens [MainActivity].
 */
class TasksWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val tasks = withContext(Dispatchers.IO) { loadTasks(context) }

        provideContent {
            GlanceTheme {
                Content(tasks)
            }
        }
    }

    private suspend fun loadTasks(context: Context): List<WidgetTask> {
        try {
            val db = WidgetDatabase.get(context)
            val today = DateUtils.today()
            return db.taskDao().getUpcomingTasks(today, 5)
                .map { task ->
                    val dateLabel = if (task.dueDate == today) {
                        null
                    } else {
                        formatDueDate(task.dueDate)
                    }
                    WidgetTask(title = task.title, dateLabel = dateLabel)
                }
        } catch (e: Exception) {
            Log.e("TasksWidget", "Failed to load widget data", e)
            return emptyList()
        }
    }

    private fun formatDueDate(date: String?): String? {
        if (date == null) return null
        return try {
            val input = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val output = SimpleDateFormat("MMM d", Locale.getDefault())
            output.format(input.parse(date)!!)
        } catch (e: Exception) {
            date
        }
    }
}

/** Lightweight data holder for a single task row in the widget. */
private data class WidgetTask(
    val title: String,
    val dateLabel: String?,
)

@Composable
private fun Content(tasks: List<WidgetTask>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(12.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "Upcoming Tasks",
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = GlanceTheme.colors.onSurface,
            ),
        )

        Spacer(GlanceModifier.height(6.dp))

        if (tasks.isEmpty()) {
            Text(
                text = "No upcoming tasks",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = GlanceTheme.colors.onSurfaceVariant,
                ),
            )
        } else {
            tasks.forEach { task ->
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "\u2022",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = GlanceTheme.colors.primary,
                        ),
                    )

                    Spacer(GlanceModifier.width(6.dp))

                    Text(
                        text = task.title,
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = GlanceTheme.colors.onSurface,
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                    )

                    if (task.dateLabel != null) {
                        Spacer(GlanceModifier.width(6.dp))
                        Text(
                            text = task.dateLabel,
                            style = TextStyle(
                                fontSize = 10.sp,
                                color = GlanceTheme.colors.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        }
    }
}

/** Broadcast receiver for [TasksWidget]. */
class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasksWidget()
}
