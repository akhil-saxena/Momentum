package com.momentum.app.data.repository

import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.MilestoneDao
import com.momentum.app.data.dao.ProjectDao
import com.momentum.app.data.dao.TagDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.dao.TimerDao
import com.momentum.app.data.model.*
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.engine.StreakEngine
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for project (goal) management and dashboard computation.
 *
 * Combines data from [ProjectDao], [LogDao], and [MilestoneDao] to build the
 * aggregated [ProjectDashboardItem] list displayed on the home screen. Also
 * exposes simple CRUD pass-throughs for project lifecycle operations.
 */
@Singleton
class ProjectRepository @Inject constructor(
    private val projectDao: ProjectDao,
    private val logDao: LogDao,
    private val milestoneDao: MilestoneDao,
    private val taskDao: TaskDao,
    private val timerDao: TimerDao,
    private val tagDao: TagDao,
    private val noteDao: com.momentum.app.data.dao.NoteDao,
) {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    /** Observes all active (non-archived) projects. */
    fun getActiveProjects(): Flow<List<ProjectEntity>> = projectDao.getActiveProjects()

    /**
     * Retrieves a project by ID.
     *
     * @param id the project's unique identifier.
     * @return the [ProjectEntity], or null if not found.
     */
    suspend fun getById(id: String): ProjectEntity? = projectDao.getById(id)

    /** Creates a new project. */
    suspend fun create(project: ProjectEntity) = projectDao.upsert(project)

    /** Updates an existing project. */
    suspend fun update(project: ProjectEntity) = projectDao.upsert(project)

    /** Soft-archives a project, hiding it from the dashboard. */
    suspend fun archive(id: String) = projectDao.archive(id)

    /** Permanently deletes a project and all linked data (logs, tasks, milestones, timer sessions, tag links). */
    suspend fun delete(id: String) {
        logDao.deleteForProject(id)
        taskDao.deleteForGoal(id)
        milestoneDao.deleteForProject(id)
        timerDao.deleteForProject(id)
        tagDao.removeAllMappingsForProject(id)
        // Notes about the goal are kept; they just stop pointing at it.
        noteDao.unlinkGoal(id)
        projectDao.delete(id)
    }

    /** Restores an archived project back to the active dashboard. */
    suspend fun unarchive(id: String) {
        projectDao.getById(id)?.let { projectDao.upsert(it.copy(archived = 0)) }
    }

    /** Marks the completion confetti as shown so it is not repeated. */
    suspend fun setConfettiShown(id: String) {
        projectDao.setConfettiShown(id, 1)
    }

    /**
     * Builds the full dashboard data for all active projects.
     *
     * For each project, this method computes today's logged amount, cumulative total,
     * streak length, daily target, and health status.
     *
     * @param todayStr ISO date string for "today"; defaults to the system date.
     * @return a list of [ProjectDashboardItem] entries, one per active project.
     */
    suspend fun getDashboard(todayStr: String = LocalDate.now().format(dateFmt)): List<ProjectDashboardItem> {
        val projects = projectDao.getAllProjects().filter { it.archived == 0 }
        if (projects.isEmpty()) return emptyList()

        // Fetch everything in a fixed number of queries rather than four per goal. This runs on
        // every log, archive and delete, so the old N+1 grew linearly with the user's goal count.
        val totalsByProject = logDao.getTotalsByProject().associate { it.projectId to it.total }
        val todayByProject = logDao.getTotalsByProjectForDate(todayStr)
            .associate { it.projectId to it.total }
        val milestonesByProject = milestoneDao.getAll().groupBy { it.projectId }
        // StreakEngine never looks back further than STREAK_LOOKBACK_DAYS from today.
        val streakWindowStart = LocalDate.parse(todayStr, dateFmt)
            .minusDays(StreakEngine.STREAK_LOOKBACK_DAYS)
            .format(dateFmt)
        val dailyTotalsByProject = logDao.getDailyTotalsByProjectSince(streakWindowStart)
            .groupBy({ it.projectId }, { DailyTotal(it.date, it.total) })

        return projects.map { project ->
            val totalLogged = totalsByProject[project.id] ?: 0.0
            val loggedToday = todayByProject[project.id] ?: 0.0
            val milestones = (milestonesByProject[project.id] ?: emptyList()).sortedBy { it.date }
            val streak = StreakEngine.computeFromDailyTotals(
                dailyTotals = dailyTotalsByProject[project.id] ?: emptyList(),
                todayStr = todayStr,
                restDaysJson = project.restDays,
            )
            val daily = DailyTargetEngine.compute(
                project = project,
                totalLogged = totalLogged,
                loggedToday = loggedToday,
                milestones = milestones,
                todayStr = todayStr,
            )
            val health = DailyTargetEngine.computeHealth(project, totalLogged, todayStr)

            ProjectDashboardItem(
                project = project,
                totalLogged = totalLogged,
                loggedToday = loggedToday,
                plannedToday = daily.planned,
                streak = streak,
                health = health,
                requiredToday = daily.finalRequired,
                requiredMessage = daily.message,
            )
        }
    }

    /** Returns all archived projects. */
    suspend fun getArchivedProjects(): List<ProjectEntity> =
        projectDao.getAllProjects().filter { it.archived == 1 }

    /** Returns the number of currently active (non-archived) projects. */
    suspend fun getActiveProjectCount(): Int = projectDao.getActiveProjectCount()

    /** Daily totals across all projects for analytics. */
    suspend fun getAnalyticsDailyTotals(startDate: String, endDate: String) =
        logDao.getAllDailyTotals(startDate, endDate)

    /** Daily totals for a specific project for analytics. */
    suspend fun getGoalDailyTotals(projectId: String, startDate: String, endDate: String) =
        logDao.getDailyTotalsForRange(projectId, startDate, endDate)

    /** Saves a hand-arranged order: each goal's place is its position in [ids], from 1. */
    suspend fun saveOrder(ids: List<String>) {
        ids.forEachIndexed { index, id -> projectDao.setSortOrder(id, index + 1) }
    }
}
