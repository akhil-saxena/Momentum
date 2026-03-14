package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE dueDate = :date OR (dueDate IS NULL AND completedAt IS NULL) ORDER BY completedAt IS NOT NULL, createdAt DESC")
    fun getTasksForDate(date: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE completedAt IS NULL ORDER BY dueDate ASC, createdAt DESC")
    fun getActiveTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dueDate >= :start AND dueDate <= :end ORDER BY dueDate ASC")
    suspend fun getTasksForRange(start: String, end: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: String): TaskEntity?

    @Upsert
    suspend fun upsert(task: TaskEntity)

    @Query("UPDATE tasks SET completedAt = :completedAt WHERE id = :id")
    suspend fun setCompleted(id: String, completedAt: String?)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM tasks WHERE goalId = :goalId ORDER BY completedAt IS NOT NULL, createdAt DESC")
    suspend fun getTasksForGoal(goalId: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE completedAt IS NOT NULL AND completedAt >= :start AND completedAt <= :end")
    suspend fun getCompletedTasksForDateRange(start: String, end: String): List<TaskEntity>

    @Query("SELECT * FROM tasks")
    suspend fun getAll(): List<TaskEntity>
}
