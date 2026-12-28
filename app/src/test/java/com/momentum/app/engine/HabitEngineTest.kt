package com.momentum.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class HabitEngineTest {

    // 2026-12-28 is a Monday
    private val monday = LocalDate.of(2026, 12, 28)
    private fun daysBack(vararg n: Long) = n.map { monday.minusDays(it) }.toSet()
    private val start = monday.minusDays(100)

    @Test
    fun `mask round trips and Monday is bit zero`() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SUNDAY)
        val mask = HabitEngine.toMask(days)
        assertEquals(0b1000101, mask)
        assertEquals(days, HabitEngine.fromMask(mask))
    }

    @Test
    fun `an empty selection means every day`() {
        assertEquals(HabitEngine.EVERY_DAY, HabitEngine.toMask(emptySet()))
    }

    @Test
    fun `not scheduled before the start date or on an unselected weekday`() {
        val mondays = HabitEngine.toMask(setOf(DayOfWeek.MONDAY))
        assertTrue(HabitEngine.isScheduled(mondays, start, monday))
        assertFalse(HabitEngine.isScheduled(mondays, start, monday.minusDays(1)))
        assertFalse(HabitEngine.isScheduled(mondays, monday.plusDays(1), monday))
    }

    @Test
    fun `schedule descriptions`() {
        assertEquals("Every day", HabitEngine.describeSchedule(HabitEngine.EVERY_DAY))
        assertEquals("Weekdays", HabitEngine.describeSchedule(0b0011111))
        assertEquals("Weekends", HabitEngine.describeSchedule(0b1100000))
        assertEquals("Mon, Wed, Fri", HabitEngine.describeSchedule(0b0010101))
    }

    @Test
    fun `streak counts back from today when today is done`() {
        val stats = HabitEngine.stats(HabitEngine.EVERY_DAY, start, daysBack(0, 1, 2), monday)
        assertEquals(3, stats.currentStreak)
    }

    @Test
    fun `today not done yet does not break the streak`() {
        val stats = HabitEngine.stats(HabitEngine.EVERY_DAY, start, daysBack(1, 2, 3), monday)
        assertEquals(3, stats.currentStreak)
    }

    @Test
    fun `a missed day before today breaks the streak`() {
        val stats = HabitEngine.stats(HabitEngine.EVERY_DAY, start, daysBack(0, 2, 3, 4), monday)
        assertEquals(1, stats.currentStreak)
        assertEquals(3, stats.bestStreak)
    }

    @Test
    fun `unscheduled days neither break nor extend a streak`() {
        val weekdays = 0b0011111
        // Monday (today), and the Friday and Thursday before the weekend
        val stats = HabitEngine.stats(weekdays, start, daysBack(0, 3, 4), monday)
        assertEquals(3, stats.currentStreak)
    }

    @Test
    fun `a day done off schedule is ignored`() {
        val mondays = HabitEngine.toMask(setOf(DayOfWeek.MONDAY))
        val stats = HabitEngine.stats(mondays, start, daysBack(0, 1, 2), monday)
        assertEquals(1, stats.currentStreak)
        assertEquals(1, stats.totalDone)
    }

    @Test
    fun `recent rate is done over scheduled days in the last thirty, leaving out an open today`() {
        // Started 9 days ago; done on 5 of the 9 closed days, today still open
        val recent = HabitEngine.stats(HabitEngine.EVERY_DAY, monday.minusDays(9), daysBack(1, 2, 3, 5, 8), monday)
        assertEquals(5f / 9f, recent.recentRate, 0.0001f)
    }

    @Test
    fun `a habit started today with nothing done has no history`() {
        val stats = HabitEngine.stats(HabitEngine.EVERY_DAY, monday, emptySet(), monday)
        assertEquals(0, stats.currentStreak)
        assertEquals(0, stats.bestStreak)
        assertEquals(0f, stats.recentRate, 0f)
    }

    @Test
    fun `next reminder is today when the time is still ahead`() {
        val now = monday.atTime(8, 0)
        assertEquals(monday.atTime(20, 0), HabitEngine.nextReminder(HabitEngine.EVERY_DAY, start, LocalTime.of(20, 0), now))
    }

    @Test
    fun `next reminder moves to tomorrow once today's time has passed`() {
        val now = monday.atTime(20, 0)
        assertEquals(monday.plusDays(1).atTime(20, 0), HabitEngine.nextReminder(HabitEngine.EVERY_DAY, start, LocalTime.of(20, 0), now))
    }

    @Test
    fun `next reminder skips to the next scheduled weekday`() {
        val fridays = HabitEngine.toMask(setOf(DayOfWeek.FRIDAY))
        val now = monday.atTime(8, 0)
        assertEquals(monday.plusDays(4).atTime(7, 30), HabitEngine.nextReminder(fridays, start, LocalTime.of(7, 30), now))
    }

    @Test
    fun `a once-a-week habit whose time has passed today waits a full week`() {
        val mondays = HabitEngine.toMask(setOf(DayOfWeek.MONDAY))
        val now = monday.atTime(21, 0)
        assertEquals(monday.plusDays(7).atTime(20, 0), HabitEngine.nextReminder(mondays, start, LocalTime.of(20, 0), now))
    }

    @Test
    fun `no reminder before a habit's start date`() {
        val startsThursday = monday.plusDays(3)
        val now = monday.atTime(8, 0)
        assertEquals(startsThursday.atTime(9, 0), HabitEngine.nextReminder(HabitEngine.EVERY_DAY, startsThursday, LocalTime.of(9, 0), now))
    }
}
