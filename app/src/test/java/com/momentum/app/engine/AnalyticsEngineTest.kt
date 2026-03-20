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
    fun `productivity score is 0 with no data`() {
        val score = AnalyticsEngine.computeProductivityScore(emptyList(), emptyList(), "2026-03-20")
        assertEquals(0, score.score)
    }

    @Test
    fun `productivity score factors in consistency and streak`() {
        val today = LocalDate.parse("2026-03-20")
        val dailyTotals = (0 until 30).map { i ->
            DailyTotal(today.minusDays(i.toLong()).toString(), 1.0)
        }
        val projects = listOf(project(streak = 30, requiredToday = 2.0, loggedToday = 2.0))
        val score = AnalyticsEngine.computeProductivityScore(dailyTotals, projects, "2026-03-20")
        assertTrue("Score should be high with perfect consistency and streak", score.score >= 80)
    }

    @Test
    fun `weekly trend returns correct number of weeks`() {
        val dailyTotals = listOf(
            DailyTotal("2026-03-18", 5.0),
            DailyTotal("2026-03-11", 3.0),
        )
        val result = AnalyticsEngine.computeWeeklyTrend(dailyTotals, weeksBack = 4, todayStr = "2026-03-20")
        assertEquals(4, result.size)
    }

    @Test
    fun `goal distribution percentages sum to 1`() {
        val projects = listOf(
            project(name = "A", totalLogged = 60.0, color = "#FF0000"),
            project(name = "B", totalLogged = 40.0, color = "#00FF00"),
        )
        val result = AnalyticsEngine.computeGoalDistribution(projects)
        assertEquals(2, result.size)
        val totalPct = result.sumOf { it.percentage.toDouble() }
        assertEquals(1.0, totalPct, 0.01)
        assertEquals(0.6f, result[0].percentage, 0.01f)
    }

    @Test
    fun `goal distribution is empty with no logged data`() {
        val result = AnalyticsEngine.computeGoalDistribution(emptyList())
        assertTrue(result.isEmpty())
    }

    @Test
    fun `day of week distribution returns 7 entries`() {
        val dailyTotals = listOf(
            DailyTotal("2026-03-16", 5.0), // Monday
            DailyTotal("2026-03-17", 3.0), // Tuesday
        )
        val result = AnalyticsEngine.computeDayOfWeekDistribution(dailyTotals)
        assertEquals(7, result.size)
        assertTrue(result.first().avgLogged >= 0)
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
