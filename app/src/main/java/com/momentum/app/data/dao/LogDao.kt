package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.LogEntity
import kotlinx.coroutines.flow.Flow

/** Projection of aggregated daily totals for chart/trend display. */
data class DailyTotal(val date: String, val total: Double)

/** Projection of a per-project aggregate, used to build the dashboard in one query. */
data class ProjectTotal(val projectId: String, val total: Double)

/** Projection of a per-project daily total, used to compute every streak in one query. */
data class ProjectDailyTotal(val projectId: String, val date: String, val total: Double)

/**
 * Data Access Object for [LogEntity].
 *
 * Provides queries for work-log entries including aggregation (totals, daily sums),
 * pagination, and date-range filtering used by charts and dashboards.
 */
@Dao
interface LogDao {
    /**
     * Observes all logs for a project, ordered by date descending.
     *
     * @param projectId the project to query.
     */
    @Query("SELECT * FROM logs WHERE projectId = :projectId ORDER BY date DESC, createdAt DESC")
    fun getLogsForProject(projectId: String): Flow<List<LogEntity>>

    /**
     * Returns the cumulative total amount logged for a project.
     *
     * @param projectId the project to query.
     */
    @Query("SELECT COALESCE(SUM(amount), 0) FROM logs WHERE projectId = :projectId")
    suspend fun getTotalLogged(projectId: String): Double

    /**
     * Returns the total amount logged for a project on a specific date.
     *
     * @param projectId the project to query.
     * @param date ISO date string (yyyy-MM-dd).
     */
    @Query("SELECT COALESCE(SUM(amount), 0) FROM logs WHERE projectId = :projectId AND date = :date")
    suspend fun getLoggedForDate(projectId: String, date: String): Double

    /** Inserts or updates a log entry. */
    @Upsert
    suspend fun upsert(log: LogEntity)

    /** Permanently deletes a log entry by ID. */
    @Query("DELETE FROM logs WHERE id = :id")
    suspend fun delete(id: String)

    /** Deletes all logs for a project. */
    @Query("DELETE FROM logs WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)

    /**
     * Returns a page of log entries for a project, ordered by date descending.
     *
     * @param projectId the project to query.
     * @param limit number of entries per page.
     * @param offset zero-based offset into the result set.
     */
    @Query("SELECT * FROM logs WHERE projectId = :projectId ORDER BY date DESC, createdAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getLogsPaginated(projectId: String, limit: Int, offset: Int): List<LogEntity>

    /**
     * Returns all logs for a project on a specific date.
     *
     * @param projectId the project to query.
     * @param date ISO date string (yyyy-MM-dd).
     */
    @Query("SELECT * FROM logs WHERE projectId = :projectId AND date = :date")
    suspend fun getLogsForDate(projectId: String, date: String): List<LogEntity>

    /** Returns the total number of log entries for a project. */
    @Query("SELECT COUNT(*) FROM logs WHERE projectId = :projectId")
    suspend fun getLogCount(projectId: String): Int

    /** Returns how many different days have at least one log for a project. */
    @Query("SELECT COUNT(DISTINCT date) FROM logs WHERE projectId = :projectId")
    suspend fun getLoggedDayCount(projectId: String): Int

    /** Bulk-inserts multiple log entries (used during import/restore). */
    @Insert
    suspend fun insertAll(logs: List<LogEntity>)

    /**
     * Returns aggregated daily totals for a project, useful for trend charts.
     *
     * @param projectId the project to query.
     * @param limit maximum number of days to return (default 60).
     */
    @Query("SELECT date, SUM(amount) as total FROM logs WHERE projectId = :projectId GROUP BY date ORDER BY date DESC LIMIT :limit")
    suspend fun getDailyTotals(projectId: String, limit: Int = 60): List<DailyTotal>

    /**
     * Returns the total amount logged within a date range for a project.
     *
     * @param projectId the project to query.
     * @param startDate range start (yyyy-MM-dd), inclusive.
     * @param endDate range end (yyyy-MM-dd), inclusive.
     */
    @Query("SELECT COALESCE(SUM(amount), 0) FROM logs WHERE projectId = :projectId AND date >= :startDate AND date <= :endDate")
    suspend fun getTotalLoggedForRange(projectId: String, startDate: String, endDate: String): Double

    /**
     * Retrieves a single log entry by ID.
     *
     * @return the matching [LogEntity], or null if not found.
     */
    @Query("SELECT * FROM logs WHERE id = :id")
    suspend fun getById(id: String): LogEntity?

    /**
     * Updates the amount and note of an existing log entry.
     *
     * @param id the log entry to update.
     * @param amount the new amount value.
     * @param note the new note text.
     * @param updatedAt ISO date string marking the update time.
     */
    @Query("UPDATE logs SET amount = :amount, note = :note, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateLog(id: String, amount: Double, note: String, updatedAt: String)

    /** Returns every log entry in the database (used for backup/export). */
    @Query("SELECT * FROM logs")
    suspend fun getAll(): List<LogEntity>

    /** All daily totals across ALL projects for a date range. */
    @Query("SELECT date, SUM(amount) as total FROM logs WHERE date >= :startDate AND date <= :endDate GROUP BY date ORDER BY date")
    suspend fun getAllDailyTotals(startDate: String, endDate: String): List<DailyTotal>

    /** Daily totals for a specific project within a date range. */
    @Query("SELECT date, SUM(amount) as total FROM logs WHERE projectId = :projectId AND date >= :startDate AND date <= :endDate GROUP BY date ORDER BY date")
    suspend fun getDailyTotalsForRange(projectId: String, startDate: String, endDate: String): List<DailyTotal>

    // ── Dashboard batch queries ─────────────────────────────────────────
    // The dashboard used to issue four queries per goal. These fetch the same data for every
    // goal at once, so building it costs a constant number of queries regardless of goal count.

    /** Cumulative totals for every project, keyed by project ID. */
    @Query("SELECT projectId, COALESCE(SUM(amount), 0) as total FROM logs GROUP BY projectId")
    suspend fun getTotalsByProject(): List<ProjectTotal>

    /** Totals logged on a single date for every project, keyed by project ID. */
    @Query("SELECT projectId, COALESCE(SUM(amount), 0) as total FROM logs WHERE date = :date GROUP BY projectId")
    suspend fun getTotalsByProjectForDate(date: String): List<ProjectTotal>

    /**
     * Per-project daily totals from [startDate] onwards — enough history to compute every
     * project's streak without a query per project.
     */
    @Query(
        "SELECT projectId, date, SUM(amount) as total FROM logs WHERE date >= :startDate " +
            "GROUP BY projectId, date ORDER BY date DESC",
    )
    suspend fun getDailyTotalsByProjectSince(startDate: String): List<ProjectDailyTotal>
}
