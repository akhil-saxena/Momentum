package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.TaskEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for [TaskEntity].
 *
 * Provides queries for task lifecycle management including creation, completion,
 * archival, and date-range filtering.
 */
@Dao
interface TaskDao {
    /**
     * Observes non-archived tasks for a specific date, including undated incomplete tasks.
     * Completed tasks sort after incomplete ones.
     *
     * @param date ISO date string (yyyy-MM-dd).
     */
    @Query(
        "SELECT * FROM tasks WHERE archivedAt IS NULL AND " +
            "(dueDate = :date OR (dueDate IS NULL AND completedAt IS NULL)) " +
            "ORDER BY completedAt IS NOT NULL, createdAt DESC",
    )
    fun getTasksForDate(date: String): Flow<List<TaskEntity>>

    /** Observes all incomplete, non-archived tasks ordered by due date. */
    @Query("SELECT * FROM tasks WHERE completedAt IS NULL AND archivedAt IS NULL ORDER BY dueDate ASC, createdAt DESC")
    fun getActiveTasks(): Flow<List<TaskEntity>>

    /**
     * Observes non-archived tasks that are either incomplete or were completed today.
     * Useful for showing today's task list with recently-checked-off items still visible.
     *
     * @param today ISO date string for the current day.
     */
    @Query("SELECT * FROM tasks WHERE archivedAt IS NULL AND (completedAt IS NULL OR completedAt = :today) ORDER BY dueDate ASC, createdAt DESC")
    fun getActiveAndCompletedToday(today: String): Flow<List<TaskEntity>>

    /** Observes all archived tasks, most recently archived first. */
    @Query("SELECT * FROM tasks WHERE archivedAt IS NOT NULL ORDER BY archivedAt DESC")
    fun getArchivedTasks(): Flow<List<TaskEntity>>

    /** Observes the count of archived tasks. */
    @Query("SELECT COUNT(*) FROM tasks WHERE archivedAt IS NOT NULL")
    fun getArchivedCount(): Flow<Int>

    /**
     * Soft-archives a task by setting its archived date.
     *
     * @param id the task to archive.
     * @param date ISO date string when the task was archived.
     */
    @Query("UPDATE tasks SET sortOrder = :order WHERE id = :id")
    suspend fun setSortOrder(id: String, order: Int)

    @Query("UPDATE tasks SET archivedAt = :date WHERE id = :id")
    suspend fun setArchived(id: String, date: String)

    /** Removes a task from the archive. */
    @Query("UPDATE tasks SET archivedAt = NULL WHERE id = :id")
    suspend fun unarchive(id: String)

    /**
     * Archives all completed (but not yet archived) tasks at once.
     *
     * @param date ISO date string to stamp as the archived date.
     */
    @Query("UPDATE tasks SET archivedAt = :date WHERE completedAt IS NOT NULL AND archivedAt IS NULL")
    suspend fun archiveAllCompleted(date: String)

    /**
     * Returns non-archived tasks whose due date falls within the given range (inclusive).
     *
     * Archived tasks are excluded so they stop appearing as dots on the calendar grid and in
     * the day-detail sheet after the user has archived them.
     *
     * @param start range start (yyyy-MM-dd).
     * @param end range end (yyyy-MM-dd).
     */
    @Query("SELECT * FROM tasks WHERE archivedAt IS NULL AND dueDate >= :start AND dueDate <= :end ORDER BY dueDate ASC")
    suspend fun getTasksForRange(start: String, end: String): List<TaskEntity>

    /**
     * Retrieves a single task by ID.
     *
     * @return the matching [TaskEntity], or null if not found.
     */
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: String): TaskEntity?

    /** Inserts or updates a task. */
    @Upsert
    suspend fun upsert(task: TaskEntity)

    /**
     * Sets or clears a task's completion timestamp.
     *
     * @param id the task to update.
     * @param completedAt ISO date string, or null to mark as incomplete.
     */
    @Query("UPDATE tasks SET completedAt = :completedAt WHERE id = :id")
    suspend fun setCompleted(id: String, completedAt: String?)

    /** Updates the goal a task is linked to. Pass null to unlink. */
    @Query("UPDATE tasks SET goalId = :goalId WHERE id = :id")
    suspend fun updateGoalId(id: String, goalId: String?)

    /** Permanently deletes a task. */
    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: String)

    /** Deletes all tasks linked to a project. */
    @Query("DELETE FROM tasks WHERE goalId = :goalId")
    suspend fun deleteForGoal(goalId: String)

    /**
     * Returns non-archived tasks linked to a specific goal/project.
     *
     * @param goalId the project ID to filter by.
     */
    @Query("SELECT * FROM tasks WHERE goalId = :goalId AND archivedAt IS NULL ORDER BY completedAt IS NOT NULL, createdAt DESC")
    suspend fun getTasksForGoal(goalId: String): List<TaskEntity>

    /**
     * Returns tasks completed within a date range, useful for weekly/monthly reports.
     *
     * @param start range start (yyyy-MM-dd).
     * @param end range end (yyyy-MM-dd).
     */
    @Query("SELECT * FROM tasks WHERE completedAt IS NOT NULL AND completedAt >= :start AND completedAt <= :end")
    suspend fun getCompletedTasksForDateRange(start: String, end: String): List<TaskEntity>

    /**
     * Returns all non-archived tasks due on a specific date.
     *
     * @param date ISO date string (yyyy-MM-dd).
     */
    @Query("SELECT * FROM tasks WHERE archivedAt IS NULL AND dueDate = :date")
    suspend fun getTasksDueOn(date: String): List<TaskEntity>

    /**
     * Returns upcoming incomplete, non-archived tasks due on or after the given date.
     *
     * @param date ISO date string (yyyy-MM-dd) — typically today.
     * @param limit maximum number of tasks to return.
     */
    @Query("SELECT * FROM tasks WHERE dueDate >= :date AND completedAt IS NULL AND archivedAt IS NULL ORDER BY dueDate ASC LIMIT :limit")
    suspend fun getUpcomingTasks(date: String, limit: Int = 5): List<TaskEntity>

    /** Returns every task in the database (used for backup/export). */
    @Query("SELECT * FROM tasks")
    suspend fun getAll(): List<TaskEntity>
}
