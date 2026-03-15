package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE dueDate = :date OR (dueDate IS NULL AND completedAt IS NULL) ORDER BY completedAt IS NOT NULL, createdAt DESC")
    fun getTasksForDate(date: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE completedAt IS NULL AND archivedAt IS NULL ORDER BY dueDate ASC, createdAt DESC")
    fun getActiveTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE archivedAt IS NULL AND (completedAt IS NULL OR completedAt = :today) ORDER BY completedAt IS NOT NULL, dueDate ASC, createdAt DESC")
    fun getActiveAndCompletedToday(today: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE archivedAt IS NOT NULL ORDER BY archivedAt DESC")
    fun getArchivedTasks(): Flow<List<TaskEntity>>

    @Query("SELECT COUNT(*) FROM tasks WHERE archivedAt IS NOT NULL")
    fun getArchivedCount(): Flow<Int>

    @Query("UPDATE tasks SET archivedAt = :date WHERE id = :id")
    suspend fun setArchived(id: String, date: String)

    @Query("UPDATE tasks SET archivedAt = NULL WHERE id = :id")
    suspend fun unarchive(id: String)

    @Query("UPDATE tasks SET archivedAt = :date WHERE completedAt IS NOT NULL AND archivedAt IS NULL")
    suspend fun archiveAllCompleted(date: String)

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

    @Query("SELECT * FROM tasks WHERE goalId = :goalId AND archivedAt IS NULL ORDER BY completedAt IS NOT NULL, createdAt DESC")
    suspend fun getTasksForGoal(goalId: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE completedAt IS NOT NULL AND completedAt >= :start AND completedAt <= :end")
    suspend fun getCompletedTasksForDateRange(start: String, end: String): List<TaskEntity>

    @Query("SELECT * FROM tasks")
    suspend fun getAll(): List<TaskEntity>
}
