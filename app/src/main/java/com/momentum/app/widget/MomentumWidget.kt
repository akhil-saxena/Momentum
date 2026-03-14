package com.momentum.app.widget

import android.content.Context
import android.content.Intent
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
import androidx.room.Room
import com.momentum.app.MainActivity
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MomentumWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadWidgetData(context) }

        provideContent {
            WidgetContent(data)
        }
    }

    private suspend fun loadWidgetData(context: Context): List<WidgetGoal> {
        val db = Room.databaseBuilder(context, MomentumDatabase::class.java, "momentum.db")
            .fallbackToDestructiveMigration()
            .build()

        val today = DateUtils.today()
        val projects = db.projectDao().getAllProjects()
            .filter { it.archived == 0 }
            .take(3)

        return projects.map { project ->
            val totalLogged = db.logDao().getTotalLogged(project.id)
            val loggedToday = db.logDao().getLoggedForDate(project.id, today)
            val milestones = db.milestoneDao().getForProject(project.id)
            val daily = DailyTargetEngine.compute(
                project, totalLogged, loggedToday, milestones, todayStr = today,
            )
            val progress = if ((project.totalTarget ?: 0.0) > 0) {
                (totalLogged / project.totalTarget!!).toFloat().coerceIn(0f, 1f)
            } else 0f

            WidgetGoal(
                name = project.name,
                color = project.color,
                progress = progress,
                message = "Achieve %.1f %s today".format(daily.finalRequired, project.unit),
            )
        }
    }
}

private data class WidgetGoal(
    val name: String,
    val color: String,
    val progress: Float,
    val message: String,
)

@Composable
private fun WidgetContent(goals: List<WidgetGoal>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(12.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "Momentum",
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = GlanceTheme.colors.onSurface,
            ),
        )

        Spacer(GlanceModifier.height(8.dp))

        if (goals.isEmpty()) {
            Text(
                text = "No active goals",
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )
        } else {
            goals.forEach { goal ->
                WidgetGoalRow(goal)
                Spacer(GlanceModifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun WidgetGoalRow(goal: WidgetGoal) {
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = goal.name,
                style = TextStyle(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = GlanceTheme.colors.onSurface,
                ),
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(
                text = "${(goal.progress * 100).toInt()}%",
                style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )
        }

        // Simple progress bar using Box
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(4.dp)
                .background(GlanceTheme.colors.surfaceVariant),
        ) {
            // Glance doesn't support fractional width easily, so show the percentage as text
        }

        Text(
            text = goal.message,
            style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
        )
    }
}

class MomentumWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MomentumWidget()
}
