package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.TimerSessionEntity

@Dao
interface TimerDao {
    @Query("SELECT * FROM timer_sessions WHERE endTime IS NULL LIMIT 1")
    suspend fun getActiveSession(): TimerSessionEntity?

    @Insert
    suspend fun insert(session: TimerSessionEntity)

    @Query("UPDATE timer_sessions SET endTime = :endTime, durationMinutes = :duration WHERE id = :id")
    suspend fun stop(id: String, endTime: String, duration: Double)

    @Query("SELECT * FROM timer_sessions WHERE projectId = :projectId ORDER BY startTime DESC LIMIT :limit")
    suspend fun getRecentSessions(projectId: String, limit: Int = 10): List<TimerSessionEntity>

    @Query("SELECT * FROM timer_sessions")
    suspend fun getAll(): List<TimerSessionEntity>
}
