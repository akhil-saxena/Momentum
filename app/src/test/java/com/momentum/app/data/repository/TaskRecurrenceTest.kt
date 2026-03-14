package com.momentum.app.data.repository

import org.junit.Assert.*
import org.junit.Test

class TaskRecurrenceTest {

    private fun calculateNextDueDate(currentDueDate: String?, recurring: String): String? {
        if (currentDueDate == null) return null
        return try {
            val date = java.time.LocalDate.parse(currentDueDate)
            when (recurring) {
                "daily" -> date.plusDays(1).toString()
                "weekly" -> date.plusWeeks(1).toString()
                "monthly" -> date.plusMonths(1).toString()
                else -> null
            }
        } catch (_: Exception) { null }
    }

    @Test
    fun `daily recurrence adds one day`() {
        assertEquals("2026-03-16", calculateNextDueDate("2026-03-15", "daily"))
    }

    @Test
    fun `weekly recurrence adds one week`() {
        assertEquals("2026-03-22", calculateNextDueDate("2026-03-15", "weekly"))
    }

    @Test
    fun `monthly recurrence adds one month`() {
        assertEquals("2026-04-15", calculateNextDueDate("2026-03-15", "monthly"))
    }

    @Test
    fun `null due date returns null`() {
        assertNull(calculateNextDueDate(null, "daily"))
    }

    @Test
    fun `none recurrence returns null`() {
        assertNull(calculateNextDueDate("2026-03-15", "none"))
    }

    @Test
    fun `monthly handles end of month`() {
        assertEquals("2026-02-28", calculateNextDueDate("2026-01-31", "monthly"))
    }
}
