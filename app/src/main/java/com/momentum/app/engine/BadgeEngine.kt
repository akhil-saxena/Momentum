package com.momentum.app.engine

import com.momentum.app.data.model.Badge
import com.momentum.app.data.model.BadgeProgress
import com.momentum.app.data.model.BadgeStats

/**
 * Pure Kotlin engine that evaluates badge (achievement) awards and progress.
 *
 * Badges are defined declaratively — each has a threshold condition, a stat field
 * to measure progress against, and display metadata. The engine checks a [BadgeStats]
 * snapshot against these definitions to determine which badges are earned and which
 * is next in line.
 */
object BadgeEngine {

    /**
     * Internal definition of a badge: its display metadata, the condition that earns it,
     * the stat field used to measure progress, and the numeric target threshold.
     */
    private data class BadgeDef(
        val badge: Badge,
        val condition: (BadgeStats) -> Boolean,
        val field: (BadgeStats) -> Double,
        val target: Double,
    )

    private val BADGE_DEFS: List<BadgeDef> = listOf(
        BadgeDef(Badge("first_log", "First Step", "navigation", "#6366F1", "#EEF2FF", "Logged your first entry"), { it.totalLogs >= 1 }, { it.totalLogs.toDouble() }, 1.0),
        BadgeDef(Badge("streak_3", "Getting Going", "feather", "#22C55E", "#F0FDF4", "3-day streak"), { it.streak >= 3 }, { it.streak.toDouble() }, 3.0),
        BadgeDef(Badge("streak_7", "Week Warrior", "zap", "#F59E0B", "#FFFBEB", "7-day streak"), { it.streak >= 7 }, { it.streak.toDouble() }, 7.0),
        BadgeDef(Badge("streak_14", "Unstoppable", "trending-up", "#EF4444", "#FEF2F2", "14-day streak"), { it.streak >= 14 }, { it.streak.toDouble() }, 14.0),
        BadgeDef(Badge("streak_30", "Legendary", "award", "#D97706", "#FFF7ED", "30-day streak"), { it.streak >= 30 }, { it.streak.toDouble() }, 30.0),
        BadgeDef(Badge("logs_10", "Consistent", "edit-3", "#8B5CF6", "#F5F3FF", "10 total logs"), { it.totalLogs >= 10 }, { it.totalLogs.toDouble() }, 10.0),
        BadgeDef(Badge("logs_50", "Dedicated", "shield", "#0EA5E9", "#F0F9FF", "50 total logs"), { it.totalLogs >= 50 }, { it.totalLogs.toDouble() }, 50.0),
        BadgeDef(Badge("logs_100", "Centurion", "star", "#D97706", "#FFFBEB", "100 total logs"), { it.totalLogs >= 100 }, { it.totalLogs.toDouble() }, 100.0),
        BadgeDef(Badge("hours_10", "Time Keeper", "clock", "#14B8A6", "#F0FDFA", "10 hours tracked"), { it.totalHours >= 10 }, { it.totalHours }, 10.0),
        BadgeDef(Badge("hours_50", "Marathon", "activity", "#EC4899", "#FDF2F8", "50 hours tracked"), { it.totalHours >= 50 }, { it.totalHours }, 50.0),
        BadgeDef(Badge("hours_100", "Deep Worker", "cpu", "#6366F1", "#EEF2FF", "100 hours tracked"), { it.totalHours >= 100 }, { it.totalHours }, 100.0),
        BadgeDef(Badge("multi_project", "Multi-tasker", "layers", "#F97316", "#FFF7ED", "3+ active projects"), { it.projectsCount >= 3 }, { it.projectsCount.toDouble() }, 3.0),
    )

    /** All badges the app can award, in definition order (used for displaying the full collection). */
    val ALL_BADGES: List<Badge> = BADGE_DEFS.map { it.badge }

    /**
     * Returns the list of badges the user has earned given their current [stats].
     *
     * @param stats A snapshot of the user's cumulative stats (streak, total logs, hours, project count).
     * @return Badges whose threshold conditions are satisfied, preserving definition order.
     */
    fun getEarned(stats: BadgeStats): List<Badge> =
        BADGE_DEFS.filter { it.condition(stats) }.map { it.badge }

    /**
     * Returns progress toward the next unearned badge, or null if all badges are earned.
     *
     * Iterates through badge definitions in order and returns the first one whose condition
     * is not yet met, along with the user's current value and the required target.
     * The percent is capped at 99% to indicate "not yet earned."
     *
     * @param stats A snapshot of the user's cumulative stats.
     * @return A [BadgeProgress] for the next achievable badge, or null if the user has them all.
     */
    fun getNextProgress(stats: BadgeStats): BadgeProgress? {
        for (def in BADGE_DEFS) {
            if (!def.condition(stats)) {
                val current = def.field(stats)
                return BadgeProgress(
                    badge = def.badge,
                    current = current,
                    target = def.target,
                    percent = minOf((current / def.target) * 100.0, 99.0),
                )
            }
        }
        return null
    }
}
