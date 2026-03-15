package com.momentum.app.data.repository

import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val taskDao: TaskDao,
    private val projectDao: com.momentum.app.data.dao.ProjectDao,
) {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    fun getTasksForDate(date: String): Flow<List<TaskEntity>> = taskDao.getTasksForDate(date)

    fun getActiveTasks(): Flow<List<TaskEntity>> = taskDao.getActiveTasks()

    fun getActiveAndCompletedToday(today: String): Flow<List<TaskEntity>> =
        taskDao.getActiveAndCompletedToday(today)

    suspend fun create(task: TaskEntity) = taskDao.upsert(task)

    suspend fun update(task: TaskEntity) = taskDao.upsert(task)

    suspend fun complete(id: String) {
        val now = LocalDate.now().format(dateFmt)
        taskDao.setCompleted(id, now)
    }

    suspend fun uncomplete(id: String) {
        taskDao.setCompleted(id, null)
        taskDao.unarchive(id) // also clear archived status if any
    }

    suspend fun delete(id: String) = taskDao.delete(id)

    suspend fun archive(id: String) = taskDao.setArchived(id, DateUtils.today())

    suspend fun unarchive(id: String) = taskDao.unarchive(id)

    suspend fun archiveAllCompleted() = taskDao.archiveAllCompleted(DateUtils.today())

    fun getArchivedTasks(): Flow<List<TaskEntity>> = taskDao.getArchivedTasks()

    suspend fun getTasksForGoal(goalId: String): List<TaskEntity> =
        taskDao.getTasksForGoal(goalId)

    suspend fun getUpcoming(afterDate: String, days: Int = 7): List<TaskEntity> {
        val endDate = LocalDate.parse(afterDate, dateFmt).plusDays(days.toLong()).format(dateFmt)
        return taskDao.getTasksForRange(afterDate, endDate)
    }

    suspend fun getCompletedForDateRange(start: String, end: String): List<TaskEntity> =
        taskDao.getCompletedTasksForDateRange(start, end)

    suspend fun completeWithRecurrence(id: String): TaskEntity? {
        val task = taskDao.getById(id) ?: return null
        val today = DateUtils.today()

        // Guard: if already completed, don't create duplicate next task
        if (task.completedAt != null) return null

        // Mark current task complete
        taskDao.setCompleted(id, today)

        // If recurring, create next occurrence (only if within goal deadline)
        if (task.recurring != null && task.recurring != "none") {
            val nextDueDate = calculateNextDueDate(task.dueDate, task.recurring)

            // Check if next date is past the linked goal's deadline
            if (nextDueDate != null && task.goalId != null) {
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
            return nextTask
        }
        return null
    }

    private fun calculateNextDueDate(currentDueDate: String?, recurring: String): String? {
        if (currentDueDate == null) {
            // No due date — use today as base so next occurrence gets a date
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
