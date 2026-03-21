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
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.momentum.app.MainActivity
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.engine.StreakEngine
import com.momentum.app.util.DateUtils
import com.momentum.app.util.TimeOfDay
import com.momentum.app.util.formatNum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DailyDashboardWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        var data: DashboardData? = null
        try {
            data = withContext(Dispatchers.IO) { loadData(context) }
        } catch (e: Exception) {
            Log.e("DailyDashboard", "Failed to load", e)
        }
        provideContent {
            GlanceTheme { DashboardContent(data) }
        }
    }

    private suspend fun loadData(context: Context): DashboardData {
        val db = WidgetDatabase.get(context)
        val today = DateUtils.today()
        val projects = db.projectDao().getAllProjects()
            .filter { it.archived == 0 }
            .take(3)

        val goals = projects.map { project ->
            val totalLogged = db.logDao().getTotalLogged(project.id)
            val loggedToday = db.logDao().getLoggedForDate(project.id, today)
            val milestones = db.milestoneDao().getForProject(project.id)
            val daily = DailyTargetEngine.compute(project, totalLogged, loggedToday, milestones, todayStr = today)
            val progress = if ((project.totalTarget ?: 0.0) > 0) {
                (totalLogged / project.totalTarget!!).toFloat().coerceIn(0f, 1f)
            } else 0f
            val streak = StreakEngine.computeStreak(project.id, db.logDao(), project.restDays ?: "[]", today)

            DashboardGoal(
                name = project.name,
                color = project.color,
                progress = progress,
                streak = streak,
                todayMessage = "${formatNum(daily.finalRequired)} ${project.unit} today",
            )
        }

        val tasksDue = db.taskDao().getUpcomingTasks(today, 100)
            .filter { it.completedAt == null }
            .size

        return DashboardData(goals = goals, tasksDueCount = tasksDue)
    }
}

private data class DashboardData(
    val goals: List<DashboardGoal>,
    val tasksDueCount: Int,
)

private data class DashboardGoal(
    val name: String,
    val color: String,
    val progress: Float,
    val streak: Int,
    val todayMessage: String,
)

@Composable
private fun DashboardContent(data: DashboardData?) {
    val timeOfDay = TimeOfDay.current()
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(14.dp)
            .background(GlanceTheme.colors.surface)
            .cornerRadius(16.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        // Header
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${timeOfDay.emoji} ${timeOfDay.greeting}",
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, color = GlanceTheme.colors.onSurface),
                modifier = GlanceModifier.defaultWeight(),
            )
            if (data != null && data.tasksDueCount > 0) {
                Box(
                    modifier = GlanceModifier
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .background(GlanceTheme.colors.primary)
                        .cornerRadius(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${data.tasksDueCount} task${if (data.tasksDueCount != 1) "s" else ""}",
                        style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.onPrimary),
                    )
                }
            }
        }

        Spacer(GlanceModifier.height(8.dp))

        if (data == null) {
            Text("Tap to open Momentum", style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant))
        } else if (data.goals.isEmpty()) {
            Text("No active goals yet", style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant))
        } else {
            data.goals.forEach { goal ->
                GoalRow(goal)
                Spacer(GlanceModifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun GoalRow(goal: DashboardGoal) {
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                goal.name,
                style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, color = GlanceTheme.colors.onSurface),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1,
            )
            if (goal.streak > 0) {
                Text(
                    "\uD83D\uDD25${goal.streak}",
                    style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
                )
                Spacer(GlanceModifier.width(6.dp))
            }
            Text(
                "${(goal.progress * 100).toInt()}%",
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.onSurfaceVariant),
            )
        }
        Spacer(GlanceModifier.height(3.dp))
        LinearProgressIndicator(
            progress = goal.progress,
            modifier = GlanceModifier.fillMaxWidth().height(4.dp),
            color = ColorProvider(android.graphics.Color.parseColor(goal.color)),
            backgroundColor = GlanceTheme.colors.surfaceVariant,
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            goal.todayMessage,
            style = TextStyle(fontSize = 10.sp, color = GlanceTheme.colors.onSurfaceVariant),
        )
    }
}

class DailyDashboardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyDashboardWidget()
}
