package com.momentum.app.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.*
import com.momentum.app.data.repository.LogRepository
import com.momentum.app.data.repository.ProjectRepository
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
) : ViewModel() {

    private val _year = MutableStateFlow(LocalDate.now().year)
    val year: StateFlow<Int> = _year.asStateFlow()

    private val _month = MutableStateFlow(LocalDate.now().monthValue)
    val month: StateFlow<Int> = _month.asStateFlow()

    private val _projects = MutableStateFlow<List<ProjectEntity>>(emptyList())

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

    fun selectDay(date: String) {
        _selectedDay.value = date
        loadDayDetail(date)
    }

    fun dismissDayDetail() {
        _selectedDay.value = null
        _dayDetail.value = null
    }

    fun logProgress(date: String, amount: Double, note: String, projectId: String, unit: String) {
        viewModelScope.launch {
            logRepo.addLog(projectId, date, amount, note, unit)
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

            // Combine all goals' logs + all tasks
            val projects = _projects.value
            val tasks = taskDao.getTasksForRange(startDate, endDate)
            val tasksByDate = tasks.groupBy { it.dueDate }

            days.forEach { date ->
                var totalLogged = 0.0
                var goalCount = 0

                // Sum logs across all goals for this date
                projects.forEach { project ->
                    val logged = logDao.getLoggedForDate(project.id, date)
                    if (logged > 0) {
                        totalLogged += logged
                        goalCount++
                    }
                }

                val dayTasks = tasksByDate[date] ?: emptyList()

                map[date] = DayInfo(
                    date = date,
                    logged = totalLogged,
                    hasLog = goalCount > 0,
                    goalActivityCount = goalCount,
                    taskCount = dayTasks.size,
                    completedTaskCount = dayTasks.count { it.completedAt != null },
                )
            }

            _dayData.value = map
        }
    }

    private fun loadDayDetail(date: String) {
        viewModelScope.launch {
            val projects = _projects.value

            // Gather logs per goal
            val allLogs = mutableListOf<LogEntity>()
            val goalSummaries = mutableListOf<DayGoalSummary>()

            projects.forEach { project ->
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

            _dayDetail.value = DayDetail(
                date = date,
                required = 0.0,
                logged = allLogs.sumOf { it.amount },
                remaining = 0.0,
                logs = allLogs,
                tasks = tasks,
                goalSummaries = goalSummaries,
            )
        }
    }
}
