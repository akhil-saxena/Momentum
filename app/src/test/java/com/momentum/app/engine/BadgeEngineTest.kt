package com.momentum.app.engine

import com.momentum.app.data.model.BadgeStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BadgeEngineTest {

    @Test
    fun `first log badge earned with 1 total log`() {
        val stats = BadgeStats(totalLogs = 1, streak = 0, projectsCount = 0, totalHours = 0.0)
        val earned = BadgeEngine.getEarned(stats)
        assertEquals(1, earned.size)
        assertEquals("first_log", earned[0].id)
    }

    @Test
    fun `no badges earned with zero stats`() {
        val stats = BadgeStats(totalLogs = 0, streak = 0, projectsCount = 0, totalHours = 0.0)
        val earned = BadgeEngine.getEarned(stats)
        assertTrue(earned.isEmpty())
    }

    @Test
    fun `streak badges earned at correct thresholds`() {
        val stats = BadgeStats(totalLogs = 7, streak = 7, projectsCount = 0, totalHours = 0.0)
        val earned = BadgeEngine.getEarned(stats)
        val earnedIds = earned.map { it.id }
        assertTrue(earnedIds.contains("streak_3"))
        assertTrue(earnedIds.contains("streak_7"))
        assertTrue(!earnedIds.contains("streak_14"))
    }

    @Test
    fun `all 12 badges defined`() {
        assertEquals(12, BadgeEngine.ALL_BADGES.size)
    }

    @Test
    fun `next badge progress returns first unearned`() {
        val stats = BadgeStats(totalLogs = 1, streak = 0, projectsCount = 0, totalHours = 0.0)
        val progress = BadgeEngine.getNextProgress(stats)
        assertNotNull(progress)
        assertEquals("streak_3", progress!!.badge.id)
        assertEquals(0.0, progress.current, 0.001)
        assertEquals(3.0, progress.target, 0.001)
        assertEquals(0.0, progress.percent, 0.001)
    }

    @Test
    fun `next badge progress returns null when all earned`() {
        val stats = BadgeStats(totalLogs = 100, streak = 30, projectsCount = 3, totalHours = 100.0)
        val progress = BadgeEngine.getNextProgress(stats)
        assertNull(progress)
    }

    @Test
    fun `multi_project badge requires 3 projects`() {
        val twoProjects = BadgeStats(totalLogs = 0, streak = 0, projectsCount = 2, totalHours = 0.0)
        val earnedWith2 = BadgeEngine.getEarned(twoProjects).map { it.id }
        assertTrue(!earnedWith2.contains("multi_project"))

        val threeProjects = BadgeStats(totalLogs = 0, streak = 0, projectsCount = 3, totalHours = 0.0)
        val earnedWith3 = BadgeEngine.getEarned(threeProjects).map { it.id }
        assertTrue(earnedWith3.contains("multi_project"))
    }
}
