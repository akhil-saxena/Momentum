package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.LogEntity
import kotlinx.coroutines.flow.Flow

data class DailyTotal(val date: String, val total: Double)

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

    @Query("SELECT * FROM logs WHERE projectId = :projectId ORDER BY date DESC, createdAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getLogsPaginated(projectId: String, limit: Int, offset: Int): List<LogEntity>

    @Query("SELECT * FROM logs WHERE projectId = :projectId AND date = :date")
    suspend fun getLogsForDate(projectId: String, date: String): List<LogEntity>

    @Query("SELECT COUNT(*) FROM logs WHERE projectId = :projectId")
    suspend fun getLogCount(projectId: String): Int

    @Insert
    suspend fun insertAll(logs: List<LogEntity>)

    @Query("SELECT date, SUM(amount) as total FROM logs WHERE projectId = :projectId GROUP BY date ORDER BY date DESC LIMIT :limit")
    suspend fun getDailyTotals(projectId: String, limit: Int = 60): List<DailyTotal>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM logs WHERE projectId = :projectId AND date >= :startDate AND date <= :endDate")
    suspend fun getTotalLoggedForRange(projectId: String, startDate: String, endDate: String): Double

    @Query("SELECT * FROM logs WHERE id = :id")
    suspend fun getById(id: String): LogEntity?

    @Query("UPDATE logs SET amount = :amount, note = :note, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateLog(id: String, amount: Double, note: String, updatedAt: String)

    @Query("SELECT * FROM logs")
    suspend fun getAll(): List<LogEntity>
}
