package com.momentum.app.ui.screens.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.model.*
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.data.repository.TagRepository
import com.momentum.app.engine.AnalyticsEngine
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.QuoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

/**
 * ViewModel for the Goals dashboard screen.
 * Manages the list of active projects, tag-based filtering, daily motivational quotes,
 * and project lifecycle actions (archive, unarchive, delete).
 */
@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val projectRepo: ProjectRepository,
    private val tagRepo: TagRepository,
    private val quoteRepo: QuoteRepository,
    private val settingsDao: SettingsDao,
    private val taskDao: com.momentum.app.data.dao.TaskDao,
    private val projectDao: com.momentum.app.data.dao.ProjectDao,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
) : ViewModel() {

    private val _projects = MutableStateFlow<List<ProjectDashboardItem>>(emptyList())
    val projects: StateFlow<List<ProjectDashboardItem>> = _projects.asStateFlow()

    private val _tags = MutableStateFlow<List<TagEntity>>(emptyList())
    val tags: StateFlow<List<TagEntity>> = _tags.asStateFlow()

    private val _selectedTagId = MutableStateFlow<String?>(null)
    val selectedTagId: StateFlow<String?> = _selectedTagId.asStateFlow()

    private val _quote = MutableStateFlow<Quote?>(null)
    val quote: StateFlow<Quote?> = _quote.asStateFlow()

    private val _archivedProjects = MutableStateFlow<List<ProjectEntity>>(emptyList())
    val archivedProjects: StateFlow<List<ProjectEntity>> = _archivedProjects.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Analytics / Insights state
    private val _insightsMode = MutableStateFlow(false)
    val insightsMode: StateFlow<Boolean> = _insightsMode.asStateFlow()

    private val _productivityScore = MutableStateFlow<ProductivityScore?>(null)
    val productivityScore: StateFlow<ProductivityScore?> = _productivityScore.asStateFlow()

    private val _weeklyTrend = MutableStateFlow<List<WeeklyTrendPoint>>(emptyList())
    val weeklyTrend: StateFlow<List<WeeklyTrendPoint>> = _weeklyTrend.asStateFlow()

    private val _goalDistribution = MutableStateFlow<List<GoalDistributionItem>>(emptyList())
    val goalDistribution: StateFlow<List<GoalDistributionItem>> = _goalDistribution.asStateFlow()

    private val _dayOfWeek = MutableStateFlow<List<DayOfWeekPoint>>(emptyList())
    val dayOfWeek: StateFlow<List<DayOfWeekPoint>> = _dayOfWeek.asStateFlow()

    private val _topStreaks = MutableStateFlow<List<Pair<String, Int>>>(emptyList())
    val topStreaks: StateFlow<List<Pair<String, Int>>> = _topStreaks.asStateFlow()

    // Weekly digest state
    private val _weeklyDigest = MutableStateFlow<WeeklyDigestData?>(null)
    val weeklyDigest: StateFlow<WeeklyDigestData?> = _weeklyDigest.asStateFlow()

    private val _showDigest = MutableStateFlow(false)
    val showDigest: StateFlow<Boolean> = _showDigest.asStateFlow()

    private var tagMappings: Map<String, List<String>> = emptyMap()

    val filteredProjects: StateFlow<List<ProjectDashboardItem>> =
        combine(_projects, _selectedTagId) { projects, tagId ->
            if (tagId == null) projects
            else {
                val projectIds = tagMappings
                    .filter { it.value.contains(tagId) }
                    .keys
                projects.filter { it.project.id in projectIds }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _tipDismissed = MutableStateFlow(true)
    val tipDismissed: StateFlow<Boolean> = _tipDismissed.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            tagRepo.getAllTags().collect { _tags.value = it }
        }
        viewModelScope.launch {
            _tipDismissed.value = settingsDao.get("tip_goals_shown") != null
        }
    }

    /** Permanently dismisses the onboarding tip for the goals screen. */
    fun dismissTip() {
        _tipDismissed.value = true
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("tip_goals_shown", "true"))
        }
    }

    /** Dismisses the weekly digest card for the current ISO week. */
    fun dismissDigest() {
        _showDigest.value = false
        viewModelScope.launch {
            val weekId = LocalDate.parse(DateUtils.today()).with(DayOfWeek.MONDAY).toString()
            settingsDao.set(SettingsEntity("last_digest_dismissed_week", weekId))
        }
    }

    /** Loads the weekly digest — shown on Sundays only, once per week until dismissed. */
    private fun loadDigest() {
        viewModelScope.launch {
            val today = DateUtils.today()
            val todayDate = LocalDate.parse(today)

            // Only show on Sunday
            if (todayDate.dayOfWeek != DayOfWeek.SUNDAY) {
                _showDigest.value = false
                return@launch
            }

            val weekId = todayDate.with(DayOfWeek.MONDAY).toString()
            val lastDismissed = settingsDao.get("last_digest_dismissed_week")
            if (lastDismissed == weekId) {
                _showDigest.value = false
                return@launch
            }

            val startDate = LocalDate.parse(today).minusDays(14).toString()
            val dailyTotals = projectRepo.getAnalyticsDailyTotals(startDate, today)
            val dashboard = _projects.value

            _weeklyDigest.value = AnalyticsEngine.computeWeeklyDigest(dailyTotals, dashboard, today)
            _showDigest.value = _weeklyDigest.value != null
        }
    }

    /** Filters the project list by tag. Pass null to clear the filter. */
    fun selectTag(tagId: String?) {
        _selectedTagId.value = tagId
    }

    /** Archives a project, hiding it from the dashboard. */
    fun archiveProject(id: String) {
        viewModelScope.launch {
            projectRepo.archive(id)
            Analytics.goalArchived()
            refresh()
            if (_insightsMode.value) loadInsights()
            if (_selectedInsightGoal.value?.project?.id == id) {
                _selectedInsightGoal.value = null
                clearGoalInsights()
            }
        }
    }

    /** Restores a previously archived project back to the dashboard. */
    fun unarchiveProject(id: String) {
        viewModelScope.launch {
            projectRepo.unarchive(id)
            refresh()
            if (_insightsMode.value) loadInsights()
        }
    }

    /** Permanently deletes a project and all its associated data. */
    fun deleteProject(id: String) {
        viewModelScope.launch {
            projectRepo.delete(id)
            Analytics.goalDeleted()
            refresh()
            // Reload insights since data changed
            if (_insightsMode.value) loadInsights()
            // Clear per-goal insights if the deleted goal was selected
            if (_selectedInsightGoal.value?.project?.id == id) {
                _selectedInsightGoal.value = null
                clearGoalInsights()
            }
        }
    }

    /** Loads a new random motivational quote, avoiding the currently displayed one. */
    fun refreshQuote() {
        viewModelScope.launch {
            val current = _quote.value
            var newQuote = quoteRepo.getRandomQuote()
            // Ensure we never show the same quote
            var retries = 0
            while (newQuote.text == current?.text && retries < 5) {
                newQuote = quoteRepo.getRandomQuote()
                retries++
            }
            _quote.value = newQuote
        }
    }

    /** Full refresh: reloads data + quote in a single coroutine so isLoading stays true until both complete. */
    fun fullRefresh() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Refresh quote
                val current = _quote.value
                var newQuote = quoteRepo.getRandomQuote()
                var retries = 0
                while (newQuote.text == current?.text && retries < 5) {
                    newQuote = quoteRepo.getRandomQuote()
                    retries++
                }
                _quote.value = newQuote
                // Refresh data
                _projects.value = projectRepo.getDashboard()
                _archivedProjects.value = projectRepo.getArchivedProjects()
                tagMappings = tagRepo.getAllMappings()
                    .groupBy({ it.projectId }, { it.tagId })
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Insights v2 state
    private val _smartInsights = MutableStateFlow<List<InsightCard>>(emptyList())
    val smartInsights: StateFlow<List<InsightCard>> = _smartInsights.asStateFlow()

    private val _completionRate = MutableStateFlow<List<CompletionRatePoint>>(emptyList())
    val completionRate: StateFlow<List<CompletionRatePoint>> = _completionRate.asStateFlow()

    private val _goalStrength = MutableStateFlow<GoalStrength?>(null)
    val goalStrength: StateFlow<GoalStrength?> = _goalStrength.asStateFlow()

    // Per-goal insights
    private val _selectedInsightGoal = MutableStateFlow<ProjectDashboardItem?>(null)
    val selectedInsightGoal: StateFlow<ProjectDashboardItem?> = _selectedInsightGoal.asStateFlow()

    private val _goalTrendData = MutableStateFlow<List<DailyTrendPoint>>(emptyList())
    val goalTrendData: StateFlow<List<DailyTrendPoint>> = _goalTrendData.asStateFlow()

    private val _goalHeatmapData = MutableStateFlow<List<com.momentum.app.data.dao.DailyTotal>>(emptyList())
    val goalHeatmapData: StateFlow<List<com.momentum.app.data.dao.DailyTotal>> = _goalHeatmapData.asStateFlow()

    private val _goalStats = MutableStateFlow<GoalStats?>(null)
    val goalStats: StateFlow<GoalStats?> = _goalStats.asStateFlow()

    private val _goalProjection = MutableStateFlow<GoalProjectionInfo?>(null)
    val goalProjection: StateFlow<GoalProjectionInfo?> = _goalProjection.asStateFlow()

    fun setInsightsMode(enabled: Boolean) {
        _insightsMode.value = enabled
        if (enabled) loadInsights()
    }

    fun selectInsightGoal(goal: ProjectDashboardItem?) {
        _selectedInsightGoal.value = goal
        if (goal != null) loadGoalInsights(goal) else clearGoalInsights()
    }

    private fun clearGoalInsights() {
        _goalTrendData.value = emptyList()
        _goalHeatmapData.value = emptyList()
        _goalStats.value = null
        _goalStrength.value = null
        _goalProjection.value = null
    }

    private fun loadGoalInsights(goal: ProjectDashboardItem) {
        viewModelScope.launch {
            val today = DateUtils.today()
            val startDate = java.time.LocalDate.parse(today).minusDays(90).toString()
            val dailyTotals = projectRepo.getGoalDailyTotals(goal.project.id, startDate, today)

            _goalTrendData.value = AnalyticsEngine.computeDailyTrend(
                dailyTotals = dailyTotals,
                dailyTarget = if ((goal.project.totalTarget ?: 0.0) > 0 && goal.requiredToday > 0)
                    goal.requiredToday else null,
                daysBack = 14,
                todayStr = today,
            )
            _goalHeatmapData.value = dailyTotals
            _goalStats.value = AnalyticsEngine.computeGoalStats(
                dailyTotals = dailyTotals,
                todayStr = today,
                startDate = goal.project.startDate,
                unit = goal.project.unit,
                totalTarget = goal.project.totalTarget,
                totalLogged = goal.totalLogged,
            )
            _goalStrength.value = AnalyticsEngine.computeGoalStrength(dailyTotals, today, goal.project.startDate)
            _goalProjection.value = AnalyticsEngine.computeGoalProjection(
                totalLogged = goal.totalLogged,
                totalTarget = goal.project.totalTarget,
                startDate = goal.project.startDate,
                deadline = goal.project.deadline,
                todayStr = today,
                unit = goal.project.unit,
            )
        }
    }

    private fun loadInsights() {
        viewModelScope.launch {
            val today = DateUtils.today()
            val startDate = java.time.LocalDate.parse(today).minusDays(60).toString()
            val dailyTotals = projectRepo.getAnalyticsDailyTotals(startDate, today)
            val dashboard = _projects.value

            _productivityScore.value = AnalyticsEngine.computeProductivityScore(dailyTotals, dashboard, today)
            _weeklyTrend.value = AnalyticsEngine.computeWeeklyTrend(dailyTotals, todayStr = today)
            _goalDistribution.value = AnalyticsEngine.computeGoalDistribution(dashboard)
            _dayOfWeek.value = AnalyticsEngine.computeDayOfWeekDistribution(dailyTotals)
            _topStreaks.value = dashboard
                .filter { it.streak > 0 }
                .sortedByDescending { it.streak }
                .take(3)
                .map { it.project.name to it.streak }

            _smartInsights.value = AnalyticsEngine.computeSmartInsights(dailyTotals, dashboard, today)
            // Completion rate needs daily targets — compute a simple approximation
            val dailyTargets = mutableMapOf<String, Double>()
            dashboard.forEach { item ->
                if (item.requiredToday > 0) {
                    // Use today's target as approximation for historical targets
                    val start = java.time.LocalDate.parse(today).minusDays(60)
                    var d = start
                    while (!d.isAfter(java.time.LocalDate.parse(today))) {
                        dailyTargets[d.toString()] = (dailyTargets[d.toString()] ?: 0.0) + item.requiredToday
                        d = d.plusDays(1)
                    }
                }
            }
            _completionRate.value = AnalyticsEngine.computeCompletionRate(dailyTotals, dailyTargets, todayStr = today)

            // Reload per-goal if one was selected
            _selectedInsightGoal.value?.let { loadGoalInsights(it) }
        }
    }

    /** Reloads projects, tag mappings, and optionally the daily quote. Does NOT show loading indicator. */
    fun refresh(refreshQuote: Boolean = true) {
        viewModelScope.launch {
            _projects.value = projectRepo.getDashboard()
            _archivedProjects.value = projectRepo.getArchivedProjects()
            tagMappings = tagRepo.getAllMappings()
                .groupBy({ it.projectId }, { it.tagId })
            if (refreshQuote && _quote.value == null) {
                _quote.value = quoteRepo.getDailyQuote()
            }
            loadDigest()
            // Refresh insights if active
            if (_insightsMode.value) loadInsights()
            // Write widget data to SharedPreferences for widget process
            writeWidgetData()
        }
    }

    private suspend fun writeWidgetData() {
        val goals = _projects.value.map { item ->
            com.momentum.app.widget.WidgetGoalData(
                id = item.project.id,
                name = item.project.name,
                color = item.project.color,
                unit = item.project.unit,
                progress = if ((item.project.totalTarget ?: 0.0) > 0) (item.totalLogged / item.project.totalTarget!!).toFloat().coerceIn(0f, 1f) else 0f,
                loggedToday = item.loggedToday,
                totalLogged = item.totalLogged,
                totalTarget = item.project.totalTarget ?: 0.0,
            )
        }
        com.momentum.app.widget.WidgetDataProvider.writeGoals(context, goals)

        // Also write tasks so widget has data even if Tasks tab isn't visited
        try {
            val today = com.momentum.app.util.DateUtils.today()
            val allTasks = taskDao.getUpcomingTasks(today, 50)
            val projectMap = projectDao.getAllProjects().associateBy { it.id }
            val widgetTasks = allTasks.map { task ->
                com.momentum.app.widget.WidgetTaskData(
                    id = task.id,
                    title = task.title,
                    goalId = task.goalId,
                    goalColor = task.goalId?.let { projectMap[it]?.color },
                    dueDate = task.dueDate,
                    isCompleted = task.completedAt != null,
                )
            }
            com.momentum.app.widget.WidgetDataProvider.writeTasks(context, widgetTasks)
            // Notify widgets to refresh
            context.sendBroadcast(android.content.Intent("com.momentum.goals.WIDGET_REFRESH")
                .setPackage(context.packageName))
        } catch (_: Exception) {}
    }
}
