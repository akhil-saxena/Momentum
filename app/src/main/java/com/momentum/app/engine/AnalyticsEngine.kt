package com.momentum.app.engine

import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.model.*
import com.momentum.app.util.formatNum
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.Month
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

/**
 * Pure-Kotlin analytics computations.
 * No Android dependencies — fully unit testable.
 */
object AnalyticsEngine {

    /** How far back [computeGoalStrength] walks — matches the daily-totals window callers fetch. */
    private const val STRENGTH_WINDOW_DAYS = 90L

    /**
     * Daily trend line for a single goal, last N days.
     * Fills missing dates with 0.
     */
    fun computeDailyTrend(
        dailyTotals: List<DailyTotal>,
        dailyTarget: Double?,
        daysBack: Int = 7,
        todayStr: String,
    ): List<DailyTrendPoint> {
        val today = LocalDate.parse(todayStr)
        val start = today.minusDays(daysBack.toLong() - 1)
        val lookup = dailyTotals.associate { it.date to it.total }

        return (0 until daysBack).map { offset ->
            val date = start.plusDays(offset.toLong())
            DailyTrendPoint(
                date = date.toString(),
                logged = lookup[date.toString()] ?: 0.0,
                targetPace = dailyTarget,
            )
        }
    }

    /**
     * Per-goal summary statistics.
     */
    private val TIME_UNITS = setOf("hours", "hour", "hrs", "hr", "minutes", "minute", "mins", "min")

    fun computeGoalStats(
        dailyTotals: List<DailyTotal>,
        todayStr: String,
        startDate: String?,
        unit: String = "",
        totalTarget: Double? = null,
        totalLogged: Double = 0.0,
    ): GoalStats {
        if (dailyTotals.isEmpty()) {
            return GoalStats(0, null, 0.0, 0)
        }

        val isTimeBased = unit.lowercase() in TIME_UNITS
        val effectiveStart = if (startDate != null) {
            LocalDate.parse(startDate)
        } else {
            LocalDate.parse(dailyTotals.minOf { it.date })
        }
        val today = LocalDate.parse(todayStr)
        val totalDays = ChronoUnit.DAYS.between(effectiveStart, today).toInt() + 1

        val activeDays = dailyTotals.count { it.total > 0 }
        val consistency = if (totalDays > 0) ((activeDays * 100) / totalDays) else 0

        // Best day of week
        val dowAvg = dailyTotals.filter { it.total > 0 }
            .groupBy { LocalDate.parse(it.date).dayOfWeek }
            .mapValues { (_, v) -> v.sumOf { it.total } / v.size }
        val bestDow = dowAvg.maxByOrNull { it.value }
        val bestDay = bestDow?.key?.getDisplayName(TextStyle.SHORT, Locale.getDefault())

        val avgPerDay = if (activeDays > 0) dailyTotals.sumOf { it.total } / activeDays else 0.0

        // Frequency: average days between logs (for count-based goals)
        val logDates = dailyTotals.filter { it.total > 0 }.map { LocalDate.parse(it.date) }.sorted()
        val avgFrequency = if (logDates.size >= 2) {
            val gaps = logDates.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toDouble() }
            gaps.average()
        } else 0.0

        // Progress percent
        val progressPercent = if (totalTarget != null && totalTarget > 0) {
            ((totalLogged / totalTarget) * 100).toInt().coerceIn(0, 100)
        } else 0

        // Pace status for count-based
        val paceStatus = if (!isTimeBased && totalTarget != null && totalTarget > 0 && totalDays > 0) {
            val remaining = totalTarget - totalLogged
            when {
                remaining <= 0 -> "Complete!"
                avgFrequency > 0 && avgPerDay > 0 && remaining > 0 -> {
                    // active days still needed (remaining ÷ per-active-day amount),
                    // scaled by calendar-days-per-active-day (avgFrequency)
                    val daysNeeded = (remaining / avgPerDay * avgFrequency).roundToInt()
                    "~$daysNeeded days to go at current pace"
                }
                else -> null
            }
        } else null

        return GoalStats(
            consistencyPercent = consistency.coerceIn(0, 100),
            bestDay = bestDay,
            avgPerDay = avgPerDay,
            totalDaysActive = activeDays,
            isTimeBased = isTimeBased,
            avgFrequencyDays = avgFrequency,
            progressPercent = progressPercent,
            paceStatus = paceStatus,
        )
    }

    /**
     * Computes goal strength using exponential smoothing.
     * Recent days weigh more. Missing one day after a long streak
     * doesn't destroy the score — it degrades gracefully.
     *
     * Alpha = 0.1 (slow decay). Each day with a log adds alpha*(1-strength),
     * each day without subtracts alpha*strength.
     */
    fun computeGoalStrength(
        dailyTotals: List<DailyTotal>,
        todayStr: String,
        startDate: String?,
    ): GoalStrength {
        val today = LocalDate.parse(todayStr)
        // Callers supply at most STRENGTH_WINDOW_DAYS of daily totals, so walking back further
        // than that would score days with no data as "missed" and understate long-running goals
        // (as well as looping thousands of times for a goal started years ago).
        val earliest = today.minusDays(STRENGTH_WINDOW_DAYS)
        val declaredStart = startDate
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: today.minusDays(60)
        val start = maxOf(declaredStart, earliest)
        val lookup = dailyTotals.associate { it.date to it.total }

        val alpha = 0.1
        var strength = 0.0
        var day = start
        while (!day.isAfter(today)) {
            val logged = lookup[day.toString()] ?: 0.0
            if (logged > 0) {
                strength += alpha * (1.0 - strength)
            } else {
                strength -= alpha * strength
            }
            strength = strength.coerceIn(0.0, 1.0)
            day = day.plusDays(1)
        }

        // Compute trend: compare current strength to what it was 7 days ago
        var strengthWeekAgo = 0.0
        day = start
        val weekAgo = today.minusDays(7)
        while (!day.isAfter(weekAgo)) {
            val logged = lookup[day.toString()] ?: 0.0
            if (logged > 0) {
                strengthWeekAgo += alpha * (1.0 - strengthWeekAgo)
            } else {
                strengthWeekAgo -= alpha * strengthWeekAgo
            }
            strengthWeekAgo = strengthWeekAgo.coerceIn(0.0, 1.0)
            day = day.plusDays(1)
        }

        val percent = (strength * 100).toInt()
        val trend = when {
            percent > (strengthWeekAgo * 100).toInt() + 3 -> ScoreTrend.UP
            percent < (strengthWeekAgo * 100).toInt() - 3 -> ScoreTrend.DOWN
            else -> ScoreTrend.STABLE
        }
        val label = when {
            percent >= 70 -> "Strong"
            percent >= 40 -> "Building"
            percent >= 10 -> "Quiet"
            else -> "New"
        }

        // Recent activity for explanation
        val last7 = (0L..6L).map { today.minusDays(it).toString() }
        val activeLast7 = last7.count { (lookup[it] ?: 0.0) > 0 }
        val missedLast7 = 7 - activeLast7

        val daysActive = ChronoUnit.DAYS.between(start, today).toInt()
        val reason = when {
            daysActive <= 3 -> "Just getting started. Strength builds over the first few days you log."
            activeLast7 == 7 -> "Logged on all of the last 7 days."
            activeLast7 >= 5 -> "Logged on $activeLast7 of the last 7 days."
            activeLast7 >= 3 -> "Logged on $activeLast7 of the last 7 days."
            activeLast7 >= 1 -> "Logged on $activeLast7 of the last 7 days. One more day this week lifts it."
            else -> "Nothing logged in the last 7 days. Any amount today starts it climbing again."
        }

        return GoalStrength(percent, trend, label, activeLast7, missedLast7, reason)
    }

    /**
     * Computes goal projection: projected completion date vs deadline.
     * Returns null if the goal has no target, no deadline, or no logged progress.
     *
     * Percentage thresholds (of total duration):
     * - GREEN: on track or ahead
     * - YELLOW: 1-10% behind
     * - ORANGE: 10-25% behind
     * - RED: 25%+ behind
     */
    fun computeGoalProjection(
        totalLogged: Double,
        totalTarget: Double?,
        startDate: String?,
        deadline: String?,
        todayStr: String,
        unit: String = "",
    ): GoalProjectionInfo? {
        if (totalTarget == null || totalTarget <= 0) return null
        if (startDate == null || deadline == null) return null
        if (totalLogged <= 0) return null
        if (totalLogged >= totalTarget) return null // already completed

        val today = LocalDate.parse(todayStr)
        val start = LocalDate.parse(startDate)
        val deadlineDate = LocalDate.parse(deadline)

        val daysElapsed = ChronoUnit.DAYS.between(start, today).coerceAtLeast(1)
        val totalDuration = ChronoUnit.DAYS.between(start, deadlineDate).coerceAtLeast(1)

        val ratePerDay = totalLogged / daysElapsed
        val remaining = totalTarget - totalLogged
        val daysNeeded = (remaining / ratePerDay).toLong()
        val projectedDate = today.plusDays(daysNeeded)

        val daysDelta = ChronoUnit.DAYS.between(deadlineDate, projectedDate) // positive = behind
        val percentDelta = if (totalDuration > 0) daysDelta.toFloat() / totalDuration else 0f

        fun formatDate(d: LocalDate): String {
            val month = d.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            return "${d.dayOfMonth} $month"
        }

        return GoalProjectionInfo(
            projectedDateStr = formatDate(projectedDate),
            deadlineDateStr = formatDate(deadlineDate),
            daysDelta = daysDelta,
            percentDelta = percentDelta,
            ratePerDay = ratePerDay,
            unit = unit,
        )
    }

}
