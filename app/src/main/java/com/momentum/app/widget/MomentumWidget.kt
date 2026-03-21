package com.momentum.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.util.Log
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Home screen widget that displays the user's top 3 active goals with progress bars.
 *
 * Built with Jetpack Glance. Each goal row shows the name, overall completion percentage,
 * a progress bar, and the adaptive daily target message from [DailyTargetEngine].
 * A "+" button on each row launches [QuickLogActivity] for instant logging.
 *
 * The widget opens a standalone Room database connection (not shared with the app process)
 * because Glance widgets run in a separate process context.
 */
class MomentumWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        var data: List<WidgetGoal> = emptyList()
        var error: String? = null
        try {
            data = withContext(Dispatchers.IO) { loadWidgetData(context) }
        } catch (e: Exception) {
            Log.e("MomentumWidget", "Widget load failed", e)
            error = "Tap to open Momentum"
        }
        val updatedAt = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

        provideContent {
            GlanceTheme {
                WidgetContent(data, updatedAt, error)
            }
        }
    }

    private suspend fun loadWidgetData(context: Context): List<WidgetGoal> {
        val db = WidgetDatabase.get(context)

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

            val streak = StreakEngine.computeStreak(
                projectId = project.id,
                logDao = db.logDao(),
                restDaysJson = project.restDays ?: "[]",
                todayStr = today,
            )

            WidgetGoal(
                id = project.id,
                name = project.name,
                color = project.color,
                progress = progress,
                streak = streak,
                message = "Achieve %.1f %s today".format(daily.finalRequired, project.unit),
            )
        }
    }

    companion object {
        /**
         * Refreshes all placed instances of the Momentum widget on the home screen.
         *
         * @param context the context used to access [GlanceAppWidgetManager]
         */
        suspend fun refreshAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(MomentumWidget::class.java)
            ids.forEach { id ->
                MomentumWidget().update(context, id)
            }
        }
    }
}

/** Lightweight data holder for a single goal row in the widget. */
private data class WidgetGoal(
    val id: String,
    val name: String,
    val color: String,
    val progress: Float,
    val streak: Int,
    val message: String,
)

private val GOAL_ID_KEY = ActionParameters.Key<String>("goal_id")

@Composable
private fun WidgetContent(goals: List<WidgetGoal>, updatedAt: String, error: String? = null) {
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

        if (error != null) {
            Text(
                text = "Something went wrong",
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.error),
            )
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = error,
                style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )
        } else if (goals.isEmpty()) {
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

        Spacer(GlanceModifier.defaultWeight())

        Text(
            text = "Last updated: $updatedAt",
            style = TextStyle(fontSize = 10.sp, color = GlanceTheme.colors.onSurfaceVariant),
        )
    }
}

@Composable
private fun WidgetGoalRow(goal: WidgetGoal) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(
                    actionStartActivity<MainActivity>(
                        actionParametersOf(GOAL_ID_KEY to goal.id)
                    )
                ),
        ) {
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
                if (goal.streak > 0) {
                    Text(
                        text = "\uD83D\uDD25${goal.streak}",
                        style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
                    )
                    Spacer(GlanceModifier.width(4.dp))
                }
                Text(
                    text = "${(goal.progress * 100).toInt()}%",
                    style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
                )
            }

            Spacer(GlanceModifier.height(2.dp))

            LinearProgressIndicator(
                progress = goal.progress,
                modifier = GlanceModifier.fillMaxWidth(),
                color = ColorProvider(android.graphics.Color.parseColor(goal.color)),
                backgroundColor = GlanceTheme.colors.surfaceVariant,
            )

            Spacer(GlanceModifier.height(2.dp))

            Text(
                text = goal.message,
                style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )
        }

        Spacer(GlanceModifier.width(8.dp))

        // Quick log button
        Box(
            modifier = GlanceModifier
                .height(28.dp)
                .padding(horizontal = 8.dp)
                .background(GlanceTheme.colors.primary)
                .clickable(
                    actionStartActivity<QuickLogActivity>(
                        actionParametersOf(GOAL_ID_KEY to goal.id)
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Log",
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = GlanceTheme.colors.onPrimary,
                ),
            )
        }
    }
}

/** Broadcast receiver that triggers widget updates on system events and custom refresh intents. */
class MomentumWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MomentumWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.momentum.app.WIDGET_REFRESH") {
            MainScope().launch {
                MomentumWidget.refreshAll(context)
            }
        }
    }
}
