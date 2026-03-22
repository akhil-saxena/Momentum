package com.momentum.app.ui.screens.goals

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.MilestoneDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.*
import com.momentum.app.data.repository.LogRepository
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.model.DailyTrendPoint
import com.momentum.app.data.model.GoalStats
import com.momentum.app.engine.AnalyticsEngine
import com.momentum.app.engine.BadgeEngine
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.engine.MilestoneEngine
import com.momentum.app.engine.StreakEngine
import com.momentum.app.service.TimerService
import com.momentum.app.ui.sound.SoundManager
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import android.content.Context
import android.content.Intent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * ViewModel for the Goal Detail screen.
 * Manages progress state, daily target computation, milestone evaluation, badge tracking,
 * timer functionality, and CRUD operations for logs, milestones, and tasks.
 */
@HiltViewModel
class GoalDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val projectRepo: ProjectRepository,
    private val logRepo: LogRepository,
    private val logDao: LogDao,
    private val milestoneDao: MilestoneDao,
    private val taskDao: TaskDao,
    @ApplicationContext private val appContext: Context,
    val soundManager: SoundManager,
) : ViewModel() {

    private val projectId: String = savedStateHandle["id"] ?: ""

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _project = MutableStateFlow<ProjectEntity?>(null)
    val project: StateFlow<ProjectEntity?> = _project.asStateFlow()

    private val _todayStats = MutableStateFlow(TodayStats(0.0, 0.0, 0.0))
    val todayStats: StateFlow<TodayStats> = _todayStats.asStateFlow()

    private val _totalLogged = MutableStateFlow(0.0)
    val totalLogged: StateFlow<Double> = _totalLogged.asStateFlow()

    private val _recentLogs = MutableStateFlow<List<LogEntity>>(emptyList())
    val recentLogs: StateFlow<List<LogEntity>> = _recentLogs.asStateFlow()

    private val _milestones = MutableStateFlow<List<MilestoneEntity>>(emptyList())
    val milestones: StateFlow<List<MilestoneEntity>> = _milestones.asStateFlow()

    private val _tasks = MutableStateFlow<List<TaskEntity>>(emptyList())
    val tasks: StateFlow<List<TaskEntity>> = _tasks.asStateFlow()

    private val _badges = MutableStateFlow(BadgeState())
    val badges: StateFlow<BadgeState> = _badges.asStateFlow()

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _trendData = MutableStateFlow<List<DailyTrendPoint>>(emptyList())
    val trendData: StateFlow<List<DailyTrendPoint>> = _trendData.asStateFlow()

    private val _heatmapData = MutableStateFlow<List<DailyTotal>>(emptyList())
    val heatmapData: StateFlow<List<DailyTotal>> = _heatmapData.asStateFlow()

    private val _goalStats = MutableStateFlow<GoalStats?>(null)
    val goalStats: StateFlow<GoalStats?> = _goalStats.asStateFlow()

    private val _goalStrength = MutableStateFlow<GoalStrength?>(null)
    val goalStrength: StateFlow<GoalStrength?> = _goalStrength.asStateFlow()

    private val _streak = MutableStateFlow(0)
    val streak: StateFlow<Int> = _streak.asStateFlow()

    private val _showConfetti = MutableStateFlow(false)
    val showConfetti: StateFlow<Boolean> = _showConfetti.asStateFlow()

    /** Non-null when the timer was just stopped and the log modal should open with a pre-filled amount. */
    private val _timerLogAmount = MutableStateFlow<Double?>(null)
    val timerLogAmount: StateFlow<Double?> = _timerLogAmount.asStateFlow()

    fun clearTimerLogAmount() { _timerLogAmount.value = null }

    /** Non-null when today's logged amount is a personal best (highest single-day total). */
    private val _personalBestAmount = MutableStateFlow<Double?>(null)
    val personalBestAmount: StateFlow<Double?> = _personalBestAmount.asStateFlow()

    private val _maxAllowable = MutableStateFlow<Double?>(null)
    val maxAllowable: StateFlow<Double?> = _maxAllowable.asStateFlow()

    fun clearPersonalBest() { _personalBestAmount.value = null }

    fun refreshMaxAllowable() {
        viewModelScope.launch { _maxAllowable.value = getMaxAllowable() }
    }

    /** Non-null when the current streak hits a milestone (7, 14, 30, 50, 100). */
    private val _streakMilestone = MutableStateFlow<Int?>(null)
    val streakMilestone: StateFlow<Int?> = _streakMilestone.asStateFlow()

    fun clearStreakMilestone() { _streakMilestone.value = null }

    private var timerJob: Job? = null

    init {
        restoreTimerFromService()
        loadAll()
    }

    /**
     * If the foreground service is still running (user navigated away and came back),
     * restore the local timer state from SharedPreferences.
     */
    private fun restoreTimerFromService() {
        if (TimerService.isRunning(appContext) && TimerService.getProjectId(appContext) == projectId) {
            val startTime = TimerService.getStartTime(appContext)
            val elapsed = (System.currentTimeMillis() - startTime) / 1000
            _timerState.value = TimerState(
                isRunning = true,
                mode = TimerMode.STOPWATCH,
                startTimeMillis = startTime,
                elapsedSeconds = elapsed,
            )
            startTickerJob(startTime)
        }
    }

    fun refresh() { loadAll() }

    private fun loadAll() {
        viewModelScope.launch {
            _isLoading.value = true
            val p = projectRepo.getById(projectId) ?: run {
                _isLoading.value = false
                return@launch
            }
            _project.value = p

            val today = DateUtils.today()
            val total = logDao.getTotalLogged(projectId)
            val loggedToday = logDao.getLoggedForDate(projectId, today)
            val milestones = milestoneDao.getForProject(projectId)

            _totalLogged.value = total
            _milestones.value = milestones

            val daily = DailyTargetEngine.compute(
                project = p, totalLogged = total, loggedToday = loggedToday,
                milestones = milestones, todayStr = today,
            )
            val remaining = (daily.finalRequired - loggedToday).coerceAtLeast(0.0)
            _todayStats.value = TodayStats(daily.finalRequired, loggedToday, remaining)

            _recentLogs.value = logDao.getLogsPaginated(projectId, 5, 0)
            _tasks.value = taskDao.getTasksForGoal(projectId)

            // Badges
            val streak = StreakEngine.computeStreak(projectId, logDao, p.restDays, today)
            _streak.value = streak
            val logCount = logDao.getLogCount(projectId)
            val projectCount = projectRepo.getActiveProjectCount()
            val stats = BadgeStats(logCount, streak, projectCount, total)
            _badges.value = BadgeState(
                earned = BadgeEngine.getEarned(stats),
                next = BadgeEngine.getNextProgress(stats),
            )

            // Evaluate milestones
            val evalResult = MilestoneEngine.evaluate(milestones, total, p, today)
            if (evalResult.justCompleted) {
                _showConfetti.value = true
                evalResult.milestones.forEach { m ->
                    if (m.status != "pending") milestoneDao.updateStatus(m.id, m.status)
                }
                _milestones.value = evalResult.milestones
            }

            _isLoading.value = false
            loadAnalytics()
        }
    }

    private fun loadAnalytics() {
        viewModelScope.launch {
            val projectEntity = _project.value ?: return@launch
            val today = DateUtils.today()
            val startDate = java.time.LocalDate.parse(today).minusDays(90).toString()
            val dailyTotals = projectRepo.getGoalDailyTotals(projectEntity.id, startDate, today)

            _trendData.value = AnalyticsEngine.computeDailyTrend(
                dailyTotals = dailyTotals,
                dailyTarget = if ((projectEntity.totalTarget ?: 0.0) > 0) {
                    val daysLeft = DateUtils.daysFromNow(projectEntity.deadline ?: today)
                    if (daysLeft > 0) (projectEntity.totalTarget!! - _totalLogged.value) / daysLeft else null
                } else null,
                todayStr = today,
            )
            _heatmapData.value = dailyTotals
            _goalStats.value = AnalyticsEngine.computeGoalStats(
                dailyTotals = dailyTotals,
                todayStr = today,
                startDate = projectEntity.startDate,
                unit = projectEntity.unit,
                totalTarget = projectEntity.totalTarget,
                totalLogged = _totalLogged.value,
            )
            _goalStrength.value = AnalyticsEngine.computeGoalStrength(
                dailyTotals = dailyTotals,
                todayStr = today,
                startDate = projectEntity.startDate,
            )
        }
    }

    /** Result of a log action for UI feedback. */
    data class LogResult(val amount: Double, val unit: String, val dailyTargetHit: Boolean)

    private val _lastLogResult = MutableStateFlow<LogResult?>(null)
    val lastLogResult: StateFlow<LogResult?> = _lastLogResult.asStateFlow()
    fun clearLogResult() { _lastLogResult.value = null }

    /** Records a progress log entry and checks for goal completion and daily target achievements. */
    /** Computes the max allowable log amount for today based on unit type and daily caps. */
    suspend fun getMaxAllowable(): Double? {
        val project = _project.value ?: return null
        val unit = project.unit.lowercase()
        val isTime = unit in listOf("hours", "hour", "hrs", "hr", "minutes", "minute", "min")
        if (!isTime) return null // no cap for non-time units

        val today = DateUtils.today()
        // Only count THIS project's logs for today — not all projects
        val loggedToday = logDao.getLoggedForDate(projectId, today)
        val cap = if (unit in listOf("minutes", "minute", "min")) 1440.0 else 24.0
        return (cap - loggedToday).coerceAtLeast(0.0)
    }

    fun logProgress(amount: Double, note: String) {
        viewModelScope.launch {
            val unit = _project.value?.unit ?: ""
            logRepo.addLog(projectId, DateUtils.today(), amount, note, unit)

            // Check if goal just reached 100% (confetti-once)
            val project = projectRepo.getById(projectId)
            val totalLogged = logDao.getTotalLogged(projectId)
            if (project != null && project.totalTarget != null &&
                totalLogged >= project.totalTarget && project.confettiShown == 0
            ) {
                _showConfetti.value = true
                projectRepo.setConfettiShown(projectId)
            }

            // Check if daily target was met for snackbar feedback
            val today = DateUtils.today()
            val loggedToday = logDao.getLoggedForDate(projectId, today)
            val dailyHit = project != null && project.dailyTarget > 0 && loggedToday >= project.dailyTarget
            _lastLogResult.value = LogResult(amount, unit, dailyHit)
            Analytics.progressLogged("manual")

            // Check for personal best (highest single-day total)
            val allDailyTotals = logDao.getDailyTotals(projectId, 365)
            val previousMax = allDailyTotals
                .filter { it.date != today }
                .maxOfOrNull { it.total } ?: 0.0
            if (loggedToday > previousMax && previousMax > 0) {
                _personalBestAmount.value = loggedToday
            }

            // Check for streak milestone
            val restDays = project?.restDays ?: "[]"
            val currentStreak = StreakEngine.computeStreak(projectId, logDao, restDays, today)
            val milestones = listOf(7, 14, 30, 50, 100)
            if (currentStreak in milestones) {
                _streakMilestone.value = currentStreak
            }

            // Refresh home screen widget
            appContext.sendBroadcast(Intent("com.momentum.app.WIDGET_REFRESH"))

            loadAll()
        }
    }

    /** Starts a foreground timer for tracking time-based progress. */
    fun startTimer(mode: TimerMode) {
        val startTime = System.currentTimeMillis()
        _timerState.value = TimerState(
            isRunning = true,
            mode = mode,
            startTimeMillis = startTime,
            elapsedSeconds = 0,
        )
        startTickerJob(startTime)
        Analytics.timerStarted()

        // Start foreground service
        TimerService.start(appContext, projectId, startTime)
    }

    private fun startTickerJob(startTime: Long) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val elapsed = (System.currentTimeMillis() - startTime) / 1000
                _timerState.value = _timerState.value.copy(elapsedSeconds = elapsed)
            }
        }
    }

    /** Stops the running timer and converts elapsed time to a pre-filled log amount. */
    fun stopTimer() {
        timerJob?.cancel()
        val elapsed = _timerState.value.elapsedSeconds
        _timerState.value = TimerState()
        Analytics.timerStopped(elapsed)

        // Stop foreground service
        TimerService.stop(appContext)

        // Convert elapsed time to the project's unit and expose it so the UI can open the log modal
        if (elapsed > 0) {
            val unit = _project.value?.unit ?: "hours"
            val minutes = elapsed / 60.0
            val amount = if (unit == "hours") minutes / 60.0 else minutes
            _timerLogAmount.value = amount
        }
    }

    /** Updates an existing log entry's amount and note. */
    fun editLog(id: String, amount: Double, note: String) {
        viewModelScope.launch {
            logRepo.updateLog(id, amount, note)
            Analytics.logEdited()
            loadAll()
        }
    }

    /** Deletes a log entry and refreshes all computed stats. */
    fun deleteLog(id: String) {
        viewModelScope.launch {
            logRepo.deleteLog(id)
            Analytics.logDeleted()
            loadAll()
        }
    }

    /** Marks a task as completed with today's date. */
    fun completeTask(id: String) {
        viewModelScope.launch {
            taskDao.setCompleted(id, DateUtils.today())
            Analytics.taskCompleted()
            _tasks.value = taskDao.getTasksForGoal(projectId)
        }
    }

    fun dismissConfetti() {
        _showConfetti.value = false
    }

    // ---- Milestone CRUD ----

    /** Updates a milestone's name, date, or target percentage. */
    fun updateMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch {
            milestoneDao.upsert(milestone)
            _milestones.value = milestoneDao.getForProject(projectId)
        }
    }

    /** Permanently removes a milestone. */
    fun deleteMilestone(id: String) {
        viewModelScope.launch {
            milestoneDao.delete(id)
            _milestones.value = milestoneDao.getForProject(projectId)
        }
    }

    // ---- Task creation from goal detail ----

    /** Creates a new task linked to this goal. */
    fun createTask(title: String, dueDate: String? = null, notes: String? = null) {
        viewModelScope.launch {
            val task = TaskEntity(
                id = UUID.randomUUID().toString(),
                title = title,
                dueDate = dueDate,
                goalId = projectId,
                notes = notes,
                createdAt = DateUtils.today(),
            )
            taskDao.upsert(task)
            _tasks.value = taskDao.getTasksForGoal(projectId)
        }
    }
}
