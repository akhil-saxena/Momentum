package com.momentum.app.engine

import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.dao.LogDao
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Pure Kotlin engine that computes activity streaks for a project.
 *
 * A streak counts consecutive days (walking backwards from today) on which
 * the user logged at least one entry. Rest days (user-configured days off)
 * are skipped without breaking the streak but do not increment it.
 */
object StreakEngine {

    /**
     * Maximum number of days walked backwards from today. Callers use this to size the log
     * window they fetch — anything older can never affect the result.
     */
    const val STREAK_LOOKBACK_DAYS = 60L

    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    /**
     * Parses a JSON-style array string (e.g. "[0,6]") into a set of day-of-week indices.
     * Uses 0=Sunday convention to match the app's rest-day storage format.
     */
    private fun parseRestDays(restDaysJson: String): Set<Int> {
        return try {
            restDaysJson.trim('[', ']').split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    /** Checks whether [date] falls on a user-configured rest day. */
    private fun isRestDay(date: LocalDate, restDayIndices: Set<Int>): Boolean {
        // restDays uses 0=Sunday convention; LocalDate.dayOfWeek: Monday=1..Sunday=7
        val sundayBasedIndex = date.dayOfWeek.value % 7 // Monday=1..Saturday=6, Sunday=0
        return sundayBasedIndex in restDayIndices
    }

    /**
     * Computes the current streak length from pre-fetched daily totals.
     *
     * Walks backwards from today (or yesterday if today has no log and is not a rest day),
     * counting consecutive logged days. Rest days are transparent — they neither break
     * nor extend the streak. Looks back at most 60 days.
     *
     * @param dailyTotals Daily log totals (date + amount) for the project, typically the last 60 days.
     * @param todayStr ISO-8601 date string representing today.
     * @param restDaysJson JSON array string of rest-day indices (0=Sunday, 1=Monday, ..., 6=Saturday).
     * @return The streak length as a count of logged days.
     */
    fun computeFromDailyTotals(
        dailyTotals: List<DailyTotal>,
        todayStr: String,
        restDaysJson: String = "[]",
    ): Int {
        val datesWithLogs = dailyTotals
            .filter { it.total > 0 }
            .map { it.date }
            .toSet()

        val restDayIndices = parseRestDays(restDaysJson)
        var checkDate = LocalDate.parse(todayStr, dateFmt)

        // If today has no log and is not a rest day, start from yesterday
        if (!datesWithLogs.contains(todayStr) && !isRestDay(checkDate, restDayIndices)) {
            checkDate = checkDate.minusDays(1)
        }

        var streak = 0
        for (i in 0 until STREAK_LOOKBACK_DAYS) {
            val dateStr = checkDate.format(dateFmt)
            if (datesWithLogs.contains(dateStr)) {
                streak++
                checkDate = checkDate.minusDays(1)
            } else if (isRestDay(checkDate, restDayIndices)) {
                // Rest days don't break streaks but don't count toward them
                checkDate = checkDate.minusDays(1)
            } else {
                break
            }
        }

        return streak
    }

    /**
     * Convenience suspend function that fetches daily totals from the database and computes the streak.
     *
     * @param projectId The project to compute the streak for.
     * @param logDao DAO used to query the last 60 days of daily totals.
     * @param restDaysJson JSON array string of rest-day indices.
     * @param todayStr ISO-8601 date string representing today (injectable for testing).
     * @return The current streak length.
     */
    suspend fun computeStreak(
        projectId: String,
        logDao: LogDao,
        restDaysJson: String = "[]",
        todayStr: String = LocalDate.now().format(dateFmt),
    ): Int {
        val dailyTotals = logDao.getDailyTotals(projectId, STREAK_LOOKBACK_DAYS.toInt())
        return computeFromDailyTotals(dailyTotals, todayStr, restDaysJson)
    }
}
