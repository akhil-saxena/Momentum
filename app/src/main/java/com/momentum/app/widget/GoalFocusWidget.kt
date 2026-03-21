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
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.momentum.app.MainActivity
import com.momentum.app.ui.QuickLogActivity
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.engine.StreakEngine
import com.momentum.app.util.DateUtils
import com.momentum.app.util.formatNum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GoalFocusWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        var data: FocusGoalData? = null
        try {
            data = withContext(Dispatchers.IO) { loadData(context) }
        } catch (e: Exception) {
            Log.e("GoalFocusWidget", "Failed to load", e)
        }
        provideContent {
            GlanceTheme { FocusContent(data) }
        }
    }

    private suspend fun loadData(context: Context): FocusGoalData? {
        val db = WidgetDatabase.get(context)
        val today = DateUtils.today()
        // Pick the first active goal (user could configure this later)
        val project = db.projectDao().getAllProjects()
            .filter { it.archived == 0 }
            .firstOrNull() ?: return null

        val totalLogged = db.logDao().getTotalLogged(project.id)
        val loggedToday = db.logDao().getLoggedForDate(project.id, today)
        val milestones = db.milestoneDao().getForProject(project.id)
        val daily = DailyTargetEngine.compute(project, totalLogged, loggedToday, milestones, todayStr = today)
        val progress = if ((project.totalTarget ?: 0.0) > 0) {
            (totalLogged / project.totalTarget!!).toFloat().coerceIn(0f, 1f)
        } else 0f
        val streak = StreakEngine.computeStreak(project.id, db.logDao(), project.restDays ?: "[]", today)

        return FocusGoalData(
            id = project.id,
            name = project.name,
            color = project.color,
            progress = progress,
            progressLabel = if ((project.totalTarget ?: 0.0) > 0) "${formatNum(totalLogged)} / ${formatNum(project.totalTarget!!)} ${project.unit}" else "${formatNum(totalLogged)} ${project.unit}",
            streak = streak,
            todayTarget = "${formatNum(daily.finalRequired)} ${project.unit} today",
        )
    }
}

private data class FocusGoalData(
    val id: String,
    val name: String,
    val color: String,
    val progress: Float,
    val progressLabel: String,
    val streak: Int,
    val todayTarget: String,
)

private val GOAL_ID_KEY = ActionParameters.Key<String>("goal_id")

@Composable
private fun FocusContent(data: FocusGoalData?) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(14.dp)
            .background(GlanceTheme.colors.surface)
            .cornerRadius(16.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (data == null) {
            Text("No goals yet", style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant))
        } else {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        data.name,
                        style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GlanceTheme.colors.onSurface),
                        maxLines = 1,
                    )
                    if (data.streak > 0) {
                        Spacer(GlanceModifier.width(6.dp))
                        Text(
                            "\uD83D\uDD25${data.streak}",
                            style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
                        )
                    }
                }
                Spacer(GlanceModifier.height(4.dp))
                LinearProgressIndicator(
                    progress = data.progress,
                    modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                    color = ColorProvider(android.graphics.Color.parseColor(data.color)),
                    backgroundColor = GlanceTheme.colors.surfaceVariant,
                )
                Spacer(GlanceModifier.height(3.dp))
                Text(
                    data.todayTarget,
                    style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
                )
            }

            Spacer(GlanceModifier.width(10.dp))

            // Log button
            Box(
                modifier = GlanceModifier
                    .height(36.dp)
                    .padding(horizontal = 12.dp)
                    .background(GlanceTheme.colors.primary)
                    .cornerRadius(18.dp)
                    .clickable(
                        actionStartActivity<QuickLogActivity>(
                            actionParametersOf(GOAL_ID_KEY to data.id)
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Log",
                    style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, color = GlanceTheme.colors.onPrimary),
                )
            }
        }
    }
}

class GoalFocusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GoalFocusWidget()
}
