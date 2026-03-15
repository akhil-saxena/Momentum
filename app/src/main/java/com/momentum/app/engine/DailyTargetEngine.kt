package com.momentum.app.engine

import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.ProjectHealth
import com.momentum.app.data.model.ProjectProjection
import com.momentum.app.data.model.ProjectionStatus
import com.momentum.app.data.model.WeeklySummary
import com.momentum.app.data.model.BestDay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Pure Kotlin engine that computes adaptive daily targets for goal-tracking
 * projects. No Android dependencies — all inputs/outputs are plain data.
 */
object DailyTargetEngine {

    // ── Public result type ──────────────────────────────────────────────

    data class DailyResult(
        val planned: Double,
        val totalRequired: Double,
        val milestoneRequired: Double,
        val finalRequired: Double,
        val lag: Double,
        val lead: Double,
        val message: String,
        val activeMilestone: MilestoneEntity?,
    )

    // ── compute() ───────────────────────────────────────────────────────

    fun compute(
        project: ProjectEntity,
        totalLogged: Double,
        loggedToday: Double,
        milestones: List<MilestoneEntity>,
        plannedToday: Double = 0.0,
        todayStr: String = today(),
    ): DailyResult {
        val T = project.totalTarget
        val D = project.deadline
        val S = project.startDate
        val unit = project.unit

        // ── Boundary checks ─────────────────────────────────────────────
        if (S != null && isBefore(todayStr, S)) {
            return zeroResult("Project not started.")
        }
        if (D != null && isAfter(todayStr, D)) {
            return zeroResult("Past deadline.")
        }

        val loggedBeforeToday = max(totalLogged - loggedToday, 0.0)

        // ── Step 1 — Planned amount (even distribution fallback) ────────
        var planned = plannedToday
        if (planned == 0.0 && T != null && T > 0.0 && D != null) {
            val daysRemaining = max(daysBetween(todayStr, D), 1L)
            planned = max((T - loggedBeforeToday) / daysRemaining, 0.0)
        }

        // ── Step 2 — Total required with compensation ───────────────────
        var totalRequired = planned
        var lag = 0.0
        var lead = 0.0

        if (T != null && T > 0.0 && S != null && D != null) {
            val totalDays = max(daysBetween(S, D), 1L).toDouble()
            val elapsed = max(daysBetween(S, todayStr), 0L).toDouble()
            val daysRemaining = max(daysBetween(todayStr, D), 1L).toDouble()
            val expectedProgress = T * (elapsed / totalDays)
            val remaining = max(T - loggedBeforeToday, 0.0)

            if (expectedProgress > loggedBeforeToday) {
                // Behind schedule
                lag = expectedProgress - loggedBeforeToday
                totalRequired = maxOf(lag + planned, planned, remaining / daysRemaining)
            } else {
                // Ahead or on schedule
                lead = loggedBeforeToday - expectedProgress
                totalRequired = maxOf(planned - lead, planned * 0.25, 0.0)
            }
        }

        // ── Step 3 — Milestone requirement ──────────────────────────────
        var milestoneRequired = 0.0
        var activeMilestone: MilestoneEntity? = null

        if (T != null && T > 0.0) {
            val pending = milestones
                .filter { it.status == "pending" && it.date.isNotBlank() && !isBefore(it.date, todayStr) }
                .sortedBy { it.date }

            for (ms in pending) {
                val msTarget = when {
                    ms.targetUnits != null && ms.targetUnits > 0.0 -> ms.targetUnits
                    ms.targetPercent != null && ms.targetPercent > 0.0 -> T * (ms.targetPercent / 100.0)
                    else -> continue
                }
                val daysToMs = max(daysBetween(todayStr, ms.date), 1L).toDouble()
                val needed = max(msTarget - loggedBeforeToday, 0.0)
                val perDay = needed / daysToMs

                if (perDay > milestoneRequired) {
                    milestoneRequired = perDay
                    activeMilestone = ms
                }
                // Only consider the first meaningful milestone
                break
            }
        }

        // ── Step 5 — Final = max(planned, totalRequired, milestoneRequired, 0) ─
        val finalRequired = roundTo1(maxOf(planned, totalRequired, milestoneRequired, 0.0))

        // ── Message ─────────────────────────────────────────────────────
        val message = buildMessage(
            project = project,
            T = T,
            D = D,
            S = S,
            loggedToday = loggedToday,
            totalLogged = totalLogged,
            finalRequired = finalRequired,
            lag = lag,
            lead = lead,
            todayStr = todayStr,
            unit = unit,
        )

        return DailyResult(
            planned = roundTo1(planned),
            totalRequired = roundTo1(totalRequired),
            milestoneRequired = roundTo1(milestoneRequired),
            finalRequired = finalRequired,
            lag = roundTo1(lag),
            lead = roundTo1(lead),
            message = message,
            activeMilestone = activeMilestone,
        )
    }

    // ── computeHealth() ─────────────────────────────────────────────────

    fun computeHealth(
        project: ProjectEntity,
        totalLogged: Double,
        todayStr: String = today(),
    ): ProjectHealth {
        val T = project.totalTarget ?: return ProjectHealth.ON_TRACK
        val S = project.startDate ?: return ProjectHealth.ON_TRACK
        val D = project.deadline ?: return ProjectHealth.ON_TRACK

        if (T <= 0.0) return ProjectHealth.ON_TRACK

        val totalDays = max(daysBetween(S, D), 1L).toDouble()
        val elapsed = max(daysBetween(S, todayStr), 1L).toDouble()

        val requiredSlope = T / totalDays
        val actualSlope = totalLogged / elapsed

        if (requiredSlope == 0.0) return ProjectHealth.ON_TRACK

        val ratio = actualSlope / requiredSlope

        return when {
            ratio >= 0.9 -> ProjectHealth.ON_TRACK
            ratio >= 0.8 -> ProjectHealth.AT_RISK
            else -> ProjectHealth.BEHIND
        }
    }

    // ── computeProjection() ─────────────────────────────────────────────

    fun computeProjection(
        project: ProjectEntity,
        totalLogged: Double,
        last7DaysTotal: Double,
        todayStr: String = today(),
    ): ProjectProjection {
        val T = project.totalTarget
        val D = project.deadline

        // Nothing to project without a target
        if (T == null || T <= 0.0) {
            return ProjectProjection(
                completionDate = null,
                status = ProjectionStatus.ON_TIME,
                delayDays = 0L,
            )
        }

        val remaining = max(T - totalLogged, 0.0)

        // Already complete
        if (remaining <= 0.0) {
            return ProjectProjection(
                completionDate = todayStr,
                status = ProjectionStatus.EARLY,
                delayDays = 0L,
            )
        }

        val avgPerDay = last7DaysTotal / 7.0

        if (avgPerDay <= 0.0) {
            // No pace — infinitely delayed
            return ProjectProjection(
                completionDate = null,
                status = ProjectionStatus.DELAYED,
                delayDays = if (D != null) max(daysBetween(todayStr, D), 0L) + 999L else 999L,
            )
        }

        val daysNeeded = (remaining / avgPerDay).roundToLong()
        val estimatedCompletion = LocalDate.parse(todayStr, DateTimeFormatter.ISO_LOCAL_DATE)
            .plusDays(daysNeeded)
        val completionStr = estimatedCompletion.format(DateTimeFormatter.ISO_LOCAL_DATE)

        if (D == null) {
            return ProjectProjection(
                completionDate = completionStr,
                status = ProjectionStatus.ON_TIME,
                delayDays = 0L,
            )
        }

        val deadlineDate = LocalDate.parse(D, DateTimeFormatter.ISO_LOCAL_DATE)
        val delayDays = ChronoUnit.DAYS.between(deadlineDate, estimatedCompletion)

        val status = when {
            delayDays < 0 -> ProjectionStatus.EARLY
            delayDays == 0L -> ProjectionStatus.ON_TIME
            else -> ProjectionStatus.DELAYED
        }

        return ProjectProjection(
            completionDate = completionStr,
            status = status,
            delayDays = max(delayDays, 0L),
        )
    }

    // ── computeWeeklySummary() ──────────────────────────────────────────

    fun computeWeeklySummary(dailyData: List<Pair<String, Double>>): WeeklySummary {
        if (dailyData.isEmpty()) {
            return WeeklySummary(
                totalLogged = 0.0,
                avgPerDay = 0.0,
                completionPercent = 0.0,
                activeStreak = 0,
                bestDay = null,
            )
        }

        val totalLogged = dailyData.sumOf { it.second }
        val avgPerDay = totalLogged / dailyData.size

        // Best day
        val best = dailyData.maxByOrNull { it.second }
        val bestDay = if (best != null && best.second > 0.0) {
            BestDay(date = best.first, amount = best.second)
        } else {
            null
        }

        // Active streak (consecutive days with logs > 0, counting from latest)
        val sorted = dailyData.sortedByDescending { it.first }
        var streak = 0
        for (entry in sorted) {
            if (entry.second > 0.0) streak++ else break
        }

        return WeeklySummary(
            totalLogged = totalLogged,
            avgPerDay = roundTo1(avgPerDay),
            completionPercent = 0.0, // caller should compute against project target
            activeStreak = streak,
            bestDay = bestDay,
        )
    }

    // ── Private helpers ─────────────────────────────────────────────────

    private fun buildMessage(
        project: ProjectEntity,
        T: Double?,
        D: String?,
        S: String?,
        loggedToday: Double,
        totalLogged: Double,
        finalRequired: Double,
        lag: Double,
        lead: Double,
        todayStr: String,
        unit: String,
    ): String {
        // Overachieving: already logged more than required today
        if (finalRequired > 0.0 && loggedToday >= finalRequired) {
            return "Great work! You've logged ${fmtNum(loggedToday)} of ${fmtNum(finalRequired)} $unit."
        }

        // New project (<=2 days elapsed, no logs at all)
        if (S != null && totalLogged == 0.0 && loggedToday == 0.0) {
            val elapsed = daysBetween(S, todayStr)
            if (elapsed <= 2) {
                return "Start logging to build momentum!"
            }
        }

        // No target or no deadline — simple message
        if (T == null || T <= 0.0 || D == null) {
            return when {
                finalRequired > 0.0 -> "Target: ${fmtNum(finalRequired)} $unit today."
                totalLogged > 0.0 -> "Keep going! ${fmtNum(totalLogged)} $unit logged so far."
                else -> "Start logging to build momentum!"
            }
        }

        // Behind schedule
        if (lag > 0.05) {
            return "You need ${fmtNum(finalRequired)} $unit today to get back on track."
        }

        // Ahead of schedule
        if (lead >= 0.05) {
            return "You're ahead by ${fmtNum(lead)} $unit. Keep it up!"
        }

        // On track
        return "Right on track. Keep it up!"
    }

    private fun roundTo1(n: Double): Double {
        return Math.round(n * 10.0) / 10.0
    }

    internal fun fmtNum(n: Double): String {
        val rounded = roundTo1(n)
        return if (rounded == rounded.toLong().toDouble()) {
            rounded.toLong().toString()
        } else {
            rounded.toString()
        }
    }

    internal fun daysBetween(start: String, end: String): Long {
        val s = LocalDate.parse(start, DateTimeFormatter.ISO_LOCAL_DATE)
        val e = LocalDate.parse(end, DateTimeFormatter.ISO_LOCAL_DATE)
        return ChronoUnit.DAYS.between(s, e)
    }

    internal fun isBefore(a: String, b: String): Boolean {
        val da = LocalDate.parse(a, DateTimeFormatter.ISO_LOCAL_DATE)
        val db = LocalDate.parse(b, DateTimeFormatter.ISO_LOCAL_DATE)
        return da.isBefore(db)
    }

    internal fun isAfter(a: String, b: String): Boolean {
        val da = LocalDate.parse(a, DateTimeFormatter.ISO_LOCAL_DATE)
        val db = LocalDate.parse(b, DateTimeFormatter.ISO_LOCAL_DATE)
        return da.isAfter(db)
    }

    private fun today(): String {
        return LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    private fun zeroResult(message: String): DailyResult {
        return DailyResult(
            planned = 0.0,
            totalRequired = 0.0,
            milestoneRequired = 0.0,
            finalRequired = 0.0,
            lag = 0.0,
            lead = 0.0,
            message = message,
            activeMilestone = null,
        )
    }
}
