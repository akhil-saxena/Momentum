package com.momentum.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HabitInsightsTest {
    // Tuesday 29 December 2026
    private val today = LocalDate.of(2026, 12, 29)
    private val start = today.minusWeeks(8)

    private fun days(keep: (LocalDate) -> Boolean): Set<LocalDate> =
        generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(today) }.filter(keep).toSet()

    @Test
    fun `weekday rates are the share of scheduled days kept`() {
        // Kept every day except Fridays.
        val done = days { it.dayOfWeek != DayOfWeek.FRIDAY }
        val insights = HabitEngine.insights(HabitEngine.EVERY_DAY, start, done, today)
        assertEquals(1f, insights.weekdayRates[DayOfWeek.MONDAY.value - 1]!!, 0f)
        assertEquals(0f, insights.weekdayRates[DayOfWeek.FRIDAY.value - 1]!!, 0f)
        assertEquals(DayOfWeek.FRIDAY, insights.hardestDay)
    }

    @Test
    fun `a weekday the habit is not scheduled on has no rate`() {
        val weekdays = HabitEngine.toMask(DayOfWeek.entries.filter { it.value <= 5 }.toSet())
        val insights = HabitEngine.insights(weekdays, start, days { true }, today)
        assertNull(insights.weekdayRates[DayOfWeek.SATURDAY.value - 1])
        assertNull(insights.weekdayRates[DayOfWeek.SUNDAY.value - 1])
    }

    @Test
    fun `no best or hardest day is named when every day goes the same`() {
        val insights = HabitEngine.insights(HabitEngine.EVERY_DAY, start, days { true }, today)
        assertNull(insights.bestDay)
        assertNull(insights.hardestDay)
    }

    @Test
    fun `today is not counted as missed while it is still open`() {
        val done = days { it != today }
        val insights = HabitEngine.insights(HabitEngine.EVERY_DAY, start, done, today)
        assertEquals(1f, insights.weekdayRates[today.dayOfWeek.value - 1]!!, 0f)
        assertEquals(1f, insights.thisMonth!!, 0f)
    }

    @Test
    fun `months are compared, and a month before the habit began has no figure`() {
        // Every other day in November, every day in December.
        val began = LocalDate.of(2026, 11, 1)
        val done = generateSequence(began) { it.plusDays(1) }.takeWhile { !it.isAfter(today) }
            .filter { it.monthValue == 12 || it.dayOfMonth % 2 == 0 }.toSet()
        val insights = HabitEngine.insights(HabitEngine.EVERY_DAY, began, done, today)
        assertEquals(1f, insights.thisMonth!!, 0f)
        assertEquals(0.5f, insights.lastMonth!!, 0.01f)

        val fresh = HabitEngine.insights(HabitEngine.EVERY_DAY, LocalDate.of(2026, 12, 10), days { true }, today)
        assertNull(fresh.lastMonth)
    }
}
