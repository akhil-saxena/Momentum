package com.momentum.app.data.repository

import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.MilestoneDao
import com.momentum.app.data.dao.ProjectDao
import com.momentum.app.data.model.*
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.engine.StreakEngine
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectRepository @Inject constructor(
    private val projectDao: ProjectDao,
    private val logDao: LogDao,
    private val milestoneDao: MilestoneDao,
) {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    fun getActiveProjects(): Flow<List<ProjectEntity>> = projectDao.getActiveProjects()

    suspend fun getById(id: String): ProjectEntity? = projectDao.getById(id)

    suspend fun create(project: ProjectEntity) = projectDao.upsert(project)

    suspend fun update(project: ProjectEntity) = projectDao.upsert(project)

    suspend fun archive(id: String) = projectDao.archive(id)

    suspend fun delete(id: String) = projectDao.delete(id)

    suspend fun duplicate(id: String): String? {
        val original = projectDao.getById(id) ?: return null
        val newId = UUID.randomUUID().toString()
        val now = LocalDate.now().format(dateFmt)
        projectDao.upsert(
            original.copy(
                id = newId,
                name = "${original.name} (copy)",
                createdAt = now,
                updatedAt = null,
            )
        )
        return newId
    }

    suspend fun getDashboard(todayStr: String = LocalDate.now().format(dateFmt)): List<ProjectDashboardItem> {
        val projects = projectDao.getAllProjects().filter { it.archived == 0 }
        return projects.map { project ->
            val totalLogged = logDao.getTotalLogged(project.id)
            val loggedToday = logDao.getLoggedForDate(project.id, todayStr)
            val milestones = milestoneDao.getForProject(project.id)
            val streak = StreakEngine.computeStreak(project.id, logDao, project.restDays, todayStr)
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

    suspend fun getActiveProjectCount(): Int = projectDao.getActiveProjectCount()
}
