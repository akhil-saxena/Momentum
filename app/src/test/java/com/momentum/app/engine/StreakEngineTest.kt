package com.momentum.app.engine

import com.momentum.app.data.dao.DailyTotal
import org.junit.Assert.assertEquals
import org.junit.Test

class StreakEngineTest {

    @Test
    fun `zero streak when no logs`() {
        val result = StreakEngine.computeFromDailyTotals(
            dailyTotals = emptyList(),
            todayStr = "2026-03-14",
        )
        assertEquals(0, result)
    }

    @Test
    fun `streak of 3 for consecutive days`() {
        val dailyTotals = listOf(
            DailyTotal(date = "2026-03-14", total = 1.0),
            DailyTotal(date = "2026-03-13", total = 2.0),
            DailyTotal(date = "2026-03-12", total = 1.5),
        )
        val result = StreakEngine.computeFromDailyTotals(
            dailyTotals = dailyTotals,
            todayStr = "2026-03-14",
        )
        assertEquals(3, result)
    }

    @Test
    fun `streak breaks on gap`() {
        val dailyTotals = listOf(
            DailyTotal(date = "2026-03-14", total = 1.0),
            DailyTotal(date = "2026-03-13", total = 1.0),
            DailyTotal(date = "2026-03-11", total = 1.0),
        )
        val result = StreakEngine.computeFromDailyTotals(
            dailyTotals = dailyTotals,
            todayStr = "2026-03-14",
        )
        assertEquals(2, result)
    }

    @Test
    fun `streak starts from yesterday if today has no log`() {
        val dailyTotals = listOf(
            DailyTotal(date = "2026-03-13", total = 1.0),
            DailyTotal(date = "2026-03-12", total = 1.0),
            DailyTotal(date = "2026-03-11", total = 1.0),
        )
        val result = StreakEngine.computeFromDailyTotals(
            dailyTotals = dailyTotals,
            todayStr = "2026-03-14",
        )
        assertEquals(3, result)
    }

    @Test
    fun `zero amount days do not count`() {
        val dailyTotals = listOf(
            DailyTotal(date = "2026-03-14", total = 1.0),
            DailyTotal(date = "2026-03-13", total = 0.0),
        )
        val result = StreakEngine.computeFromDailyTotals(
            dailyTotals = dailyTotals,
            todayStr = "2026-03-14",
        )
        assertEquals(1, result)
    }

    @Test
    fun `rest days do not break streak`() {
        // 2026-03-16 is Monday, 2026-03-15 is Sunday, 2026-03-14 is Saturday, 2026-03-13 is Friday
        val dailyTotals = listOf(
            DailyTotal(date = "2026-03-16", total = 1.0),
            DailyTotal(date = "2026-03-14", total = 1.0),
            DailyTotal(date = "2026-03-13", total = 1.0),
        )
        val result = StreakEngine.computeFromDailyTotals(
            dailyTotals = dailyTotals,
            todayStr = "2026-03-16",
            restDaysJson = "[0]",
        )
        assertEquals(3, result)
    }

    @Test
    fun `rest days with no rest config still break streak`() {
        // Same data as above but without rest day config — Sunday gap breaks the streak
        val dailyTotals = listOf(
            DailyTotal(date = "2026-03-16", total = 1.0),
            DailyTotal(date = "2026-03-14", total = 1.0),
            DailyTotal(date = "2026-03-13", total = 1.0),
        )
        val result = StreakEngine.computeFromDailyTotals(
            dailyTotals = dailyTotals,
            todayStr = "2026-03-16",
            restDaysJson = "[]",
        )
        assertEquals(1, result)
    }
}
