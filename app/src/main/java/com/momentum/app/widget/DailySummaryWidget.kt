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
import androidx.room.Room
import com.momentum.app.MainActivity
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.util.DateUtils
import com.momentum.app.util.TimeOfDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Home screen widget (4x1) that displays a daily summary:
 * total required across active goals, and tasks due today.
 */
class DailySummaryWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadData(context) }

        provideContent {
            GlanceTheme {
                Content(data)
            }
        }
    }

    private suspend fun loadData(context: Context): DailySummaryData {
        try {
            val db = Room.databaseBuilder(context, MomentumDatabase::class.java, "momentum.db")
                .addMigrations(MomentumDatabase.MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()

            val today = DateUtils.today()
            val projects = db.projectDao().getAllProjects()
                .filter { it.archived == 0 }

            var totalRequired = 0.0
            for (project in projects) {
                val totalLogged = db.logDao().getTotalLogged(project.id)
                val loggedToday = db.logDao().getLoggedForDate(project.id, today)
                val milestones = db.milestoneDao().getForProject(project.id)
                val daily = DailyTargetEngine.compute(
                    project, totalLogged, loggedToday, milestones, todayStr = today,
                )
                totalRequired += daily.finalRequired
            }

            val tasksDueToday = db.taskDao().getTasksDueOn(today)
            val tasksDueCount = tasksDueToday.filter { it.completedAt == null }.size

            return DailySummaryData(
                totalRequired = totalRequired,
                goalCount = projects.size,
                tasksDueCount = tasksDueCount,
            )
        } catch (e: Exception) {
            Log.e("DailySummaryWidget", "Failed to load widget data", e)
            return DailySummaryData(totalRequired = 0.0, goalCount = 0, tasksDueCount = 0)
        }
    }
}

private data class DailySummaryData(
    val totalRequired: Double,
    val goalCount: Int,
    val tasksDueCount: Int,
)

@Composable
private fun Content(data: DailySummaryData) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(12.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val timeOfDay = TimeOfDay.current()
        Text(
            text = "${timeOfDay.emoji} ${timeOfDay.greeting}",
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = GlanceTheme.colors.onSurface,
            ),
        )

        Spacer(GlanceModifier.height(2.dp))

        Text(
            text = timeOfDay.motivationalHint,
            style = TextStyle(
                fontSize = 11.sp,
                color = GlanceTheme.colors.onSurfaceVariant,
            ),
        )

        Spacer(GlanceModifier.height(4.dp))

        val logged = DailyTargetEngine.fmtNum(data.totalRequired)
        Text(
            text = "$logged remaining across ${data.goalCount} goals",
            style = TextStyle(
                fontSize = 12.sp,
                color = GlanceTheme.colors.onSurfaceVariant,
            ),
        )

        if (data.tasksDueCount > 0) {
            Spacer(GlanceModifier.height(2.dp))

            Text(
                text = "${data.tasksDueCount} task${if (data.tasksDueCount != 1) "s" else ""} due",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = GlanceTheme.colors.onSurfaceVariant,
                ),
            )
        }
    }
}

/** Broadcast receiver for [DailySummaryWidget]. */
class DailySummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailySummaryWidget()
}
