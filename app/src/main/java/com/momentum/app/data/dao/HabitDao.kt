package com.momentum.app.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.momentum.app.data.model.HabitEntity
import com.momentum.app.data.model.HabitLogEntity
import kotlinx.coroutines.flow.Flow

/** Data access for habits and their per-day completion counts. */
@Dao
interface HabitDao {
    /** Observes active habits, oldest first so the list order is stable. */
    @Query("UPDATE habits SET sortOrder = :order WHERE id = :id")
    suspend fun setSortOrder(id: String, order: Int)

    /** Active habits in the order they were dragged into; ones never dragged come first, oldest first. */
    @Query("SELECT * FROM habits WHERE archivedAt IS NULL ORDER BY sortOrder, createdAt, name")
    fun observeActive(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE archivedAt IS NOT NULL ORDER BY archivedAt DESC")
    fun observeArchived(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id")
    fun observeById(id: String): Flow<HabitEntity?>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getById(id: String): HabitEntity?

    @Query("SELECT * FROM habits")
    suspend fun getAll(): List<HabitEntity>

    @Upsert
    suspend fun upsert(habit: HabitEntity)

    @Query("UPDATE habits SET archivedAt = :date WHERE id = :id")
    suspend fun setArchived(id: String, date: String?)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: String)

    /** Observes every habit's logs from [fromDate] on; one query feeds all the streaks. */
    @Query("SELECT * FROM habit_logs WHERE date >= :fromDate")
    fun observeLogsSince(fromDate: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY date")
    fun observeLogsFor(habitId: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId")
    suspend fun getLogsFor(habitId: String): List<HabitLogEntity>

    /** Every habit's count for one day. */
    @Query("SELECT * FROM habit_logs WHERE date = :date")
    suspend fun getLogsOn(date: String): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND date = :date")
    suspend fun getLog(habitId: String, date: String): HabitLogEntity?

    @Query("SELECT * FROM habit_logs")
    suspend fun getAllLogs(): List<HabitLogEntity>

    @Upsert
    suspend fun upsertLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND date = :date")
    suspend fun deleteLog(habitId: String, date: String)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
    suspend fun deleteLogsFor(habitId: String)
}
