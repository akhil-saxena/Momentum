package com.momentum.app.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

class JournalReminderTest {
    @Test
    fun `a time later today is that many minutes away`() {
        val now = LocalDateTime.of(2026, 12, 29, 20, 15)
        assertEquals(Duration.ofMinutes(45), JournalReminder.delayUntil(21 * 60, now))
    }

    @Test
    fun `a time already past waits for tomorrow`() {
        val now = LocalDateTime.of(2026, 12, 29, 21, 30)
        assertEquals(Duration.ofMinutes(23 * 60 + 30), JournalReminder.delayUntil(21 * 60, now))
    }

    @Test
    fun `exactly now also waits for tomorrow`() {
        val now = LocalDateTime.of(2026, 12, 29, 21, 0)
        assertEquals(Duration.ofHours(24), JournalReminder.delayUntil(21 * 60, now))
    }
}
