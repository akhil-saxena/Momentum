package com.momentum.app.data.model

/**
 * Aggregated dashboard view for a single project.
 *
 * Combines the raw [ProjectEntity] with computed metrics (totals, streak, health)
 * to power the main dashboard list.
 */
data class ProjectDashboardItem(
    val project: ProjectEntity,
    val totalLogged: Double,
    val loggedToday: Double,
    val plannedToday: Double,
    val streak: Int,
    val health: ProjectHealth,
    val requiredToday: Double,
    val requiredMessage: String,
)

/** Planned work allocation for a single day within a project schedule. */
data class DailyPlan(
    val id: String,
    val projectId: String,
    val date: String,
    val plannedAmount: Double,
    val isSkipped: Boolean = false,
)

/** Traffic-light health indicator for a project relative to its schedule. */
enum class ProjectHealth { ON_TRACK, AT_RISK, BEHIND }

/** Snapshot of today's progress for a project: what was required, logged, and remaining. */
data class TodayStats(
    val required: Double,
    val logged: Double,
    val remaining: Double,
)

/** Aggregated statistics for a project over the past week. */
data class WeeklySummary(
    val totalLogged: Double,
    val avgPerDay: Double,
    val completionPercent: Double,
    val activeStreak: Int,
    val bestDay: BestDay?,
)

/** The single highest-output day in a summary period. */
data class BestDay(
    val date: String,
    val amount: Double,
)

/** Progress and pacing data for a single milestone within a project. */
data class MilestoneHealth(
    val milestone: MilestoneEntity,
    val targetAmount: Double,
    val currentAmount: Double,
    val targetPercent: Double,
    val currentPercent: Double,
    val daysLeft: Long,
    val requiredPerDay: Double,
)

/** Raw counters used to evaluate badge eligibility. */
data class BadgeStats(
    val totalLogs: Int,
    val streak: Int,
    val projectsCount: Int,
    val totalHours: Double,
)

/** A gamification badge that can be earned by meeting certain thresholds. */
data class Badge(
    val id: String,
    val title: String,
    val icon: String,
    val iconColor: String,
    val iconBg: String,
    val description: String,
)

/** Tracks a user's progress toward earning a specific [Badge]. */
data class BadgeProgress(
    val badge: Badge,
    val current: Double,
    val target: Double,
    val percent: Double,
)

/** A motivational quote displayed to the user. */
data class Quote(
    val text: String,
    val author: String,
)

/** Forecasted completion date and status for a project based on current pace. */
data class ProjectProjection(
    val completionDate: String?,
    val status: ProjectionStatus,
    val delayDays: Long,
)

/** Whether a project is projected to finish early, on time, or late. */
enum class ProjectionStatus { EARLY, ON_TIME, DELAYED }

/** UI state combining earned badges and progress toward the next badge. */
data class BadgeState(
    val earned: List<Badge> = emptyList(),
    val next: BadgeProgress? = null,
)

/** A task enriched with its linked project/goal name and color for display. */
data class TaskWithGoal(
    val task: TaskEntity,
    val goalName: String?,
    val goalColor: String?,
)

/** A single vertical stripe in the calendar day cell background. */
data class GoalStripe(
    val color: String,    // goal color hex e.g. "#E88D9B"
    val intensity: Int,   // 0=none, 1=partial, 2=full
)

/** A task indicator dot rendered at the bottom of a calendar day cell. */
data class TaskDot(
    val color: String?,   // goal color hex, or null for unlinked/overflow
    val completed: Boolean,
    val isOverflow: Boolean = false,
)

/** Summary metrics for a single calendar day, used to render day cells. */
data class DayInfo(
    val date: String,
    val logged: Double = 0.0,
    val required: Double = 0.0,
    val taskCount: Int = 0,
    val completedTaskCount: Int = 0,
    val hasLog: Boolean = false,
    val goalActivityCount: Int = 0,
    val goalStripes: List<GoalStripe> = emptyList(),
    val taskDots: List<TaskDot> = emptyList(),
)

/** Per-goal breakdown of logged work for a single day. */
data class DayGoalSummary(
    val goalName: String,
    val goalColor: String,
    val goalUnit: String,
    val logged: Double,
    val goalIcon: String = "target",
)

/** Full detail view for a selected calendar day, including logs, tasks, and goal breakdowns. */
data class DayDetail(
    val date: String,
    val required: Double,
    val logged: Double,
    val remaining: Double,
    val logs: List<LogEntity>,
    val tasks: List<TaskEntity>,
    val goalSummaries: List<DayGoalSummary> = emptyList(),
)

// ── Analytics models ────────────────────────────────────────────────

/** Overall productivity score with breakdown. */
data class ProductivityScore(
    val score: Int,
    val trend: ScoreTrend,
    val consistency: Float,
    val pace: Float,
    val bestStreak: Int,
)

/** Direction of productivity score change vs previous period. */
enum class ScoreTrend { UP, DOWN, STABLE }

/** Single data point for the weekly bar chart. */
data class WeeklyTrendPoint(
    val weekLabel: String,
    val totalLogged: Double,
)

/** Per-goal share of total logged work. */
data class GoalDistributionItem(
    val name: String,
    val color: String,
    val totalLogged: Double,
    val percentage: Float,
)

/** Average logged amount per day of week. */
data class DayOfWeekPoint(
    val dayName: String,
    val dayIndex: Int,
    val avgLogged: Double,
)

/** Daily logged amount with optional target pace overlay. */
data class DailyTrendPoint(
    val date: String,
    val logged: Double,
    val targetPace: Double?,
)

/** Per-goal summary statistics — adapts labels based on unit type. */
data class GoalStats(
    val consistencyPercent: Int,
    val bestDay: String?,
    val avgPerDay: Double,
    val totalDaysActive: Int,
    val isTimeBased: Boolean = true,
    val avgFrequencyDays: Double = 0.0,
    val progressPercent: Int = 0,
    val paceStatus: String? = null,
)

/** Aggregated data for the weekly digest card on the Goals screen. */
data class WeeklyDigestData(
    val totalLogged: Double,
    val totalUnit: String,
    val perUnitBreakdown: List<Pair<String, String>> = emptyList(), // unit → formatted amount
    val tasksCompleted: Int = 0,
    val totalTasks: Int = 0,
    val bestDayName: String?,
    val bestDayAmount: Double,
    val activeGoals: Int,
    val weekOverWeekChange: Float,
    val streakCallout: String?,
    val encouragement: String,
)

/** Goal strength score using exponential smoothing — resilient to occasional misses. */
data class GoalStrength(
    val strengthPercent: Int,  // 0-100
    val trend: ScoreTrend,     // UP, DOWN, STABLE vs last week
    val label: String,         // "Strong", "Building", "Fading", "New"
    val activeLast7: Int = 0,  // days with logs in last 7 days
    val missedLast7: Int = 0,  // days without logs in last 7 days
    val reason: String = "",   // human-readable recent cause
)

/** Projection data for a goal — projected completion vs deadline with pace status. */
data class GoalProjectionInfo(
    val projectedDateStr: String,       // formatted e.g. "Apr 15"
    val deadlineDateStr: String,        // formatted e.g. "May 1"
    val daysDelta: Long,                // positive = behind, negative = ahead, 0 = on track
    val percentDelta: Float,            // percentage of total duration that's behind/ahead (0-1 range)
    val ratePerDay: Double,             // current pace per day
    val unit: String,
)

/** Color tier for goal projection chip. */
enum class ProjectionTier { GREEN, YELLOW, ORANGE, RED }

/** A natural-language insight card. */
data class InsightCard(
    val emoji: String,
    val title: String,
    val subtitle: String,
)

/** Weekly completion rate data point — % of daily targets hit. */
data class CompletionRatePoint(
    val weekLabel: String,
    val hitRate: Float,  // 0-1
)
