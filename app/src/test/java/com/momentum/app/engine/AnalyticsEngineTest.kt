package com.momentum.app.engine

import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.model.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class AnalyticsEngineTest {

    // Helper to create a minimal ProjectDashboardItem
    private fun project(
        name: String = "Test",
        totalLogged: Double = 50.0,
        streak: Int = 5,
        requiredToday: Double = 2.0,
        loggedToday: Double = 2.0,
        totalTarget: Double? = 100.0,
        color: String = "#E88D9B",
    ) = ProjectDashboardItem(
        project = ProjectEntity(
            id = name, name = name, icon = "target", color = color,
            totalTarget = totalTarget, startDate = "2026-01-01", unit = "units",
            createdAt = "2026-01-01T00:00:00",
        ),
        totalLogged = totalLogged,
        loggedToday = loggedToday,
        plannedToday = 0.0,
        streak = streak,
        health = ProjectHealth.ON_TRACK,
        requiredToday = requiredToday,
        requiredMessage = "",
    )


    @Test
    fun `goal strength ignores days outside the supplied data window`() {
        // Callers fetch 90 days of totals. A goal started years ago should not be scored against
        // hundreds of unknown days that would read as "missed".
        val today = "2026-03-20"
        val totals = (0..29).map {
            DailyTotal(LocalDate.parse(today).minusDays(it.toLong()).toString(), 2.0)
        }

        val recent = AnalyticsEngine.computeGoalStrength(totals, today, startDate = "2026-02-19")
        val ancient = AnalyticsEngine.computeGoalStrength(totals, today, startDate = "2019-01-01")

        assertEquals(recent.strengthPercent, ancient.strengthPercent)
        assertTrue("consistent logging should score strongly, was ${ancient.strengthPercent}", ancient.strengthPercent > 50)
    }

    @Test
    fun `goal strength survives a malformed start date`() {
        val strength = AnalyticsEngine.computeGoalStrength(emptyList(), "2026-03-20", startDate = "not-a-date")
        assertEquals(0, strength.strengthPercent)
    }







    @Test
    fun `daily trend fills missing dates with zero`() {
        val dailyTotals = listOf(DailyTotal("2026-03-20", 5.0))
        val result = AnalyticsEngine.computeDailyTrend(dailyTotals, dailyTarget = 2.0, daysBack = 7, todayStr = "2026-03-20")
        assertEquals(7, result.size)
        assertEquals(5.0, result.last().logged, 0.01)
        assertEquals(0.0, result.first().logged, 0.01)
        assertEquals(2.0, result.first().targetPace!!, 0.01)
    }

    @Test
    fun `goal stats with no data returns zeros`() {
        val result = AnalyticsEngine.computeGoalStats(emptyList(), "2026-03-20", null)
        assertEquals(0, result.consistencyPercent)
        assertEquals(0, result.totalDaysActive)
    }

    @Test
    fun `goal stats computes consistency correctly`() {
        val dailyTotals = listOf(
            DailyTotal("2026-03-18", 5.0),
            DailyTotal("2026-03-19", 3.0),
            DailyTotal("2026-03-20", 2.0),
        )
        val result = AnalyticsEngine.computeGoalStats(dailyTotals, "2026-03-20", "2026-03-18")
        assertEquals(100, result.consistencyPercent) // 3 out of 3 days
        assertEquals(3, result.totalDaysActive)
    }
}
