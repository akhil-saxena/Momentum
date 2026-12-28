package com.momentum.app.engine

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** What a habit's history adds up to on a given day. */
/**
 * How a habit has gone by weekday and by month.
 *
 * @property weekdayRates Share of scheduled days kept, Monday first; null for a weekday the
 *   habit is not scheduled on (or has not come round yet).
 * @property bestDay The weekday it is kept most, when one clearly stands out.
 * @property hardestDay The weekday it is missed most, when one clearly stands out.
 * @property thisMonth Share of this month's scheduled days kept so far; null with none yet.
 * @property lastMonth The same for the month before.
 */
data class HabitInsights(
    val weekdayRates: List<Float?>,
    val bestDay: DayOfWeek?,
    val hardestDay: DayOfWeek?,
    val thisMonth: Float?,
    val lastMonth: Float?,
)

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

    /**
     * Patterns in how a habit has been kept: which weekdays it holds on and how this month
     * compares with the last. Looks at the last [weeks] weeks for the weekdays, never before
     * [startDate], and counts today only once it is done.
     *
     * @param doneDates Days on which the habit reached its target count.
     */
    fun insights(
        mask: Int,
        startDate: LocalDate,
        doneDates: Set<LocalDate>,
        today: LocalDate,
        weeks: Int = 12,
    ): HabitInsights {
        // A day still in progress is not a miss.
        fun counts(day: LocalDate) = isScheduled(mask, startDate, day) && (day != today || day in doneDates)

        val scheduled = IntArray(7)
        val done = IntArray(7)
        var day = maxOf(startDate, today.minusWeeks(weeks.toLong()).plusDays(1))
        while (!day.isAfter(today)) {
            if (counts(day)) {
                val index = day.dayOfWeek.value - 1
                scheduled[index]++
                if (day in doneDates) done[index]++
            }
            day = day.plusDays(1)
        }
        val rates = List(7) { if (scheduled[it] == 0) null else done[it].toFloat() / scheduled[it] }

        fun month(first: LocalDate): Float? {
            var total = 0
            var kept = 0
            var d = maxOf(first, startDate)
            val last = minOf(first.plusMonths(1).minusDays(1), today)
            while (!d.isAfter(last)) {
                if (counts(d)) {
                    total++
                    if (d in doneDates) kept++
                }
                d = d.plusDays(1)
            }
            return if (total == 0) null else kept.toFloat() / total
        }
        val thisMonth = today.withDayOfMonth(1)

        // Naming a best and a hardest day needs a couple of weeks behind it and a real gap.
        val known = rates.withIndex().filter { it.value != null && scheduled[it.index] >= 2 }
        val best = known.maxByOrNull { it.value!! }
        val hardest = known.minByOrNull { it.value!! }
        val distinct = best != null && hardest != null && best.value!! - hardest.value!! >= 0.15f

        return HabitInsights(
            weekdayRates = rates,
            bestDay = best?.takeIf { distinct }?.let { DayOfWeek.of(it.index + 1) },
            hardestDay = hardest?.takeIf { distinct }?.let { DayOfWeek.of(it.index + 1) },
            thisMonth = month(thisMonth),
            lastMonth = month(thisMonth.minusMonths(1)),
        )
    }
}
