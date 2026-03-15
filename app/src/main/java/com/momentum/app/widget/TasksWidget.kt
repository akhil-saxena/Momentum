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
import androidx.glance.material3.GlanceTheme
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.room.Room
import com.momentum.app.MainActivity
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Home screen widget (4x2) that displays up to 5 incomplete tasks due today.
 *
 * Shows a "Tasks Due Today" header followed by task titles. Tapping opens [MainActivity].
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

    private suspend fun loadTasks(context: Context): List<String> {
        try {
            val db = Room.databaseBuilder(context, MomentumDatabase::class.java, "momentum.db")
                .addMigrations(MomentumDatabase.MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()

            val today = DateUtils.today()
            return db.taskDao().getTasksDueOn(today)
                .filter { it.completedAt == null }
                .take(5)
                .map { it.title }
        } catch (e: Exception) {
            Log.e("TasksWidget", "Failed to load widget data", e)
            return emptyList()
        }
    }
}

@Composable
private fun Content(tasks: List<String>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(12.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "Tasks Due Today",
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = GlanceTheme.colors.onSurface,
            ),
        )

        Spacer(GlanceModifier.height(6.dp))

        if (tasks.isEmpty()) {
            Text(
                text = "No tasks due today",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = GlanceTheme.colors.onSurfaceVariant,
                ),
            )
        } else {
            tasks.forEach { title ->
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
                        text = title,
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = GlanceTheme.colors.onSurface,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Broadcast receiver for [TasksWidget]. */
class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasksWidget()
}
