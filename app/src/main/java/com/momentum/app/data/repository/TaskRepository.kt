package com.momentum.app.data.repository

import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.TaskEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val taskDao: TaskDao,
) {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    fun getTasksForDate(date: String): Flow<List<TaskEntity>> = taskDao.getTasksForDate(date)

    fun getActiveTasks(): Flow<List<TaskEntity>> = taskDao.getActiveTasks()

    suspend fun create(task: TaskEntity) = taskDao.upsert(task)

    suspend fun update(task: TaskEntity) = taskDao.upsert(task)

    suspend fun complete(id: String) {
        val now = LocalDate.now().format(dateFmt)
        taskDao.setCompleted(id, now)
    }

    suspend fun uncomplete(id: String) = taskDao.setCompleted(id, null)

    suspend fun delete(id: String) = taskDao.delete(id)

    suspend fun getTasksForGoal(goalId: String): List<TaskEntity> =
        taskDao.getTasksForGoal(goalId)

    suspend fun getUpcoming(afterDate: String, days: Int = 7): List<TaskEntity> {
        val endDate = LocalDate.parse(afterDate, dateFmt).plusDays(days.toLong()).format(dateFmt)
        return taskDao.getTasksForRange(afterDate, endDate)
    }

    suspend fun getCompletedForDateRange(start: String, end: String): List<TaskEntity> =
        taskDao.getCompletedTasksForDateRange(start, end)
}
