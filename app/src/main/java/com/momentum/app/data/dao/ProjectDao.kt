package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.ProjectEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for [ProjectEntity].
 *
 * Provides CRUD operations and queries for projects, including filtering
 * by active/archived status and confetti-shown state.
 */
@Dao
interface ProjectDao {
    @Query("UPDATE projects SET sortOrder = :order WHERE id = :id")
    suspend fun setSortOrder(id: String, order: Int)

    /** Active goals in the order they were dragged into; ones never dragged come first, newest first. */
    @Query("SELECT * FROM projects WHERE archived = 0 ORDER BY sortOrder, createdAt DESC")
    fun getActiveProjects(): Flow<List<ProjectEntity>>

    /**
     * Retrieves a single project by its ID.
     *
     * @param id the project's unique identifier.
     * @return the matching [ProjectEntity], or null if not found.
     */
    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getById(id: String): ProjectEntity?

    /** Inserts or updates a project. */
    @Upsert
    suspend fun upsert(project: ProjectEntity)

    /**
     * Soft-archives a project so it no longer appears on the dashboard.
     *
     * @param id the project to archive.
     */
    @Query("UPDATE projects SET archived = 1 WHERE id = :id")
    suspend fun archive(id: String)

    /**
     * Permanently deletes a project.
     *
     * @param id the project to delete.
     */
    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun delete(id: String)

    /** Returns all projects (active and archived), ordered newest first. */
    @Query("SELECT * FROM projects ORDER BY sortOrder, createdAt DESC")
    suspend fun getAllProjects(): List<ProjectEntity>

    /** Returns the number of non-archived projects. */
    @Query("SELECT COUNT(*) FROM projects WHERE archived = 0")
    suspend fun getActiveProjectCount(): Int

    /**
     * Marks whether the completion confetti animation has been shown for a project.
     *
     * @param id the project to update.
     * @param shown 1 if confetti was shown, 0 to reset.
     */
    @Query("UPDATE projects SET confettiShown = :shown WHERE id = :id")
    suspend fun setConfettiShown(id: String, shown: Int)
}
