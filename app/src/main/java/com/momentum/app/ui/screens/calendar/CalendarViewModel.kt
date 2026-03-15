package com.momentum.app.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.MilestoneDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.*
import com.momentum.app.data.repository.LogRepository
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val projectRepo: ProjectRepository,
    private val logDao: LogDao,
    private val logRepo: LogRepository,
    private val taskDao: TaskDao,
    private val milestoneDao: MilestoneDao,
) : ViewModel() {

    private val _year = MutableStateFlow(LocalDate.now().year)
    val year: StateFlow<Int> = _year.asStateFlow()

    private val _month = MutableStateFlow(LocalDate.now().monthValue)
    val month: StateFlow<Int> = _month.asStateFlow()

    private val _viewMode = MutableStateFlow(CalendarViewMode.PROJECT)
    val viewMode: StateFlow<CalendarViewMode> = _viewMode.asStateFlow()

    private val _projects = MutableStateFlow<List<ProjectEntity>>(emptyList())
    val projects: StateFlow<List<ProjectEntity>> = _projects.asStateFlow()

    private val _selectedProject = MutableStateFlow<ProjectEntity?>(null)
    val selectedProject: StateFlow<ProjectEntity?> = _selectedProject.asStateFlow()

    private val _dayData = MutableStateFlow<Map<String, DayInfo>>(emptyMap())
    val dayData: StateFlow<Map<String, DayInfo>> = _dayData.asStateFlow()

    private val _selectedDay = MutableStateFlow<String?>(null)
    val selectedDay: StateFlow<String?> = _selectedDay.asStateFlow()

    private val _dayDetail = MutableStateFlow<DayDetail?>(null)
    val dayDetail: StateFlow<DayDetail?> = _dayDetail.asStateFlow()

    init {
        viewModelScope.launch {
            projectRepo.getActiveProjects().collect { projects ->
                _projects.value = projects
                if (_selectedProject.value == null && projects.isNotEmpty()) {
                    _selectedProject.value = projects.first()
                }
                loadMonthData()
            }
        }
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

    fun selectProject(project: ProjectEntity?) {
        _selectedProject.value = project
        _viewMode.value = if (project != null) CalendarViewMode.PROJECT else CalendarViewMode.TASKS
        loadMonthData()
    }

    fun switchToTasksMode() {
        _selectedProject.value = null
        _viewMode.value = CalendarViewMode.TASKS
        loadMonthData()
    }

    fun selectDay(date: String) {
        _selectedDay.value = date
        loadDayDetail(date)
    }

    fun dismissDayDetail() {
        _selectedDay.value = null
        _dayDetail.value = null
    }

    fun logProgress(date: String, amount: Double, note: String) {
        val project = _selectedProject.value ?: return
        viewModelScope.launch {
            logRepo.addLog(project.id, date, amount, note, project.unit)
            loadMonthData()
            loadDayDetail(date)
        }
    }

    private fun loadMonthData() {
        viewModelScope.launch {
            val days = DateUtils.getDaysInMonth(_year.value, _month.value)
            val startDate = days.first()
            val endDate = days.last()
            val map = mutableMapOf<String, DayInfo>()

            when (_viewMode.value) {
                CalendarViewMode.PROJECT -> {
                    val project = _selectedProject.value ?: return@launch
                    val milestones = milestoneDao.getForProject(project.id)

                    days.forEach { date ->
                        val logged = logDao.getLoggedForDate(project.id, date)
                        val totalLogged = logDao.getTotalLogged(project.id)
                        val daily = DailyTargetEngine.compute(
                            project, totalLogged, logged, milestones, todayStr = date,
                        )
                        map[date] = DayInfo(
                            date = date,
                            logged = logged,
                            required = daily.finalRequired,
                            hasLog = logged > 0,
                        )
                    }
                }
                CalendarViewMode.TASKS -> {
                    val tasks = taskDao.getTasksForRange(startDate, endDate)
                    val tasksByDate = tasks.groupBy { it.dueDate }
                    days.forEach { date ->
                        val dayTasks = tasksByDate[date] ?: emptyList()
                        map[date] = DayInfo(
                            date = date,
                            taskCount = dayTasks.size,
                            completedTaskCount = dayTasks.count { it.completedAt != null },
                        )
                    }
                }
            }

            _dayData.value = map
        }
    }

    private fun loadDayDetail(date: String) {
        viewModelScope.launch {
            val project = _selectedProject.value
            val logs = if (project != null) logDao.getLogsForDate(project.id, date) else emptyList()
            val tasks = taskDao.getTasksForRange(date, date)
            val logged = logs.sumOf { it.amount }
            val required = if (project != null) {
                val total = logDao.getTotalLogged(project.id)
                val milestones = milestoneDao.getForProject(project.id)
                DailyTargetEngine.compute(project, total, logged, milestones, todayStr = date).finalRequired
            } else 0.0

            _dayDetail.value = DayDetail(
                date = date,
                required = required,
                logged = logged,
                remaining = (required - logged).coerceAtLeast(0.0),
                logs = logs,
                tasks = tasks,
            )
        }
    }
}
