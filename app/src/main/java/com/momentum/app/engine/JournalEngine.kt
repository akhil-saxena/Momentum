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

    /**
     * How many days in a row have an entry, counting back from [today]. A day not yet
     * written does not break the run: the count then runs back from yesterday.
     */
    fun streak(entries: List<JournalEntryEntity>, today: LocalDate): Int {
        val days = entries.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.toSet()
        var day = if (today in days) today else today.minusDays(1)
        var count = 0
        while (day in days) {
            count++
            day = day.minusDays(1)
        }
        return count
    }

    /** Every tag in use, most used first, then by name. */
    fun tagsInUse(entries: List<JournalEntryEntity>): List<String> =
        entries.flatMap { com.momentum.app.util.TagList.parse(it.tags) }
            .groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }

    /** Whether an entry matches a search: every word must be in its text, tags or place. */
    fun matches(entry: JournalEntryEntity, query: String): Boolean {
        val words = query.lowercase().split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return true
        val hay = listOf(entry.body, entry.tags.orEmpty().replace(',', ' '), entry.place.orEmpty()).joinToString(" ").lowercase()
        return words.all { it.trimStart('#') in hay }
    }
}
