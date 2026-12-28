package com.momentum.app.widget

import android.content.Context
import android.content.Intent
import com.momentum.app.data.dao.ProjectDao
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.data.repository.TaskRepository
import com.momentum.app.util.DateUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Copies the current goals and tasks to where the home-screen widgets read them, then tells
 * the widgets to redraw.
 *
 * Widgets run without the app's view models, so they read a snapshot instead of the database.
 * This is the one place that snapshot is written from the database: call [sync] after anything
 * that changes goals, logs or tasks, and when the app goes to the background.
 */
@Singleton
class WidgetSync @Inject constructor(
    @ApplicationContext private val context: Context,
    private val projectRepo: ProjectRepository,
    private val projectDao: ProjectDao,
    private val taskRepo: TaskRepository,
) {
    suspend fun sync() = withContext(Dispatchers.IO) {
        try {
            val goals = projectRepo.getDashboard().map { item ->
                val target = item.project.totalTarget ?: 0.0
                WidgetGoalData(
                    id = item.project.id,
                    name = item.project.name,
                    color = item.project.color,
                    unit = item.project.unit,
                    progress = if (target > 0) (item.totalLogged / target).toFloat().coerceIn(0f, 1f) else 0f,
                    loggedToday = item.loggedToday,
                    totalLogged = item.totalLogged,
                    totalTarget = target,
                    icon = item.project.icon,
                )
            }
            WidgetDataProvider.writeGoals(context, goals)

            val today = DateUtils.today()
            val colors = projectDao.getAllProjects().associate { it.id to it.color }
            // Overdue first, then today, then undated, then upcoming: the Tasks tab's order.
            val tasks = taskRepo.getActiveAndCompletedToday(today).first()
                .sortedWith(
                    compareBy<com.momentum.app.data.model.TaskEntity> {
                        val due = it.dueDate
                        when {
                            due == null -> 2
                            DateUtils.isBefore(due, today) -> 0
                            due == today -> 1
                            else -> 3
                        }
                    }.thenBy { it.dueDate ?: "" },
                )
                .map { task ->
                    WidgetTaskData(
                        id = task.id,
                        title = task.title,
                        goalId = task.goalId,
                        goalColor = task.goalId?.let { colors[it] },
                        dueDate = task.dueDate,
                        isCompleted = task.completedAt != null,
                    )
                }
            WidgetDataProvider.writeTasks(context, tasks)

            context.sendBroadcast(Intent(ACTION_REFRESH).setPackage(context.packageName))
        } catch (_: Exception) {
            // Best effort: a failed snapshot leaves the widgets on their previous data.
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.momentum.goals.WIDGET_REFRESH"
    }
}
