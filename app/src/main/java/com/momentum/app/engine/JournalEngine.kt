package com.momentum.app.engine

import com.momentum.app.data.model.JournalEntryEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One day's mood on the mood chart. */
data class MoodPoint(
    /** 0 for the first day of the window, up to the window's length minus one for today. */
    val index: Int,
    /** 1 (rough) to 5 (great). */
    val mood: Int,
)

/** Mood over a window of days ending today. */
data class MoodTrend(
    val days: Int,
    val points: List<MoodPoint>,
    /** Mean of the moods in the window; null when there are none. */
    val average: Double?,
)

/** An entry written on today's date in an earlier year. */
data class Anniversary(val yearsAgo: Int, val entry: JournalEntryEntity)

/** Looks back over journal entries: how the mood has moved, and what was written on this date. */
object JournalEngine {

    /** Moods of the last [days] days, oldest first. Days with no mood are left out. */
    fun moodTrend(entries: List<JournalEntryEntity>, today: LocalDate, days: Int = 30): MoodTrend {
        val start = today.minusDays(days - 1L)
        val points = entries.mapNotNull { entry ->
            val mood = entry.mood ?: return@mapNotNull null
            val day = runCatching { LocalDate.parse(entry.date) }.getOrNull() ?: return@mapNotNull null
            if (day.isBefore(start) || day.isAfter(today)) return@mapNotNull null
            MoodPoint(ChronoUnit.DAYS.between(start, day).toInt(), mood.coerceIn(1, 5))
        }.sortedBy { it.index }
        return MoodTrend(days, points, points.takeIf { it.isNotEmpty() }?.map { it.mood }?.average())
    }

    /**
     * Entries written on [today]'s date in earlier years, most recent year first. On 29
     * February only earlier leap years match.
     */
    fun onThisDay(entries: List<JournalEntryEntity>, today: LocalDate): List<Anniversary> =
        entries.mapNotNull { entry ->
            val day = runCatching { LocalDate.parse(entry.date) }.getOrNull() ?: return@mapNotNull null
            if (day.year < today.year && day.month == today.month && day.dayOfMonth == today.dayOfMonth) {
                Anniversary(today.year - day.year, entry)
            } else {
                null
            }
        }.sortedBy { it.yearsAgo }
}
