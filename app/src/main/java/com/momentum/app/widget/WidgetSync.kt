package com.momentum.app.widget

import com.momentum.app.util.NoteFormat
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
 * Copies the current goals, tasks and today's habits to where the home-screen widgets read them, then tells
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
    private val habitDao: com.momentum.app.data.dao.HabitDao,
    private val noteDao: com.momentum.app.data.dao.NoteDao,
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
            // The same order as the Tasks tab, importance and dragged order included.
            val tasks = taskRepo.getActiveAndCompletedToday(today).first()
                .sortedWith(com.momentum.app.util.TaskOrder.comparator(today))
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

            // Habits that apply today, with today's count and the current streak.
            val day = java.time.LocalDate.now()
            val habits = habitDao.getAll().filter { it.archivedAt == null }.mapNotNull { habit ->
                val start = runCatching { java.time.LocalDate.parse(habit.startDate) }.getOrDefault(day)
                if (!com.momentum.app.engine.HabitEngine.isScheduled(habit.days, start, day)) return@mapNotNull null
                val logs = habitDao.getLogsFor(habit.id)
                val done = logs.filter { it.count >= habit.targetCount }
                    .mapNotNull { runCatching { java.time.LocalDate.parse(it.date) }.getOrNull() }.toSet()
                WidgetHabitData(
                    id = habit.id, name = habit.name, color = habit.color, icon = habit.icon,
                    count = logs.firstOrNull { it.date == day.toString() }?.count ?: 0,
                    target = habit.targetCount,
                    streak = com.momentum.app.engine.HabitEngine.stats(habit.days, start, done, day).currentStreak,
                )
            }
            WidgetDataProvider.writeHabits(context, habits)

            WidgetDataProvider.writeNotes(context, noteRows(noteDao.getAllNotes().filter { it.archivedAt == null }))

            context.sendBroadcast(Intent(ACTION_REFRESH).setPackage(context.packageName))
        } catch (_: Exception) {
            // Best effort: a failed snapshot leaves the widgets on their previous data.
        }
    }

    companion object {
        /** How many notes the widget carries; it scrolls, but a snapshot need not hold them all. */
        private const val MAX_NOTES = 30

        /** Notes as widget rows: pinned first, then most recently changed. */
        internal fun noteRows(notes: List<com.momentum.app.data.model.NoteEntity>): List<WidgetNoteData> =
            notes.sortedWith(compareByDescending<com.momentum.app.data.model.NoteEntity> { it.pinned }.thenByDescending { it.updatedAt })
                .take(MAX_NOTES)
                .map { note ->
                    val lines = NoteFormat.preview(note.body).lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val steps = com.momentum.app.util.Checklist.parse(note.checklist)
                    val untitled = note.title.isBlank()
                    WidgetNoteData(
                        id = note.id,
                        title = if (untitled) lines.firstOrNull() ?: steps.firstOrNull()?.text ?: "Untitled" else note.title,
                        // An untitled note has already used its first line as the title.
                        preview = (if (untitled) lines.drop(1) else lines).joinToString(" "),
                        detail = if (steps.isEmpty()) "" else "${steps.count { it.done }}/${steps.size}",
                    )
                }

        const val ACTION_REFRESH = "com.momentum.goals.WIDGET_REFRESH"
    }
}
