package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.MilestoneEntity

@Dao
interface MilestoneDao {
    @Query("SELECT * FROM milestones WHERE projectId = :projectId ORDER BY date ASC")
    suspend fun getForProject(projectId: String): List<MilestoneEntity>

    @Upsert
    suspend fun upsert(milestone: MilestoneEntity)

    @Query("DELETE FROM milestones WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE milestones SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("SELECT * FROM milestones")
    suspend fun getAll(): List<MilestoneEntity>
}
