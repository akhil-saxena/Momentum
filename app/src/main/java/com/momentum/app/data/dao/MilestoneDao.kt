package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.MilestoneEntity

/**
 * Data Access Object for [MilestoneEntity].
 *
 * Manages milestone checkpoints within projects, including CRUD operations
 * and status transitions (e.g. pending -> reached).
 */
@Dao
interface MilestoneDao {
    /**
     * Returns all milestones for a project, ordered by target date ascending.
     *
     * @param projectId the project whose milestones to retrieve.
     */
    @Query("SELECT * FROM milestones WHERE projectId = :projectId ORDER BY date ASC")
    suspend fun getForProject(projectId: String): List<MilestoneEntity>

    /** Inserts or updates a milestone. */
    @Upsert
    suspend fun upsert(milestone: MilestoneEntity)

    /** Permanently deletes a milestone by ID. */
    @Query("DELETE FROM milestones WHERE id = :id")
    suspend fun delete(id: String)

    /** Deletes all milestones for a project. */
    @Query("DELETE FROM milestones WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)

    /**
     * Updates the status of a milestone (e.g. "pending", "reached", "missed").
     *
     * @param id the milestone to update.
     * @param status the new status value.
     */
    @Query("UPDATE milestones SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    /** Returns every milestone in the database (used for backup/export). */
    @Query("SELECT * FROM milestones")
    suspend fun getAll(): List<MilestoneEntity>
}
