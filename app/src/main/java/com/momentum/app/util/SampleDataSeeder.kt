package com.momentum.app.util

import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.MilestoneDao
import com.momentum.app.data.dao.ProjectDao
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.LogEntity
import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.data.model.TaskEntity
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class SampleDataSeeder @Inject constructor(
    private val projectDao: ProjectDao,
    private val logDao: LogDao,
    private val taskDao: TaskDao,
    private val milestoneDao: MilestoneDao,
    private val settingsDao: SettingsDao,
) {
    suspend fun seedIfNeeded() {
        if (settingsDao.get("sample_data_seeded") != null) return

        val today = LocalDate.now()
        val random = Random(42) // deterministic for reproducibility

        // Goal 1: Read 12 Books (started 60 days ago)
        val readId = UUID.randomUUID().toString()
        val readStart = today.minusDays(60)
        projectDao.upsert(
            ProjectEntity(
                id = readId,
                name = "Read 12 Books",
                icon = "book",
                color = "#89CFF0",
                totalTarget = 12.0,
                startDate = readStart.toString(),
                deadline = today.plusDays(120).toString(),
                unit = "books",
                createdAt = readStart.toString() + "T08:00:00",
            )
        )
        // Logs: ~1 book every 7-10 days with some variance
        val readLogs = mutableListOf<LogEntity>()
        var booksRead = 0.0
        var day = readStart
        while (!day.isAfter(today) && booksRead < 7) {
            if (random.nextInt(8) == 0 || day == readStart) {
                val amount = if (random.nextFloat() < 0.3) 0.5 else 1.0
                booksRead += amount
                readLogs.add(
                    LogEntity(
                        id = UUID.randomUUID().toString(),
                        projectId = readId,
                        date = day.toString(),
                        amount = amount,
                        note = "",
                        createdAt = day.toString() + "T10:00:00",
                    )
                )
            }
            day = day.plusDays(1)
        }
        logDao.insertAll(readLogs)

        // Goal 2: Run 200km (started 45 days ago, more frequent logs)
        val runId = UUID.randomUUID().toString()
        val runStart = today.minusDays(45)
        projectDao.upsert(
            ProjectEntity(
                id = runId,
                name = "Run 200km",
                icon = "activity",
                color = "#77DD77",
                totalTarget = 200.0,
                startDate = runStart.toString(),
                deadline = today.plusDays(90).toString(),
                unit = "km",
                createdAt = runStart.toString() + "T08:00:00",
            )
        )
        val runLogs = mutableListOf<LogEntity>()
        day = runStart
        while (!day.isAfter(today)) {
            // Run ~4 times per week
            if (day.dayOfWeek.value <= 5 && random.nextFloat() < 0.65) {
                val km = 3.0 + random.nextDouble() * 7.0 // 3-10 km
                runLogs.add(
                    LogEntity(
                        id = UUID.randomUUID().toString(),
                        projectId = runId,
                        date = day.toString(),
                        amount = Math.round(km * 10.0) / 10.0,
                        note = "",
                        createdAt = day.toString() + "T07:00:00",
                    )
                )
            }
            day = day.plusDays(1)
        }
        logDao.insertAll(runLogs)

        // Goal 3: Meditate 100 Hours (started 30 days ago)
        val medId = UUID.randomUUID().toString()
        val medStart = today.minusDays(30)
        projectDao.upsert(
            ProjectEntity(
                id = medId,
                name = "Meditate 100 Hours",
                icon = "sun",
                color = "#FFB347",
                totalTarget = 100.0,
                startDate = medStart.toString(),
                deadline = today.plusDays(150).toString(),
                unit = "hours",
                createdAt = medStart.toString() + "T08:00:00",
            )
        )
        val medLogs = mutableListOf<LogEntity>()
        day = medStart
        while (!day.isAfter(today)) {
            // Meditate most days, 0.25-1.0 hours
            if (random.nextFloat() < 0.8) {
                val hours = 0.25 + random.nextDouble() * 0.75
                medLogs.add(
                    LogEntity(
                        id = UUID.randomUUID().toString(),
                        projectId = medId,
                        date = day.toString(),
                        amount = Math.round(hours * 100.0) / 100.0,
                        note = "",
                        createdAt = day.toString() + "T06:00:00",
                    )
                )
            }
            day = day.plusDays(1)
        }
        logDao.insertAll(medLogs)

        // Add some tasks
        taskDao.upsert(
            TaskEntity(
                id = UUID.randomUUID().toString(),
                title = "Finish current book chapter",
                dueDate = today.plusDays(2).toString(),
                goalId = readId,
                createdAt = today.toString() + "T08:00:00",
            )
        )
        taskDao.upsert(
            TaskEntity(
                id = UUID.randomUUID().toString(),
                title = "10km weekend run",
                dueDate = today.plusDays(3).toString(),
                goalId = runId,
                createdAt = today.toString() + "T08:00:00",
            )
        )
        taskDao.upsert(
            TaskEntity(
                id = UUID.randomUUID().toString(),
                title = "Try guided meditation app",
                dueDate = today.plusDays(1).toString(),
                goalId = medId,
                createdAt = today.toString() + "T08:00:00",
            )
        )
        taskDao.upsert(
            TaskEntity(
                id = UUID.randomUUID().toString(),
                title = "Buy running shoes",
                completedAt = today.minusDays(5).toString(),
                goalId = runId,
                createdAt = today.minusDays(10).toString() + "T08:00:00",
            )
        )

        // Add milestones
        milestoneDao.upsert(
            MilestoneEntity(
                id = UUID.randomUUID().toString(),
                projectId = readId,
                name = "6 Books",
                targetPercent = 50.0,
                date = today.plusDays(30).toString(),
                status = "pending",
            )
        )
        milestoneDao.upsert(
            MilestoneEntity(
                id = UUID.randomUUID().toString(),
                projectId = runId,
                name = "100km Mark",
                targetPercent = 50.0,
                date = today.plusDays(30).toString(),
                status = "pending",
            )
        )
        milestoneDao.upsert(
            MilestoneEntity(
                id = UUID.randomUUID().toString(),
                projectId = medId,
                name = "First 20 Hours",
                targetPercent = 20.0,
                date = today.plusDays(15).toString(),
                status = "pending",
            )
        )

        // Mark as seeded
        settingsDao.set(SettingsEntity("sample_data_seeded", "true"))
    }
}
