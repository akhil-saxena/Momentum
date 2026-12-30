package com.momentum.app.data.repository

import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.util.DateUtils
import com.momentum.app.util.TaskAlertScheduler
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for task lifecycle management.
 *
 * Handles creation, completion, archival, recurrence, and date-range queries for tasks.
 * Recurring task logic creates the next occurrence automatically upon completion.
 */
@Singleton
class TaskRepository @Inject constructor(
    private val taskDao: TaskDao,
    private val projectDao: com.momentum.app.data.dao.ProjectDao,
    private val alertScheduler: TaskAlertScheduler,
) {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    /** Observes tasks for a specific date (plus undated incomplete tasks). */
    fun getTasksForDate(date: String): Flow<List<TaskEntity>> = taskDao.getTasksForDate(date)

    /** Observes all incomplete, non-archived tasks. */
    fun getActiveTasks(): Flow<List<TaskEntity>> = taskDao.getActiveTasks()

    /**
     * Observes tasks that are either still active or were completed today.
     *
     * @param today ISO date string for the current day.
     */
    fun getActiveAndCompletedToday(today: String): Flow<List<TaskEntity>> =
        taskDao.getActiveAndCompletedToday(today)

    /** Retrieves a task by ID. */
    suspend fun getById(id: String): TaskEntity? = taskDao.getById(id)

    /** Creates a new task. */
    suspend fun create(task: TaskEntity) {
        taskDao.upsert(task)
        alertScheduler.schedule(task)
    }

    /** Updates an existing task. */
    suspend fun update(task: TaskEntity) {
        taskDao.upsert(task)
        alertScheduler.schedule(task)
    }

    /** Marks a task as completed with today's date. */
    suspend fun complete(id: String) {
        val now = LocalDate.now().format(dateFmt)
        taskDao.setCompleted(id, now)
        alertScheduler.cancel(id)
    }

    /**
     * Marks a task as incomplete, also clearing any archived status.
     *
     * @param id the task to uncomplete.
     */
    suspend fun uncomplete(id: String) {
        taskDao.setCompleted(id, null)
        taskDao.unarchive(id) // also clear archived status if any
        taskDao.getById(id)?.let { alertScheduler.schedule(it) }
    }

    /** Permanently deletes a task. */
    suspend fun delete(id: String) {
        taskDao.delete(id)
        alertScheduler.cancel(id)
    }

    /**
     * Puts back tasks exactly as they were, alerts included. Used to undo a delete or a move:
     * each task is written with the id and fields it had.
     */
    suspend fun restore(tasks: List<TaskEntity>) {
        tasks.forEach { task ->
            taskDao.upsert(task)
            alertScheduler.schedule(task)
        }
    }

    /**
     * Deletes a task and hands back what was deleted, so the delete can be undone with [restore].
     *
     * @return the task as it was, or null if there was no such task.
     */
    suspend fun deleteForUndo(id: String): TaskEntity? {
        val task = taskDao.getById(id) ?: return null
        delete(id)
        return task
    }

    /**
     * Moves open tasks to [date], keeping each one's time, and re-times their alerts.
     * Tasks that are finished, archived or already due that day are left alone.
     *
     * @return the moved tasks as they were before, for undoing the move with [restore].
     */
    suspend fun moveToDate(ids: List<String>, date: String): List<TaskEntity> {
        val before = ids.mapNotNull { taskDao.getById(it) }
            .filter { com.momentum.app.util.TaskReschedule.canMoveTo(it, date) }
        before.forEach { update(com.momentum.app.util.TaskReschedule.moveTo(it, date)) }
        return before
    }

    /** Soft-archives a task with today's date. */
    suspend fun archive(id: String) {
        taskDao.setArchived(id, DateUtils.today())
        alertScheduler.cancel(id)
    }

    /** Restores an archived task back to the active list. */
    suspend fun unarchive(id: String) {
        taskDao.unarchive(id)
        taskDao.getById(id)?.let { alertScheduler.schedule(it) }
    }

    /** Archives all completed (but not yet archived) tasks at once. */
    /** Saves a hand-arranged order: each task's place is its position in [ids], from 1. */
    suspend fun saveOrder(ids: List<String>) {
        ids.forEachIndexed { index, id -> taskDao.setSortOrder(id, index + 1) }
    }

    suspend fun archiveAllCompleted() = taskDao.archiveAllCompleted(DateUtils.today())

    /** Moves a task to a different goal, or unlinks it. */
    suspend fun updateGoalId(taskId: String, goalId: String?) = taskDao.updateGoalId(taskId, goalId)

    /** Observes all archived tasks. */
    fun getArchivedTasks(): Flow<List<TaskEntity>> = taskDao.getArchivedTasks()

    /**
     * Returns non-archived tasks linked to a specific goal/project.
     *
     * @param goalId the project ID to filter by.
     */
    suspend fun getTasksForGoal(goalId: String): List<TaskEntity> =
        taskDao.getTasksForGoal(goalId)

    suspend fun getTasksDueOn(date: String): List<TaskEntity> =
        taskDao.getTasksDueOn(date)

    /**
     * Returns tasks due within a number of days from the given date.
     *
     * @param afterDate ISO date string marking the start.
     * @param days number of days to look ahead (default 7).
     */
    suspend fun getUpcoming(afterDate: String, days: Int = 7): List<TaskEntity> {
        val endDate = LocalDate.parse(afterDate, dateFmt).plusDays(days.toLong()).format(dateFmt)
        return taskDao.getTasksForRange(afterDate, endDate)
    }

    /**
     * Returns tasks completed within a date range.
     *
     * @param start range start (yyyy-MM-dd), inclusive.
     * @param end range end (yyyy-MM-dd), inclusive.
     */
    suspend fun getCompletedForDateRange(start: String, end: String): List<TaskEntity> =
        taskDao.getCompletedTasksForDateRange(start, end)

    /**
     * Completes a task and, if it is recurring, creates the next occurrence.
     *
     * The next occurrence is only created if the new due date does not exceed
     * the linked project's deadline.
     *
     * @param id the task to complete.
     * @return the newly created next occurrence, or null if the task is not
     *         recurring or the next date would exceed the project's deadline.
     */
    suspend fun completeWithRecurrence(id: String): TaskEntity? {
        val task = taskDao.getById(id) ?: return null
        val today = DateUtils.today()

        // Guard: if already completed, don't create duplicate next task
        if (task.completedAt != null) return null

        // Mark current task complete
        taskDao.setCompleted(id, today)
        alertScheduler.cancel(id)

        // If recurring, create next occurrence (only if within goal deadline)
        if (task.recurring != null && task.recurring != "none") {
            // An unrecognised pattern yields null, which previously still produced a next
            // occurrence — one with no due date, so it never surfaced on a day or alerted.
            val nextDueDate = calculateNextDueDate(task.dueDate, task.recurring) ?: return null

            // Check if next date is past the linked goal's deadline
            if (task.goalId != null) {
                val project = projectDao.getById(task.goalId)
                if (project?.deadline != null && DateUtils.isAfter(nextDueDate, project.deadline)) {
                    return null // Past deadline, don't create next occurrence
                }
            }

            val nextTask = task.copy(
                id = UUID.randomUUID().toString(),
                completedAt = null,
                archivedAt = null,
                dueDate = nextDueDate,
                createdAt = today,
            )
            taskDao.upsert(nextTask)
            alertScheduler.schedule(nextTask)
            return nextTask
        }
        return null
    }

    /**
     * Calculates the next due date based on the recurrence pattern.
     *
     * @param currentDueDate the current due date, or null (uses today as base).
     * @param recurring the recurrence pattern: "daily", "weekly", or "monthly".
     * @return the next due date as an ISO date string, or null for unknown patterns.
     */
    private fun calculateNextDueDate(currentDueDate: String?, recurring: String): String? {
        if (currentDueDate == null) {
            // No due date -- use today as base so next occurrence gets a date
            val base = LocalDate.now()
            return when (recurring) {
                "daily" -> base.plusDays(1).format(dateFmt)
                "weekly" -> base.plusWeeks(1).format(dateFmt)
                "monthly" -> base.plusMonths(1).format(dateFmt)
                else -> null
            }
        }
        return try {
            val date = LocalDate.parse(currentDueDate)
            when (recurring) {
                "daily" -> date.plusDays(1).toString()
                "weekly" -> date.plusWeeks(1).toString()
                "monthly" -> date.plusMonths(1).toString()
                else -> null
            }
        } catch (_: Exception) { null }
    }
}
