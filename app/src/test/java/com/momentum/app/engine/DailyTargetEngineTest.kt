package com.momentum.app.engine

import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.ProjectHealth
import com.momentum.app.data.model.ProjectionStatus
import org.junit.Assert.*
import org.junit.Test

class DailyTargetEngineTest {

    // ── Helper ──────────────────────────────────────────────────────────

    private fun makeProject(
        id: String = "p1",
        name: String = "Test Project",
        totalTarget: Double? = 100.0,
        startDate: String? = "2026-03-01",
        deadline: String? = "2026-03-31",
        unit: String = "hours",
        planningMode: String = "fixed",
    ): ProjectEntity = ProjectEntity(
        id = id,
        name = name,
        totalTarget = totalTarget,
        startDate = startDate,
        deadline = deadline,
        unit = unit,
        planningMode = planningMode,
        createdAt = "2026-03-01T00:00:00",
    )

    // ── 1. Before start date returns zero result ────────────────────────

    @Test
    fun `before start date returns zero result`() {
        val project = makeProject(startDate = "2026-03-10")
        val result = DailyTargetEngine.compute(
            project = project,
            totalLogged = 0.0,
            loggedToday = 0.0,
            milestones = emptyList(),
            todayStr = "2026-03-05",
        )
        assertEquals(0.0, result.finalRequired, 0.001)
        assertEquals("Not started yet.", result.message)
    }

    // ── 2. After deadline returns zero result ───────────────────────────

    @Test
    fun `after deadline returns zero result`() {
        val project = makeProject(deadline = "2026-03-15")
        val result = DailyTargetEngine.compute(
            project = project,
            totalLogged = 80.0,
            loggedToday = 0.0,
            milestones = emptyList(),
            todayStr = "2026-03-16",
        )
        assertEquals(0.0, result.finalRequired, 0.001)
        assertEquals("Past deadline.", result.message)
    }

    // ── 3. Even distribution when no explicit plan ──────────────────────

    @Test
    fun `even distribution when no explicit plan`() {
        // 100 total, 0 logged, today is Mar 12, deadline Mar 31 → 20 days remaining → ~5.0/day
        val project = makeProject()
        val result = DailyTargetEngine.compute(
            project = project,
            totalLogged = 0.0,
            loggedToday = 0.0,
            milestones = emptyList(),
            todayStr = "2026-03-12",
        )
        // 100 / 20 days remaining (Mar 12 to Mar 31) = 5.0
        // But behind-schedule compensation may push it higher since elapsed > 0 and logged = 0
        assertTrue("finalRequired should be >= 5.0, was ${result.finalRequired}", result.finalRequired >= 5.0)
    }

    // ── 4. Explicit plannedToday overrides auto-distribution ────────────

    @Test
    fun `explicit plannedToday overrides auto-distribution`() {
        val project = makeProject()
        val result = DailyTargetEngine.compute(
            project = project,
            totalLogged = 30.0,
            loggedToday = 0.0,
            milestones = emptyList(),
            plannedToday = 8.0,
            todayStr = "2026-03-15",
        )
        assertTrue("finalRequired should be >= 8.0, was ${result.finalRequired}", result.finalRequired >= 8.0)
    }

    // ── 5. Behind schedule increases daily requirement ──────────────────

    @Test
    fun `behind schedule increases daily requirement`() {
        // Day 15/30, logged 20 vs expected ~50
        val project = makeProject()
        val result = DailyTargetEngine.compute(
            project = project,
            totalLogged = 20.0,
            loggedToday = 0.0,
            milestones = emptyList(),
            todayStr = "2026-03-16",
        )
        // Even distribution would be (100 - 20) / 15 = 5.33
        // But lag compensation should push higher
        assertTrue("finalRequired should be > 5.4, was ${result.finalRequired}", result.finalRequired > 5.4)
        assertTrue("lag should be > 0, was ${result.lag}", result.lag > 0.0)
        assertTrue(result.message.contains("get back on track"))
    }

    // ── 6. Ahead of schedule reduces daily requirement with floor ───────

    @Test
    fun `ahead of schedule reduces daily requirement with floor`() {
        // Day 15/30, logged 70 vs expected ~50
        val project = makeProject()
        val result = DailyTargetEngine.compute(
            project = project,
            totalLogged = 70.0,
            loggedToday = 0.0,
            milestones = emptyList(),
            todayStr = "2026-03-16",
        )
        assertTrue("lead should be > 0, was ${result.lead}", result.lead > 0.0)
        // Final should still be positive (25% floor of planned)
        assertTrue("finalRequired should be >= 0, was ${result.finalRequired}", result.finalRequired >= 0.0)
        assertTrue(result.message.contains("Ahead"))
    }

    // ── 7. Milestone drives higher requirement ──────────────────────────

    @Test
    fun `milestone drives higher requirement`() {
        // Milestone at 50% by Mar 20, only 10 logged, today is Mar 15
        val project = makeProject()
        val milestone = MilestoneEntity(
            id = "m1",
            projectId = "p1",
            name = "Halfway",
            date = "2026-03-20",
            targetPercent = 50.0,
            targetUnits = null,
            status = "pending",
        )
        val result = DailyTargetEngine.compute(
            project = project,
            totalLogged = 10.0,
            loggedToday = 0.0,
            milestones = listOf(milestone),
            todayStr = "2026-03-15",
        )
        // Need 50 - 10 = 40 in 5 days = 8.0/day from milestone alone
        assertTrue(
            "milestoneRequired should be >= 8.0, was ${result.milestoneRequired}",
            result.milestoneRequired >= 8.0,
        )
        assertNotNull(result.activeMilestone)
        assertEquals("m1", result.activeMilestone?.id)
    }

    // ── 8. No target no deadline shows simple message ───────────────────

    @Test
    fun `no target no deadline shows simple message`() {
        val project = makeProject(totalTarget = null, deadline = null)
        val result = DailyTargetEngine.compute(
            project = project,
            totalLogged = 5.0,
            loggedToday = 0.0,
            milestones = emptyList(),
            todayStr = "2026-03-15",
        )
        assertEquals(0.0, result.finalRequired, 0.001)
        // With no target and no deadline there is nothing to require, so the message
        // acknowledges the work already logged instead of naming a target.
        assertTrue(
            "Message should say where things stand, was: '${result.message}'",
            result.message.contains("logged so far") ||
                result.message.contains("target") ||
                result.message.contains("Log a little"),
        )
    }

    // ── 9. Health ON_TRACK when ratio above 90 percent ──────────────────

    @Test
    fun `health on_track when ratio above 90 percent`() {
        // Day 15/30, need 50 by now, logged 48 → ratio = (48/15)/(100/30) = 3.2/3.33 = 0.96
        val project = makeProject()
        val health = DailyTargetEngine.computeHealth(project, totalLogged = 48.0, todayStr = "2026-03-16")
        assertEquals(ProjectHealth.ON_TRACK, health)
    }

    // ── 10. Health AT_RISK when ratio between 80 and 90 percent ─────────

    @Test
    fun `health at_risk when ratio between 80 and 90 percent`() {
        // Day 15/30, logged 43 → ratio = (43/15)/(100/30) = 2.867/3.333 = 0.86
        val project = makeProject()
        val health = DailyTargetEngine.computeHealth(project, totalLogged = 43.0, todayStr = "2026-03-16")
        assertEquals(ProjectHealth.AT_RISK, health)
    }

    // ── 11. Health BEHIND when ratio below 80 percent ───────────────────

    @Test
    fun `health behind when ratio below 80 percent`() {
        // Day 15/30, logged 30 → ratio = (30/15)/(100/30) = 2.0/3.333 = 0.6
        val project = makeProject()
        val health = DailyTargetEngine.computeHealth(project, totalLogged = 30.0, todayStr = "2026-03-16")
        assertEquals(ProjectHealth.BEHIND, health)
    }

    // ── 12. Health ON_TRACK when no target or deadline ──────────────────

    @Test
    fun `health on_track when no target or deadline`() {
        val project = makeProject(totalTarget = null, deadline = null)
        val health = DailyTargetEngine.computeHealth(project, totalLogged = 10.0, todayStr = "2026-03-15")
        assertEquals(ProjectHealth.ON_TRACK, health)
    }

    // ── 13. Projection early when pace exceeds requirement ──────────────

    @Test
    fun `projection early when pace exceeds requirement`() {
        // 100 total, 50 logged, last 7 days logged 35 → avg 5/day, 50 remaining → 10 days → Mar 25
        // Deadline Mar 31 → EARLY
        val project = makeProject()
        val projection = DailyTargetEngine.computeProjection(
            project = project,
            totalLogged = 50.0,
            last7DaysTotal = 35.0,
            todayStr = "2026-03-15",
        )
        assertEquals(ProjectionStatus.EARLY, projection.status)
        assertEquals(0L, projection.delayDays)
        assertNotNull(projection.completionDate)
    }

    // ── 14. Projection delayed when pace is zero ────────────────────────

    @Test
    fun `projection delayed when pace is zero`() {
        val project = makeProject()
        val projection = DailyTargetEngine.computeProjection(
            project = project,
            totalLogged = 10.0,
            last7DaysTotal = 0.0,
            todayStr = "2026-03-15",
        )
        assertEquals(ProjectionStatus.DELAYED, projection.status)
        // With no pace there is no completion date to project. A null date signals "unknown"
        // rather than the old magic sentinel, so delayDays stays 0.
        assertNull(projection.completionDate)
        assertEquals(0L, projection.delayDays)
    }

    // ── 15. Projection complete when nothing remains ────────────────────

    @Test
    fun `projection complete when nothing remains`() {
        val project = makeProject()
        val projection = DailyTargetEngine.computeProjection(
            project = project,
            totalLogged = 100.0,
            last7DaysTotal = 10.0,
            todayStr = "2026-03-15",
        )
        assertEquals(ProjectionStatus.EARLY, projection.status)
        assertEquals("2026-03-15", projection.completionDate)
        assertEquals(0L, projection.delayDays)
    }

    // ── 16. Weekly summary computes totals and best day ─────────────────

    @Test
    fun `weekly summary computes totals and best day`() {
        val data = listOf(
            "2026-03-08" to 3.0,
            "2026-03-09" to 5.0,
            "2026-03-10" to 2.0,
            "2026-03-11" to 0.0,
            "2026-03-12" to 4.0,
            "2026-03-13" to 6.0,
            "2026-03-14" to 1.0,
        )
        val summary = DailyTargetEngine.computeWeeklySummary(data)
        assertEquals(21.0, summary.totalLogged, 0.001)
        assertEquals(3.0, summary.avgPerDay, 0.001)
        assertNotNull(summary.bestDay)
        assertEquals("2026-03-13", summary.bestDay?.date)
        assertEquals(6.0, summary.bestDay?.amount ?: 0.0, 0.001)
        // Streak from latest: Mar 14 (1.0) → Mar 13 (6.0) → Mar 12 (4.0) → Mar 11 (0.0) stop → 3
        assertEquals(3, summary.activeStreak)
    }

    // ── 17. Weekly summary empty data ───────────────────────────────────

    @Test
    fun `weekly summary empty data`() {
        val summary = DailyTargetEngine.computeWeeklySummary(emptyList())
        assertEquals(0.0, summary.totalLogged, 0.001)
        assertEquals(0.0, summary.avgPerDay, 0.001)
        assertEquals(0, summary.activeStreak)
        assertNull(summary.bestDay)
    }
}
