package com.momentum.app.engine

import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.data.model.ProjectEntity
import org.junit.Assert.*
import org.junit.Test

class MilestoneEngineTest {

    private val testProject = ProjectEntity(
        id = "p1",
        name = "Test",
        totalTarget = 100.0,
        startDate = "2026-03-01",
        deadline = "2026-03-31",
        unit = "hours",
        createdAt = "2026-03-01",
    )

    @Test
    fun `completes milestone when totalLogged meets target percent`() {
        val milestone = MilestoneEntity(
            id = "m1",
            projectId = "p1",
            name = "Halfway",
            date = "2026-03-20",
            targetPercent = 50.0,
        )

        val result = MilestoneEngine.evaluate(
            milestones = listOf(milestone),
            totalLogged = 55.0,
            project = testProject,
            todayStr = "2026-03-14",
        )

        assertEquals("completed", result.milestones[0].status)
        assertTrue(result.justCompleted)
    }

    @Test
    fun `milestone with no resolvable target stays pending`() {
        val milestone = MilestoneEntity(
            id = "m0",
            projectId = "p1",
            name = "No target",
            date = "2026-03-20",
            targetPercent = null,
            targetUnits = null,
        )

        val result = MilestoneEngine.evaluate(
            milestones = listOf(milestone),
            totalLogged = 0.0,
            project = testProject,
            todayStr = "2026-03-14",
        )

        assertEquals("pending", result.milestones[0].status)
        assertFalse("target-less milestone must not fire the completion confetti", result.justCompleted)
    }

    @Test
    fun `percent milestone on a project with no total stays pending`() {
        val milestone = MilestoneEntity(
            id = "m0b",
            projectId = "p1",
            name = "Halfway",
            date = "2026-03-20",
            targetPercent = 50.0,
        )

        val result = MilestoneEngine.evaluate(
            milestones = listOf(milestone),
            totalLogged = 5.0,
            project = testProject.copy(totalTarget = null),
            todayStr = "2026-03-14",
        )

        assertEquals("pending", result.milestones[0].status)
        assertFalse(result.justCompleted)
    }

    @Test
    fun `marks milestone missed when date has passed`() {
        val milestone = MilestoneEntity(
            id = "m2",
            projectId = "p1",
            name = "Early check",
            date = "2026-03-10",
            targetPercent = 50.0,
        )

        val result = MilestoneEngine.evaluate(
            milestones = listOf(milestone),
            totalLogged = 10.0,
            project = testProject,
            todayStr = "2026-03-15",
        )

        assertEquals("missed", result.milestones[0].status)
    }

    @Test
    fun `leaves pending milestone unchanged when not yet met`() {
        val milestone = MilestoneEntity(
            id = "m3",
            projectId = "p1",
            name = "Halfway",
            date = "2026-03-20",
            targetPercent = 50.0,
        )

        val result = MilestoneEngine.evaluate(
            milestones = listOf(milestone),
            totalLogged = 30.0,
            project = testProject,
            todayStr = "2026-03-14",
        )

        assertEquals("pending", result.milestones[0].status)
        assertFalse(result.justCompleted)
    }

    @Test
    fun `skips already completed milestones`() {
        val milestone = MilestoneEntity(
            id = "m4",
            projectId = "p1",
            name = "Done one",
            date = "2026-03-10",
            targetPercent = 50.0,
            status = "completed",
        )

        val result = MilestoneEngine.evaluate(
            milestones = listOf(milestone),
            totalLogged = 55.0,
            project = testProject,
            todayStr = "2026-03-14",
        )

        assertEquals("completed", result.milestones[0].status)
        assertFalse(result.justCompleted)
    }

    @Test
    fun `uses targetUnits when targetPercent is null`() {
        val milestone = MilestoneEntity(
            id = "m5",
            projectId = "p1",
            name = "Units milestone",
            date = "2026-03-25",
            targetPercent = null,
            targetUnits = 40.0,
        )

        val result = MilestoneEngine.evaluate(
            milestones = listOf(milestone),
            totalLogged = 40.0,
            project = testProject,
            todayStr = "2026-03-14",
        )

        assertEquals("completed", result.milestones[0].status)
        assertTrue(result.justCompleted)
    }

    @Test
    fun `milestone health computes days left and required per day`() {
        val milestone = MilestoneEntity(
            id = "m6",
            projectId = "p1",
            name = "Health check",
            date = "2026-03-24",
            targetPercent = 50.0,
        )

        val health = MilestoneEngine.computeHealth(
            milestone = milestone,
            totalTarget = 100.0,
            totalLogged = 20.0,
            todayStr = "2026-03-14",
        )

        assertEquals(50.0, health.targetAmount, 0.001)
        assertEquals(20.0, health.currentAmount, 0.001)
        assertEquals(10L, health.daysLeft)
        assertEquals(3.0, health.requiredPerDay, 0.001)
    }

    @Test
    fun `milestone health 100 percent when already met`() {
        val milestone = MilestoneEntity(
            id = "m7",
            projectId = "p1",
            name = "Exceeded",
            date = "2026-03-24",
            targetPercent = 50.0,
        )

        val health = MilestoneEngine.computeHealth(
            milestone = milestone,
            totalTarget = 100.0,
            totalLogged = 60.0,
            todayStr = "2026-03-14",
        )

        assertEquals(100.0, health.currentPercent, 0.001)
        assertEquals(0.0, health.requiredPerDay, 0.001)
    }
}
