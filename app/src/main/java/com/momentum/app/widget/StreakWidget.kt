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
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.room.Room
import com.momentum.app.MainActivity
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.engine.StreakEngine
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Home screen widget (2x1) that displays the highest streak across all active goals.
 *
 * Shows the streak count prominently, the label "day streak", and the goal name.
 * Tapping opens [MainActivity] with the goal_id extra for the streak goal.
 */
class StreakWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadData(context) }

        provideContent {
            GlanceTheme {
                Content(data)
            }
        }
    }

    private suspend fun loadData(context: Context): StreakData {
        try {
            val db = Room.databaseBuilder(context, MomentumDatabase::class.java, "momentum.db")
                .addMigrations(MomentumDatabase.MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()

            val today = DateUtils.today()
            val projects = db.projectDao().getAllProjects()
                .filter { it.archived == 0 }

            var bestStreak = 0
            var bestGoalName = ""
            var bestGoalId = ""

            for (project in projects) {
                val streak = StreakEngine.computeStreak(
                    projectId = project.id,
                    logDao = db.logDao(),
                    restDaysJson = project.restDays ?: "[]",
                    todayStr = today,
                )
                if (streak > bestStreak) {
                    bestStreak = streak
                    bestGoalName = project.name
                    bestGoalId = project.id
                }
            }

            return StreakData(
                streak = bestStreak,
                goalName = bestGoalName,
                goalId = bestGoalId,
            )
        } catch (e: Exception) {
            Log.e("StreakWidget", "Failed to load widget data", e)
            return StreakData(streak = 0, goalName = "", goalId = "")
        }
    }
}

private data class StreakData(
    val streak: Int,
    val goalName: String,
    val goalId: String,
)

private val GOAL_ID_KEY = ActionParameters.Key<String>("goal_id")

@Composable
private fun Content(data: StreakData) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(12.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(
                actionStartActivity<MainActivity>(
                    actionParametersOf(GOAL_ID_KEY to data.goalId)
                )
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "\uD83D\uDD25 ${data.streak}",
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                color = GlanceTheme.colors.primary,
            ),
        )

        Text(
            text = "day streak",
            style = TextStyle(
                fontSize = 13.sp,
                color = GlanceTheme.colors.onSurfaceVariant,
            ),
        )

        if (data.goalName.isNotEmpty()) {
            Spacer(GlanceModifier.height(4.dp))

            Text(
                text = data.goalName,
                style = TextStyle(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = GlanceTheme.colors.onSurface,
                ),
                maxLines = 1,
            )
        }
    }
}

/** Broadcast receiver for [StreakWidget]. */
class StreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StreakWidget()
}
