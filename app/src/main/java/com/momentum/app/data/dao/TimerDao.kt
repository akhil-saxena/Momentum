package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.TimerSessionEntity

/**
 * Data Access Object for [TimerSessionEntity].
 *
 * Manages stopwatch timer sessions, including starting, stopping,
 * and retrieving recent sessions per project.
 */
@Dao
interface TimerDao {
    /**
     * Returns the currently active (not yet stopped) timer session, if any.
     * At most one session can be active at a time.
     */
    @Query("SELECT * FROM timer_sessions WHERE endTime IS NULL LIMIT 1")
    suspend fun getActiveSession(): TimerSessionEntity?

    /** Starts a new timer session by inserting a record with a null [TimerSessionEntity.endTime]. */
    @Insert
    suspend fun insert(session: TimerSessionEntity)

    /**
     * Stops an active timer session by recording its end time and computed duration.
     *
     * @param id the session to stop.
     * @param endTime ISO timestamp when the timer was stopped.
     * @param duration total elapsed duration in minutes.
     */
    @Query("UPDATE timer_sessions SET endTime = :endTime, durationMinutes = :duration WHERE id = :id")
    suspend fun stop(id: String, endTime: String, duration: Double)

    /**
     * Returns recent completed and active sessions for a project.
     *
     * @param projectId the project to query.
     * @param limit maximum number of sessions to return (default 10).
     */
    @Query("SELECT * FROM timer_sessions WHERE projectId = :projectId ORDER BY startTime DESC LIMIT :limit")
    suspend fun getRecentSessions(projectId: String, limit: Int = 10): List<TimerSessionEntity>

    /** Returns every timer session in the database (used for backup/export). */
    @Query("SELECT * FROM timer_sessions")
    suspend fun getAll(): List<TimerSessionEntity>

    /** Deletes all timer sessions for a project (used when a goal is deleted). */
    @Query("DELETE FROM timer_sessions WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}
