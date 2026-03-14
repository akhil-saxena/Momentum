package com.momentum.app.engine

import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.dao.LogDao
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object StreakEngine {

    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    private fun parseRestDays(restDaysJson: String): Set<Int> {
        return try {
            restDaysJson.trim('[', ']').split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun isRestDay(date: LocalDate, restDayIndices: Set<Int>): Boolean {
        // restDays uses 0=Sunday convention; LocalDate.dayOfWeek: Monday=1..Sunday=7
        val sundayBasedIndex = date.dayOfWeek.value % 7 // Monday=1..Saturday=6, Sunday=0
        return sundayBasedIndex in restDayIndices
    }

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
        for (i in 0 until 60) {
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

    suspend fun computeStreak(
        projectId: String,
        logDao: LogDao,
        restDaysJson: String = "[]",
        todayStr: String = LocalDate.now().format(dateFmt),
    ): Int {
        val dailyTotals = logDao.getDailyTotals(projectId, 60)
        return computeFromDailyTotals(dailyTotals, todayStr, restDaysJson)
    }
}
