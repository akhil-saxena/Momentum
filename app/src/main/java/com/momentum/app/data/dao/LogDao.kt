package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.LogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LogDao {
    @Query("SELECT * FROM logs WHERE projectId = :projectId ORDER BY date DESC, createdAt DESC")
    fun getLogsForProject(projectId: String): Flow<List<LogEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM logs WHERE projectId = :projectId")
    suspend fun getTotalLogged(projectId: String): Double

    @Query("SELECT COALESCE(SUM(amount), 0) FROM logs WHERE projectId = :projectId AND date = :date")
    suspend fun getLoggedForDate(projectId: String, date: String): Double

    @Upsert
    suspend fun upsert(log: LogEntity)

    @Query("DELETE FROM logs WHERE id = :id")
    suspend fun delete(id: String)
}
