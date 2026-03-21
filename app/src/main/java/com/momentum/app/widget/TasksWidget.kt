package com.momentum.app.widget

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.momentum.app.MainActivity
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class TasksWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        var tasks: List<WidgetTask> = emptyList()
        try {
            tasks = withContext(Dispatchers.IO) { loadTasks(context) }
        } catch (e: Exception) {
            Log.e("TasksWidget", "Failed to load", e)
        }
        provideContent {
            GlanceTheme { TasksContent(tasks) }
        }
    }

    private suspend fun loadTasks(context: Context): List<WidgetTask> {
        val db = WidgetDatabase.get(context)
        val today = DateUtils.today()
        val tasks = db.taskDao().getUpcomingTasks(today, 4)
        val projects = db.projectDao().getAllProjects().associateBy { it.id }

        return tasks.map { task ->
            val goal = task.goalId?.let { projects[it] }
            val isToday = task.dueDate == today
            val dateLabel = if (isToday || task.dueDate == null) null
            else {
                try {
                    LocalDate.parse(task.dueDate).format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
                } catch (_: Exception) { task.dueDate }
            }
            WidgetTask(
                id = task.id,
                title = task.title,
                goalColor = goal?.color,
                dateLabel = dateLabel,
                isCompleted = task.completedAt != null,
            )
        }
    }
}

private data class WidgetTask(
    val id: String,
    val title: String,
    val goalColor: String?,
    val dateLabel: String?,
    val isCompleted: Boolean,
)

private val TASK_ID_KEY = ActionParameters.Key<String>("task_id")

@Composable
private fun TasksContent(tasks: List<WidgetTask>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(14.dp)
            .background(GlanceTheme.colors.surface)
            .cornerRadius(16.dp),
    ) {
        // Header
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Tasks",
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, color = GlanceTheme.colors.onSurface),
                modifier = GlanceModifier.defaultWeight(),
            )
            // + button to add task
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .background(GlanceTheme.colors.primary)
                    .cornerRadius(14.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center,
            ) {
                Text("+", style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GlanceTheme.colors.onPrimary))
            }
        }

        Spacer(GlanceModifier.height(8.dp))

        if (tasks.isEmpty()) {
            Text(
                "All clear! No upcoming tasks.",
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )
        } else {
            tasks.forEach { task ->
                TaskRow(task)
                Spacer(GlanceModifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun TaskRow(task: WidgetTask) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Checkbox circle — tap to complete
        Box(
            modifier = GlanceModifier
                .size(24.dp)
                .cornerRadius(12.dp)
                .background(
                    if (task.isCompleted) GlanceTheme.colors.primary
                    else GlanceTheme.colors.outline
                )
                .clickable(actionRunCallback<ToggleTaskAction>(
                    actionParametersOf(TASK_ID_KEY to task.id)
                )),
            contentAlignment = Alignment.Center,
        ) {
            if (task.isCompleted) {
                Text("\u2713", style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onPrimary))
            }
        }

        Spacer(GlanceModifier.width(8.dp))

        // Goal color dot
        if (task.goalColor != null) {
            Box(
                modifier = GlanceModifier
                    .size(8.dp)
                    .cornerRadius(4.dp)
                    .background(ColorProvider(android.graphics.Color.parseColor(task.goalColor))),
            ) {}
            Spacer(GlanceModifier.width(6.dp))
        }

        // Task title
        Text(
            task.title,
            style = TextStyle(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (task.isCompleted) GlanceTheme.colors.onSurfaceVariant else GlanceTheme.colors.onSurface,
            ),
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1,
        )

        // Due date label
        if (task.dateLabel != null) {
            Spacer(GlanceModifier.width(4.dp))
            Text(
                task.dateLabel,
                style = TextStyle(fontSize = 10.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )
        }

        Spacer(GlanceModifier.width(4.dp))
    }
}

/** ActionCallback that toggles task completion from the widget. */
class ToggleTaskAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val taskId = parameters[TASK_ID_KEY] ?: return
        withContext(Dispatchers.IO) {
            try {
                val db = WidgetDatabase.get(context)
                val task = db.taskDao().getById(taskId) ?: return@withContext
                if (task.completedAt != null) {
                    db.taskDao().setCompleted(taskId, null)
                } else {
                    db.taskDao().setCompleted(taskId, DateUtils.today())
                }
            } catch (e: Exception) {
                Log.e("ToggleTaskAction", "Failed", e)
            }
        }
        // Refresh widget
        TasksWidget().update(context, glanceId)
    }
}

class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasksWidget()
}
