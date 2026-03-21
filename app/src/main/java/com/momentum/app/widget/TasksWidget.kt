package com.momentum.app.widget

import android.content.Context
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
import androidx.glance.unit.ColorProvider
import com.momentum.app.MainActivity

class TasksWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val tasks = WidgetDataProvider.readTasks(context).take(5)
        provideContent { GlanceTheme { TasksContent(tasks) } }
    }
}

@Composable
private fun TasksContent(tasks: List<WidgetTaskData>) {
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(12.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Tasks", style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, color = GlanceTheme.colors.onSurface), modifier = GlanceModifier.defaultWeight())
            Text("${tasks.size}", style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.primary))
        }
        Spacer(GlanceModifier.height(8.dp))

        if (tasks.isEmpty()) {
            Text("All clear!", style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant))
        } else {
            tasks.forEach { task ->
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Checkbox indicator
                    Box(
                        modifier = GlanceModifier.size(18.dp)
                            .background(if (task.isCompleted) GlanceTheme.colors.primary else GlanceTheme.colors.outline),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (task.isCompleted) Text("\u2713", style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onPrimary))
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    if (task.goalColor != null) {
                        Box(modifier = GlanceModifier.size(6.dp).background(ColorProvider(android.graphics.Color.parseColor(task.goalColor)))) {}
                        Spacer(GlanceModifier.width(6.dp))
                    }
                    Text(
                        task.title,
                        style = TextStyle(fontSize = 12.sp, color = if (task.isCompleted) GlanceTheme.colors.onSurfaceVariant else GlanceTheme.colors.onSurface),
                        modifier = GlanceModifier.defaultWeight(),
                        maxLines = 1,
                    )
                    if (task.dueDate != null) {
                        Spacer(GlanceModifier.width(4.dp))
                        Text(task.dueDate, style = TextStyle(fontSize = 9.sp, color = GlanceTheme.colors.onSurfaceVariant))
                    }
                }
            }
        }
    }
}

class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasksWidget()
}
