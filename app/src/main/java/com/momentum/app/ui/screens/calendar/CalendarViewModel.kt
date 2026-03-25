package com.momentum.app.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.MilestoneDao
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.*
import com.momentum.app.data.repository.LogRepository
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * ViewModel for the Calendar screen.
 * Manages month navigation, per-day data loading with intensity tiers and task dots,
 * project selection for filtered heatmaps, and day detail computation.
 */
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val projectRepo: ProjectRepository,
    private val logDao: LogDao,
    private val logRepo: LogRepository,
    private val taskDao: TaskDao,
    private val milestoneDao: MilestoneDao,
    private val settingsDao: SettingsDao,
) : ViewModel() {

    private val _year = MutableStateFlow(LocalDate.now().year)
    val year: StateFlow<Int> = _year.asStateFlow()

    private val _month = MutableStateFlow(LocalDate.now().monthValue)
    val month: StateFlow<Int> = _month.asStateFlow()

    private val _projects = MutableStateFlow<List<ProjectEntity>>(emptyList())
    val projects: StateFlow<List<ProjectEntity>> = _projects.asStateFlow()

    private val _selectedProject = MutableStateFlow<ProjectEntity?>(null)
    val selectedProject: StateFlow<ProjectEntity?> = _selectedProject.asStateFlow()

    private val _dayData = MutableStateFlow<Map<String, DayInfo>>(emptyMap())
    val dayData: StateFlow<Map<String, DayInfo>> = _dayData.asStateFlow()

    private var loadMonthJob: Job? = null
    private var loadDayJob: Job? = null

    private val _selectedDay = MutableStateFlow<String?>(null)
    val selectedDay: StateFlow<String?> = _selectedDay.asStateFlow()

    private val _dayDetail = MutableStateFlow<DayDetail?>(null)
    val dayDetail: StateFlow<DayDetail?> = _dayDetail.asStateFlow()

    private val _tipDismissed = MutableStateFlow(true)
    val tipDismissed: StateFlow<Boolean> = _tipDismissed.asStateFlow()

    init {
        viewModelScope.launch {
            projectRepo.getActiveProjects().collect { projects ->
                _projects.value = projects
                loadMonthData()
            }
        }
        viewModelScope.launch {
            _tipDismissed.value = settingsDao.get("tip_calendar_shown") != null
        }
    }

    /** Permanently dismisses the onboarding tip for the calendar screen. */
    fun dismissTip() {
        _tipDismissed.value = true
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("tip_calendar_shown", "true"))
        }
    }

    /** Selects a goal for the progress heatmap and reloads month data. */
    fun selectProject(project: ProjectEntity?) {
        _selectedProject.value = project
        loadMonthData()
    }

    fun prevMonth() {
        val date = LocalDate.of(_year.value, _month.value, 1).minusMonths(1)
        _year.value = date.year
        _month.value = date.monthValue
        loadMonthData()
    }

    fun nextMonth() {
        val date = LocalDate.of(_year.value, _month.value, 1).plusMonths(1)
        _year.value = date.year
        _month.value = date.monthValue
        loadMonthData()
    }

    fun goToToday() {
        val now = LocalDate.now()
        _year.value = now.year
        _month.value = now.monthValue
        loadMonthData()
    }

    /** Selects a day and loads its detail (logs, tasks, goal summaries). */
    fun selectDay(date: String) {
        _selectedDay.value = date
        loadDayDetail(date)
    }

    fun dismissDayDetail() {
        _selectedDay.value = null
        _dayDetail.value = null
    }

    /** Toggles a task's completion status and refreshes the day detail. */
    fun toggleTask(taskId: String) {
        viewModelScope.launch {
            val task = taskDao.getById(taskId) ?: return@launch
            if (task.completedAt != null) {
                taskDao.setCompleted(taskId, null)
            } else {
                taskDao.setCompleted(taskId, com.momentum.app.util.DateUtils.today())
            }
            // Refresh day detail
            _selectedDay.value?.let { selectDay(it) }
        }
    }

    /** Logs progress for a specific date and refreshes the calendar data. */
    fun logProgress(date: String, amount: Double, note: String, projectId: String, unit: String) {
        viewModelScope.launch {
            logRepo.addLog(projectId, date, amount, note, unit)
            loadMonthData()
            loadDayDetail(date)
        }
    }

    private fun loadMonthData() {
        loadMonthJob?.cancel()
        loadMonthJob = viewModelScope.launch {
            val days = DateUtils.getDaysInMonth(_year.value, _month.value)
            val startDate = days.first()
            val endDate = days.last()
            val map = mutableMapOf<String, DayInfo>()

            val project = _selectedProject.value
            val allProjects = _projects.value
            val tasks = taskDao.getTasksForRange(startDate, endDate)
            val tasksByDate = tasks.groupBy { it.dueDate }
            val goalColorMap = allProjects.associate { it.id to it.color }

            // Pre-fetch per-goal totals and milestones once (not per-day)
            val totalLoggedByGoal = allProjects.associate { it.id to logDao.getTotalLogged(it.id) }
            val milestonesByGoal = allProjects.associate { it.id to milestoneDao.getForProject(it.id) }

            // Pre-fetch daily log totals per goal for the month range
            data class GoalDayLog(val projectId: String, val color: String, val logged: Double)
            val logsByDate: Map<String, List<GoalDayLog>> = if (project == null) {
                val result = mutableMapOf<String, MutableList<GoalDayLog>>()
                allProjects.forEach { p ->
                    val goalLogs = logDao.getDailyTotalsForRange(p.id, startDate, endDate)
                    goalLogs.filter { it.total > 0 }.forEach { dt ->
                        result.getOrPut(dt.date) { mutableListOf() }
                            .add(GoalDayLog(p.id, p.color, dt.total))
                    }
                }
                result
            } else emptyMap()

            // Pre-fetch single-goal daily totals to avoid per-day queries
            val singleGoalDailyTotals: Map<String, Double> = if (project != null) {
                logDao.getDailyTotalsForRange(project.id, startDate, endDate)
                    .associate { it.date to it.total }
            } else emptyMap()

            days.forEach { date ->
                val dayTasks = tasksByDate[date] ?: emptyList()

                if (project != null) {
                    // ── Single goal selected ──
                    val logged = singleGoalDailyTotals[date] ?: 0.0
                    val totalLogged = totalLoggedByGoal[project.id] ?: 0.0
                    val ms = milestonesByGoal[project.id] ?: emptyList()
                    val required = DailyTargetEngine.compute(
                        project, totalLogged, logged, ms, todayStr = date
                    ).finalRequired

                    val intensity = when {
                        logged <= 0 -> 0
                        required > 0 && logged >= required -> 2
                        required > 0 -> 1
                        else -> 2 // no target set, any log = full
                    }
                    val stripes = if (logged > 0) listOf(GoalStripe(project.color, intensity)) else emptyList()

                    // Task dots filtered to this goal
                    val filteredTasks = dayTasks.filter { it.goalId == project.id }
                    val dots = buildTaskDots(filteredTasks, goalColorMap)

                    map[date] = DayInfo(
                        date = date,
                        logged = logged,
                        required = required,
                        hasLog = logged > 0,
                        goalActivityCount = if (logged > 0) 1 else 0,
                        taskCount = filteredTasks.size,
                        completedTaskCount = filteredTasks.count { it.completedAt != null },
                        goalStripes = stripes,
                        taskDots = dots,
                    )
                } else {
                    // ── "All" mode ──
                    val dayLogs = logsByDate[date] ?: emptyList()

                    val stripes = dayLogs.mapNotNull { gl ->
                        val p = allProjects.find { it.id == gl.projectId } ?: return@mapNotNull null
                        val tl = totalLoggedByGoal[gl.projectId] ?: 0.0
                        val ms = milestonesByGoal[gl.projectId] ?: emptyList()
                        val required = DailyTargetEngine.compute(
                            p, tl, gl.logged, ms, todayStr = date
                        ).finalRequired
                        val intensity = when {
                            gl.logged <= 0 -> 0
                            required > 0 && gl.logged >= required -> 2
                            required > 0 -> 1
                            else -> 2
                        }
                        GoalStripe(gl.color, intensity)
                    }.take(5) // cap at 5 stripes

                    val dots = buildTaskDots(dayTasks, goalColorMap)

                    map[date] = DayInfo(
                        date = date,
                        logged = dayLogs.sumOf { it.logged },
                        required = 0.0,
                        hasLog = dayLogs.isNotEmpty(),
                        goalActivityCount = dayLogs.size,
                        taskCount = dayTasks.size,
                        completedTaskCount = dayTasks.count { it.completedAt != null },
                        goalStripes = stripes,
                        taskDots = dots,
                    )
                }
            }

            _dayData.value = map
        }
    }

    private fun buildTaskDots(tasks: List<TaskEntity>, goalColorMap: Map<String, String>): List<TaskDot> {
        if (tasks.isEmpty()) return emptyList()
        val sorted = tasks.sortedBy { if (it.completedAt != null) 1 else 0 } // pending first
        if (sorted.size <= 3) {
            return sorted.map { t ->
                TaskDot(color = t.goalId?.let { goalColorMap[it] }, completed = t.completedAt != null)
            }
        }
        val first2 = sorted.take(2).map { t ->
            TaskDot(color = t.goalId?.let { goalColorMap[it] }, completed = t.completedAt != null)
        }
        return first2 + TaskDot(color = null, completed = false, isOverflow = true)
    }

    private fun loadDayDetail(date: String) {
        loadDayJob?.cancel()
        loadDayJob = viewModelScope.launch {
            val selectedProject = _selectedProject.value

            // When a project is selected, show only that project's data
            val projectsToShow = if (selectedProject != null) {
                listOf(selectedProject)
            } else {
                _projects.value
            }

            val allLogs = mutableListOf<LogEntity>()
            val goalSummaries = mutableListOf<DayGoalSummary>()

            projectsToShow.forEach { project ->
                val logs = logDao.getLogsForDate(project.id, date)
                allLogs.addAll(logs)
                val logged = logs.sumOf { it.amount }
                if (logged > 0) {
                    goalSummaries.add(DayGoalSummary(
                        goalName = project.name,
                        goalColor = project.color,
                        goalUnit = project.unit,
                        logged = logged,
                    ))
                }
            }

            val tasks = taskDao.getTasksForRange(date, date)
            val totalLogged = allLogs.sumOf { it.amount }

            val required = if (selectedProject != null) {
                val total = logDao.getTotalLogged(selectedProject.id)
                val milestones = milestoneDao.getForProject(selectedProject.id)
                val logged = logDao.getLoggedForDate(selectedProject.id, date)
                DailyTargetEngine.compute(selectedProject, total, logged, milestones, todayStr = date).finalRequired
            } else 0.0

            _dayDetail.value = DayDetail(
                date = date,
                required = required,
                logged = if (selectedProject != null)
                    logDao.getLoggedForDate(selectedProject.id, date) else totalLogged,
                remaining = if (required > 0) (required - (logDao.getLoggedForDate(selectedProject?.id ?: "", date))).coerceAtLeast(0.0) else 0.0,
                logs = if (selectedProject != null)
                    logDao.getLogsForDate(selectedProject.id, date) else allLogs,
                tasks = tasks,
                goalSummaries = goalSummaries,
            )
        }
    }
}
