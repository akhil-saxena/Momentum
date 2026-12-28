package com.momentum.app.engine

import com.momentum.app.data.model.JournalEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class JournalEngineTest {
    private val today = LocalDate.of(2026, 12, 29)
    private fun entry(date: LocalDate, mood: Int?) = JournalEntryEntity(date.toString(), "text", mood, "t")

    @Test
    fun `mood trend places days in the window oldest first`() {
        val trend = JournalEngine.moodTrend(
            listOf(entry(today, 4), entry(today.minusDays(29), 2), entry(today.minusDays(3), 5)),
            today,
        )
        assertEquals(listOf(MoodPoint(0, 2), MoodPoint(26, 5), MoodPoint(29, 4)), trend.points)
        assertEquals(11.0 / 3, trend.average!!, 1e-9)
    }

    @Test
    fun `mood trend leaves out days without a mood and days outside the window`() {
        val trend = JournalEngine.moodTrend(
            listOf(entry(today.minusDays(1), null), entry(today.minusDays(30), 5), entry(today.plusDays(1), 5)),
            today,
        )
        assertEquals(emptyList<MoodPoint>(), trend.points)
        assertNull(trend.average)
    }

    @Test
    fun `on this day finds the same date in earlier years, nearest first`() {
        val found = JournalEngine.onThisDay(
            listOf(
                entry(today.minusYears(3), 3), entry(today.minusYears(1), 4),
                entry(today, 5), entry(today.minusYears(1).minusDays(1), 2),
            ),
            today,
        )
        assertEquals(listOf(1, 3), found.map { it.yearsAgo })
        assertEquals(today.minusYears(1).toString(), found.first().entry.date)
    }

    @Test
    fun `on 29 February only earlier leap years match`() {
        val leapDay = LocalDate.of(2028, 2, 29)
        val found = JournalEngine.onThisDay(
            listOf(entry(LocalDate.of(2024, 2, 29), 4), entry(LocalDate.of(2027, 2, 28), 4)),
            leapDay,
        )
        assertEquals(listOf(4), found.map { it.yearsAgo })
    }
}
