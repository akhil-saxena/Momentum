package com.momentum.app.ui.screens.calendar

import com.momentum.app.ui.screens.habits.buildHabitItem
import com.momentum.app.ui.screens.habits.HabitItem
import com.momentum.app.engine.HabitEngine
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.MilestoneDao
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.*
import com.momentum.app.data.repository.LogRepository
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.data.repository.TaskRepository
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
    private val taskRepo: TaskRepository,
    private val milestoneDao: MilestoneDao,
    private val settingsDao: SettingsDao,
    noteRepo: com.momentum.app.data.repository.NoteRepository,
    private val habitRepo: com.momentum.app.data.repository.HabitRepository,
) : ViewModel() {

    private val _year = MutableStateFlow(LocalDate.now().year)
    private val _month = MutableStateFlow(LocalDate.now().monthValue)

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

    /** The journal entry for the day whose sheet is open, if there is one. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val dayJournal: StateFlow<JournalEntryEntity?> = _selectedDay
        .flatMapLatest { day -> if (day == null) flowOf(null) else noteRepo.observeEntry(day) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Habits that apply on the day whose sheet is open, with that day's count. */
    val dayHabits: StateFlow<List<HabitItem>> = combine(
        habitRepo.observeActive(),
        habitRepo.observeLogsSince(LocalDate.now().minusDays(HabitEngine.LOOKBACK_DAYS).toString()),
        _selectedDay,
    ) { active, logs, day ->
        if (day == null) return@combine emptyList()
        val byHabit = logs.groupBy { it.habitId }
        val date = LocalDate.parse(day)
        active.map { buildHabitItem(it, byHabit[it.id].orEmpty(), LocalDate.now(), date) }
            .filter { it.scheduled || it.count > 0 }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** One tap on a habit's check for the open day; days that have not happened are ignored. */
    fun stepHabit(habit: com.momentum.app.data.model.HabitEntity) {
        val day = _selectedDay.value ?: return
        if (LocalDate.parse(day).isAfter(LocalDate.now())) return
        viewModelScope.launch {
            habitRepo.step(habit, day)
            loadMonthData() // the day's marker may have changed
        }
    }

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

    /** Shows the given month; called as the calendar pager settles on a page. */
    fun setMonth(year: Int, month: Int) {
        if (year == _year.value && month == _month.value) return
        _year.value = year
        _month.value = month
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

    /**
     * Toggles a task's completion status and refreshes the day detail.
     *
     * Routed through [TaskRepository] so recurrence and due-date alerts behave the same way as
     * on the Tasks tab; toggling here used to hit the DAO directly and skip both.
     */
    fun toggleTask(taskId: String) {
        viewModelScope.launch {
            val task = taskDao.getById(taskId) ?: return@launch
            if (task.completedAt != null) {
                taskRepo.uncomplete(taskId)
            } else {
                taskRepo.completeWithRecurrence(taskId)
            }
            // Refresh both the month grid (a recurrence may have added a future task) and the day
            loadMonthData()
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
            // The months either side are loaded too, so a page is already filled in while
            // it is being swiped into view.
            val shown = java.time.YearMonth.of(_year.value, _month.value)
            val days = (-1L..1L).flatMap { offset ->
                val ym = shown.plusMonths(offset)
                DateUtils.getDaysInMonth(ym.year, ym.monthValue)
            }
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

            // Habits: which were scheduled each day that has happened, and how many were done.
            // Left out when the calendar is filtered to one goal.
            val todayDate = LocalDate.now()
            val habitDays: Map<String, Pair<Int, Int>> = if (project == null) {
                val habits = habitRepo.observeActive().first()
                val counts = habitRepo.observeLogsSince(startDate).first().groupBy { it.habitId }
                    .mapValues { (_, logs) -> logs.associate { it.date to it.count } }
                days.mapNotNull { date ->
                    val day = LocalDate.parse(date)
                    if (day.isAfter(todayDate)) return@mapNotNull null
                    val due = habits.filter { h ->
                        HabitEngine.isScheduled(h.days, runCatching { LocalDate.parse(h.startDate) }.getOrDefault(todayDate), day)
                    }
                    if (due.isEmpty()) null
                    else date to (due.size to due.count { h -> (counts[h.id]?.get(date) ?: 0) >= h.targetCount })
                }.toMap()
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
                        habitCount = habitDays[date]?.first ?: 0,
                        habitsDone = habitDays[date]?.second ?: 0,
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
                        goalIcon = project.icon,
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
