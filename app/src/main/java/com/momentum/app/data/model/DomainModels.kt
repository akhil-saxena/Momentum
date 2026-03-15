package com.momentum.app.data.model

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

data class DailyPlan(
    val id: String,
    val projectId: String,
    val date: String,
    val plannedAmount: Double,
    val isSkipped: Boolean = false,
)

enum class ProjectHealth { ON_TRACK, AT_RISK, BEHIND }

data class TodayStats(
    val required: Double,
    val logged: Double,
    val remaining: Double,
)

data class WeeklySummary(
    val totalLogged: Double,
    val avgPerDay: Double,
    val completionPercent: Double,
    val activeStreak: Int,
    val bestDay: BestDay?,
)

data class BestDay(
    val date: String,
    val amount: Double,
)

data class MilestoneHealth(
    val milestone: MilestoneEntity,
    val targetAmount: Double,
    val currentAmount: Double,
    val targetPercent: Double,
    val currentPercent: Double,
    val daysLeft: Long,
    val requiredPerDay: Double,
)

data class BadgeStats(
    val totalLogs: Int,
    val streak: Int,
    val projectsCount: Int,
    val totalHours: Double,
)

data class Badge(
    val id: String,
    val title: String,
    val icon: String,
    val iconColor: String,
    val iconBg: String,
    val description: String,
)

data class BadgeProgress(
    val badge: Badge,
    val current: Double,
    val target: Double,
    val percent: Double,
)

data class Quote(
    val text: String,
    val author: String,
)

data class ProjectProjection(
    val completionDate: String?,
    val status: ProjectionStatus,
    val delayDays: Long,
)

enum class ProjectionStatus { EARLY, ON_TIME, DELAYED }

enum class TimerMode { STOPWATCH }

data class TimerState(
    val isRunning: Boolean = false,
    val mode: TimerMode = TimerMode.STOPWATCH,
    val startTimeMillis: Long = 0L,
    val elapsedSeconds: Long = 0L,
)

data class BadgeState(
    val earned: List<Badge> = emptyList(),
    val next: BadgeProgress? = null,
)

data class TaskWithGoal(
    val task: TaskEntity,
    val goalName: String?,
    val goalColor: String?,
)

enum class CalendarViewMode { TASKS, PROJECT }

data class DayInfo(
    val date: String,
    val logged: Double = 0.0,
    val required: Double = 0.0,
    val taskCount: Int = 0,
    val completedTaskCount: Int = 0,
    val hasLog: Boolean = false,
    val goalActivityCount: Int = 0,
)

data class DayGoalSummary(
    val goalName: String,
    val goalColor: String,
    val goalUnit: String,
    val logged: Double,
)

data class DayDetail(
    val date: String,
    val required: Double,
    val logged: Double,
    val remaining: Double,
    val logs: List<LogEntity>,
    val tasks: List<TaskEntity>,
    val goalSummaries: List<DayGoalSummary> = emptyList(),
)
