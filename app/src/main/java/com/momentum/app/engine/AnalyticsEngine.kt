package com.momentum.app.engine

import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.model.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.absoluteValue

/**
 * Pure-Kotlin analytics computations.
 * No Android dependencies — fully unit testable.
 */
object AnalyticsEngine {

    /**
     * Computes a 0-100 productivity score.
     * Consistency (40%) + Pace (30%) + Streak (30%)
     */
    fun computeProductivityScore(
        dailyTotals: List<DailyTotal>,
        projects: List<ProjectDashboardItem>,
        todayStr: String,
    ): ProductivityScore {
        val today = LocalDate.parse(todayStr)
        val thirtyDaysAgo = today.minusDays(29)

        // Consistency: % of last 30 days with a log
        val daysWithLogs = dailyTotals.count {
            val d = LocalDate.parse(it.date)
            !d.isBefore(thirtyDaysAgo) && !d.isAfter(today) && it.total > 0
        }
        val consistency = (daysWithLogs / 30f).coerceIn(0f, 1f)

        // Pace: avg(logged/required) across goals with targets
        val goalsWithTargets = projects.filter { (it.project.totalTarget ?: 0.0) > 0 && it.requiredToday > 0 }
        val pace = if (goalsWithTargets.isNotEmpty()) {
            goalsWithTargets.map { (it.loggedToday / it.requiredToday).coerceAtMost(2.0) }
                .average().toFloat().coerceIn(0f, 1f)
        } else {
            if (projects.isNotEmpty() && dailyTotals.isNotEmpty()) 0.5f else 0f
        }

        // Streak: best active streak, mapped 0-30pts
        val bestStreak = projects.maxOfOrNull { it.streak } ?: 0
        val streakScore = when {
            bestStreak >= 30 -> 1f
            bestStreak >= 7 -> bestStreak / 30f
            else -> bestStreak / 30f
        }.coerceIn(0f, 1f)

        val score = ((consistency * 40) + (pace * 30) + (streakScore * 30)).toInt().coerceIn(0, 100)

        // Trend: compare current score to what it would have been 7 days ago
        val weekAgo = today.minusDays(6)
        val prevDaysWithLogs = dailyTotals.count {
            val d = LocalDate.parse(it.date)
            !d.isBefore(weekAgo.minusDays(29)) && !d.isAfter(weekAgo) && it.total > 0
        }
        val prevConsistency = (prevDaysWithLogs / 30f).coerceIn(0f, 1f)
        val prevScore = ((prevConsistency * 40) + (pace * 30) + (streakScore * 30)).toInt()
        val trend = when {
            score > prevScore + 2 -> ScoreTrend.UP
            score < prevScore - 2 -> ScoreTrend.DOWN
            else -> ScoreTrend.STABLE
        }

        return ProductivityScore(score, trend, consistency, pace, bestStreak)
    }

    /**
     * Groups daily totals into ISO weeks, returns last N weeks.
     */
    fun computeWeeklyTrend(
        dailyTotals: List<DailyTotal>,
        weeksBack: Int = 8,
        todayStr: String,
    ): List<WeeklyTrendPoint> {
        val today = LocalDate.parse(todayStr)
        // Find Monday of current week
        val currentMonday = today.with(DayOfWeek.MONDAY)
        val startMonday = currentMonday.minusWeeks(weeksBack.toLong() - 1)

        val weekMap = mutableMapOf<LocalDate, Double>()
        for (i in 0 until weeksBack) {
            weekMap[startMonday.plusWeeks(i.toLong())] = 0.0
        }

        dailyTotals.forEach { dt ->
            val date = LocalDate.parse(dt.date)
            val monday = date.with(DayOfWeek.MONDAY)
            if (weekMap.containsKey(monday)) {
                weekMap[monday] = (weekMap[monday] ?: 0.0) + dt.total
            }
        }

        return weekMap.entries.sortedBy { it.key }.map { (monday, total) ->
            val label = "${monday.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${monday.dayOfMonth}"
            WeeklyTrendPoint(label, total)
        }
    }

    /**
     * Per-goal distribution of total logged work.
     */
    fun computeGoalDistribution(
        projects: List<ProjectDashboardItem>,
    ): List<GoalDistributionItem> {
        val total = projects.sumOf { it.totalLogged }
        if (total <= 0) return emptyList()
        return projects
            .filter { it.totalLogged > 0 }
            .sortedByDescending { it.totalLogged }
            .map {
                GoalDistributionItem(
                    name = it.project.name,
                    color = it.project.color,
                    totalLogged = it.totalLogged,
                    percentage = (it.totalLogged / total).toFloat(),
                )
            }
    }

    /**
     * Average logged amount per day of week (Mon-Sun).
     */
    fun computeDayOfWeekDistribution(
        dailyTotals: List<DailyTotal>,
    ): List<DayOfWeekPoint> {
        val grouped = dailyTotals.groupBy {
            LocalDate.parse(it.date).dayOfWeek
        }
        return DayOfWeek.entries.map { dow ->
            val totals = grouped[dow] ?: emptyList()
            val avg = if (totals.isNotEmpty()) totals.sumOf { it.total } / totals.size else 0.0
            DayOfWeekPoint(
                dayName = dow.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                dayIndex = dow.value,
                avgLogged = avg,
            )
        }
    }

    /**
     * Daily trend line for a single goal, last N days.
     * Fills missing dates with 0.
     */
    fun computeDailyTrend(
        dailyTotals: List<DailyTotal>,
        dailyTarget: Double?,
        daysBack: Int = 30,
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
        val bestDay = bestDow?.key?.getDisplayName(TextStyle.FULL, Locale.getDefault())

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
            val expectedByNow = totalTarget * totalDays / totalDays.toDouble() // simplified
            val remaining = totalTarget - totalLogged
            when {
                remaining <= 0 -> "Complete!"
                avgFrequency > 0 && remaining > 0 -> {
                    val daysNeeded = (remaining * avgFrequency).toInt()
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
     * Builds a [WeeklyDigestData] summarising the current and previous ISO weeks.
     *
     * Returns null when there are no active projects, so the UI can skip rendering.
     */
    fun computeWeeklyDigest(
        dailyTotals: List<DailyTotal>,
        projects: List<ProjectDashboardItem>,
        todayStr: String,
    ): WeeklyDigestData? {
        if (projects.isEmpty()) return null

        val today = LocalDate.parse(todayStr)
        val thisMonday = today.with(DayOfWeek.MONDAY)
        val lastMonday = thisMonday.minusWeeks(1)

        // This week's totals
        val thisWeekTotals = dailyTotals.filter {
            val d = LocalDate.parse(it.date)
            !d.isBefore(thisMonday) && !d.isAfter(today)
        }
        val thisWeekSum = thisWeekTotals.sumOf { it.total }

        // Last week's totals
        val lastWeekTotals = dailyTotals.filter {
            val d = LocalDate.parse(it.date)
            !d.isBefore(lastMonday) && d.isBefore(thisMonday)
        }
        val lastWeekSum = lastWeekTotals.sumOf { it.total }

        // Week-over-week change
        val change = if (lastWeekSum > 0) ((thisWeekSum - lastWeekSum) / lastWeekSum).toFloat() else 0f

        // Best day this week
        val bestDay = thisWeekTotals.maxByOrNull { it.total }
        val bestDayName = bestDay?.let {
            LocalDate.parse(it.date).dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
        }

        // Streak callout — best streak >= 7
        val bestStreakProject = projects.filter { it.streak >= 7 }.maxByOrNull { it.streak }
        val streakCallout = bestStreakProject?.let {
            "\uD83D\uDD25 ${it.streak}-day streak on ${it.project.name}!"
        }

        // Encouragement based on average pacing
        val avgPace = projects.filter { it.requiredToday > 0 }
            .map { it.loggedToday / it.requiredToday }
            .average().takeIf { !it.isNaN() } ?: 0.0
        val encouragement = when {
            avgPace > 0.8 -> "Crushing it! Keep this momentum going."
            avgPace > 0.5 -> "Solid progress. A little more push and you'll hit your targets."
            else -> "Every step counts. This week is a fresh start."
        }

        // Determine a generic unit label
        val unit = if (projects.size == 1) projects.first().project.unit else "units"

        return WeeklyDigestData(
            totalLogged = thisWeekSum,
            totalUnit = unit,
            bestDayName = bestDayName,
            bestDayAmount = bestDay?.total ?: 0.0,
            activeGoals = projects.size,
            weekOverWeekChange = change,
            streakCallout = streakCallout,
            encouragement = encouragement,
        )
    }
}
