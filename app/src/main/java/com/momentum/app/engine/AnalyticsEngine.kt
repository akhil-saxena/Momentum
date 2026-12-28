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

        // Consistency: % of logged days over the active window (capped at 30 days). Dividing by a
        // fixed 30 permanently capped new users (e.g. 5 logs over 5 days read as 17%), so use the
        // span since first activity instead.
        val daysWithLogs = dailyTotals.count {
            val d = LocalDate.parse(it.date)
            !d.isBefore(thirtyDaysAgo) && !d.isAfter(today) && it.total > 0
        }
        val firstActivity = dailyTotals
            .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
            .filter { !it.isAfter(today) }
            .minOrNull()
        val activeWindow = if (firstActivity != null) {
            (ChronoUnit.DAYS.between(firstActivity, today) + 1).coerceIn(1L, 30L).toFloat()
        } else {
            30f
        }
        val consistency = (daysWithLogs / activeWindow).coerceIn(0f, 1f)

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
        val prevConsistency = (prevDaysWithLogs / activeWindow).coerceIn(0f, 1f)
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

        // Week-over-week change — normalize by days to fairly compare partial current week
        val daysElapsedThisWeek = ChronoUnit.DAYS.between(thisMonday, today).toInt() + 1
        val thisWeekAvg = if (daysElapsedThisWeek > 0) thisWeekSum / daysElapsedThisWeek else 0.0
        val lastWeekAvg = lastWeekSum / 7.0
        val change = if (lastWeekAvg > 0) ((thisWeekAvg - lastWeekAvg) / lastWeekAvg).toFloat() else 0f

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

        // Per-goal breakdown with unit — show each goal's progress
        val breakdown = projects.map { item ->
            val pct = if ((item.project.totalTarget ?: 0.0) > 0) {
                "${((item.totalLogged / item.project.totalTarget!!) * 100).toInt()}%"
            } else {
                formatNum(item.totalLogged)
            }
            item.project.name to "$pct ${item.project.unit}"
        }

        val unit = if (projects.size == 1) projects.first().project.unit else "goals"

        return WeeklyDigestData(
            totalLogged = thisWeekSum,
            totalUnit = unit,
            perUnitBreakdown = breakdown,
            bestDayName = bestDayName,
            bestDayAmount = bestDay?.total ?: 0.0,
            activeGoals = projects.size,
            weekOverWeekChange = change,
            streakCallout = streakCallout,
            encouragement = encouragement,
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
            percent >= 10 -> "Fading"
            else -> "New"
        }

        // Recent activity for explanation
        val last7 = (0L..6L).map { today.minusDays(it).toString() }
        val activeLast7 = last7.count { (lookup[it] ?: 0.0) > 0 }
        val missedLast7 = 7 - activeLast7

        val daysActive = ChronoUnit.DAYS.between(start, today).toInt()
        val reason = when {
            daysActive <= 3 -> "Just getting started — log your first few sessions to build strength"
            activeLast7 == 7 -> "You logged every day this week — perfect consistency"
            activeLast7 >= 5 -> "Active $activeLast7 of 7 days — strong week"
            activeLast7 >= 3 -> "Active $activeLast7 of 7 days — room to improve"
            activeLast7 >= 1 -> "Only $activeLast7 of 7 days active — try to log more consistently"
            else -> "No activity in the last 7 days — your strength is fading"
        }

        return GoalStrength(percent, trend, label, activeLast7, missedLast7, reason)
    }

    /**
     * Generates 2-4 natural language insight cards based on available data.
     */
    fun computeSmartInsights(
        dailyTotals: List<DailyTotal>,
        projects: List<ProjectDashboardItem>,
        todayStr: String,
    ): List<InsightCard> {
        val insights = mutableListOf<InsightCard>()
        val today = LocalDate.parse(todayStr)

        // 1. Best day of week insight
        if (dailyTotals.size >= 14) {
            val dowTotals = dailyTotals.filter { it.total > 0 }
                .groupBy { LocalDate.parse(it.date).dayOfWeek }
            val bestDow = dowTotals.maxByOrNull { it.value.sumOf { dt -> dt.total } }
            val worstDow = dowTotals.minByOrNull { it.value.sumOf { dt -> dt.total } }
            if (bestDow != null && worstDow != null && bestDow.key != worstDow.key) {
                val bestName = bestDow.key.getDisplayName(TextStyle.FULL, Locale.getDefault())
                val bestAvg = bestDow.value.sumOf { it.total } / bestDow.value.size
                val worstAvg = worstDow.value.sumOf { it.total } / worstDow.value.size
                if (bestAvg > 0 && worstAvg > 0) {
                    val pctMore = (((bestAvg - worstAvg) / worstAvg) * 100).toInt()
                    if (pctMore > 15) {
                        insights.add(InsightCard("\uD83D\uDCCA", "You log ${pctMore}% more on ${bestName}s", "Plan big sessions on $bestName for best results"))
                    }
                }
            }
        }

        // 2. Projected completion for goals with targets.
        // startDate is nullable — goals created without one used to crash this whole screen on
        // LocalDate.parse(null), so they are filtered out rather than parsed optimistically.
        projects.filter {
            (it.project.totalTarget ?: 0.0) > 0 &&
                it.totalLogged > 0 &&
                it.totalLogged < it.project.totalTarget!! &&
                it.project.startDate != null
        }.take(2).forEach { item ->
            val project = item.project
            val startDate = runCatching { LocalDate.parse(project.startDate) }.getOrNull() ?: return@forEach
            val daysElapsed = ChronoUnit.DAYS.between(startDate, today).coerceAtLeast(1)
            val ratePerDay = item.totalLogged / daysElapsed
            if (ratePerDay > 0) {
                val remaining = project.totalTarget!! - item.totalLogged
                val daysNeeded = (remaining / ratePerDay).toLong()
                val projectedDate = today.plusDays(daysNeeded)
                val monthDay = projectedDate.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()) + " " + projectedDate.dayOfMonth
                insights.add(InsightCard("\uD83C\uDFAF", "You'll finish ${project.name} by $monthDay", "At current pace of ${String.format("%.1f", ratePerDay)} ${project.unit}/day"))
            }
        }

        // 3. Best streak callout
        val bestStreakProject = projects.maxByOrNull { it.streak }
        if (bestStreakProject != null && bestStreakProject.streak >= 3) {
            val streak = bestStreakProject.streak
            insights.add(InsightCard("\uD83D\uDD25", "$streak-day streak on ${bestStreakProject.project.name}", if (streak >= 14) "Your best in months \u2014 keep it alive!" else "Building momentum \u2014 don't break the chain!"))
        }

        // 4. Week-over-week change
        val thisMonday = today.with(DayOfWeek.MONDAY)
        val lastMonday = thisMonday.minusWeeks(1)
        val thisWeek = dailyTotals.filter { val d = LocalDate.parse(it.date); !d.isBefore(thisMonday) && !d.isAfter(today) }.sumOf { it.total }
        val lastWeek = dailyTotals.filter { val d = LocalDate.parse(it.date); !d.isBefore(lastMonday) && d.isBefore(thisMonday) }.sumOf { it.total }
        if (lastWeek > 0 && thisWeek > 0) {
            val change = ((thisWeek - lastWeek) / lastWeek * 100).toInt()
            if (change > 10) {
                insights.add(InsightCard("\uD83D\uDCC8", "${change}% more than last week", "Great momentum \u2014 you're on a roll!"))
            } else if (change < -10) {
                insights.add(InsightCard("\uD83D\uDCAA", "Down ${-change}% from last week", "Every day is a chance to get back on track"))
            }
        }

        return insights.take(3) // Max 3 cards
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
            return "$month ${d.dayOfMonth}"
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

    /**
     * Computes weekly completion rate — what % of daily targets were hit per week.
     * Only counts days where a target exists (requiredToday > 0).
     */
    fun computeCompletionRate(
        dailyTotals: List<DailyTotal>,
        dailyTargets: Map<String, Double>,  // date -> required amount
        weeksBack: Int = 8,
        todayStr: String,
    ): List<CompletionRatePoint> {
        val today = LocalDate.parse(todayStr)
        val currentMonday = today.with(DayOfWeek.MONDAY)
        val startMonday = currentMonday.minusWeeks(weeksBack.toLong() - 1)
        val lookup = dailyTotals.associate { it.date to it.total }

        return (0 until weeksBack).map { weekOffset ->
            val monday = startMonday.plusWeeks(weekOffset.toLong())
            var hits = 0
            var totalDays = 0
            for (dayOffset in 0..6) {
                val date = monday.plusDays(dayOffset.toLong())
                if (date.isAfter(today)) break
                val target = dailyTargets[date.toString()] ?: 0.0
                if (target > 0) {
                    totalDays++
                    val logged = lookup[date.toString()] ?: 0.0
                    if (logged >= target) hits++
                }
            }
            val rate = if (totalDays > 0) hits.toFloat() / totalDays else 0f
            val label = "${monday.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${monday.dayOfMonth}"
            CompletionRatePoint(label, rate)
        }
    }
}
