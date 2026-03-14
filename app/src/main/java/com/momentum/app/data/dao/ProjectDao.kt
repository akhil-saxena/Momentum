package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.ProjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE archived = 0 ORDER BY createdAt DESC")
    fun getActiveProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getById(id: String): ProjectEntity?

    @Upsert
    suspend fun upsert(project: ProjectEntity)

    @Query("UPDATE projects SET archived = 1 WHERE id = :id")
    suspend fun archive(id: String)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    suspend fun getAllProjects(): List<ProjectEntity>

    @Query("SELECT COUNT(*) FROM projects WHERE archived = 0")
    suspend fun getActiveProjectCount(): Int

    @Query("UPDATE projects SET confettiShown = :shown WHERE id = :id")
    suspend fun setConfettiShown(id: String, shown: Int)
}
