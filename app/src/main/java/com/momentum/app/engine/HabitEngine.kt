package com.momentum.app.engine

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** What a habit's history adds up to on a given day. */
data class HabitStats(
    /** Scheduled days done in a row, ending today (or yesterday if today is still open). */
    val currentStreak: Int,
    val bestStreak: Int,
    /** Scheduled days done out of scheduled days, over the last 30 days, 0..1. */
    val recentRate: Float,
    /** Scheduled days done since the habit started. */
    val totalDone: Int,
)

/**
 * Pure rules for habits: which days a habit is scheduled on, and what its completion history
 * adds up to. No Android or database types, so it is unit tested directly.
 */
object HabitEngine {

    /** [com.momentum.app.data.model.HabitEntity.days] value meaning every day of the week. */
    const val EVERY_DAY = 127

    /** How far back streaks look; older history cannot change a current or best streak shown. */
    const val LOOKBACK_DAYS = 400L

    private fun bit(day: DayOfWeek) = 1 shl (day.value - 1) // Monday = bit 0

    /** Builds the stored weekday bitmask. An empty set is treated as every day. */
    fun toMask(days: Set<DayOfWeek>): Int =
        if (days.isEmpty()) EVERY_DAY else days.fold(0) { mask, day -> mask or bit(day) }

    fun fromMask(mask: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filter { mask and bit(it) != 0 }.toSet()

    /** True when the habit applies on [date]: a scheduled weekday on or after its start. */
    fun isScheduled(mask: Int, startDate: LocalDate, date: LocalDate): Boolean =
        !date.isBefore(startDate) && mask and bit(date.dayOfWeek) != 0

    /** "Every day", "Weekdays", "Weekends", or a list such as "Mon, Wed, Fri". */
    fun describeSchedule(mask: Int): String {
        val days = fromMask(mask)
        val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        return when {
            days.size == 7 || days.isEmpty() -> "Every day"
            days == DayOfWeek.entries.toSet() - weekend -> "Weekdays"
            days == weekend -> "Weekends"
            else -> days.sorted().joinToString(", ") { it.name.take(3).lowercase().replaceFirstChar(Char::uppercase) }
        }
    }

    /**
     * When a habit's reminder is next due: the first scheduled day, from today on, whose
     * [time] is still ahead of [now]. Null if the habit has no scheduled weekday.
     */
    fun nextReminder(mask: Int, startDate: LocalDate, time: LocalTime, now: LocalDateTime): LocalDateTime? {
        val from = maxOf(now.toLocalDate(), startDate)
        // Eight days covers "the same weekday next week" when today's time has passed.
        for (offset in 0L..8L) {
            val day = from.plusDays(offset)
            if (!isScheduled(mask, startDate, day)) continue
            val at = LocalDateTime.of(day, time)
            if (at.isAfter(now)) return at
        }
        return null
    }

    /**
     * Summarises a habit's history as of [today].
     *
     * Only scheduled days matter: an unscheduled day neither breaks nor extends a streak. Today
     * is forgiving: if it is scheduled but not done yet, the streak up to yesterday still
     * stands, because the day is not over.
     *
     * @param doneDates Days on which the habit reached its target count.
     */
    fun stats(mask: Int, startDate: LocalDate, doneDates: Set<LocalDate>, today: LocalDate): HabitStats {
        val first = maxOf(startDate, today.minusDays(LOOKBACK_DAYS))
        var best = 0
        var run = 0
        var total = 0
        var recentScheduled = 0
        var recentDone = 0
        val recentFrom = today.minusDays(29)

        var day = first
        while (!day.isAfter(today)) {
            if (isScheduled(mask, startDate, day)) {
                val done = day in doneDates
                val openToday = day == today && !done
                if (done) {
                    run++
                    total++
                    best = maxOf(best, run)
                } else if (!openToday) {
                    run = 0
                }
                if (!day.isBefore(recentFrom) && !openToday) {
                    recentScheduled++
                    if (done) recentDone++
                }
            }
            day = day.plusDays(1)
        }
        return HabitStats(
            currentStreak = run,
            bestStreak = best,
            recentRate = if (recentScheduled == 0) 0f else recentDone.toFloat() / recentScheduled,
            totalDone = total,
        )
    }
}
