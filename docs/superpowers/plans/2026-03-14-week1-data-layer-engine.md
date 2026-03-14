# Week 1: Data Layer + Engine — Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Complete the data layer (domain models, DAO extensions, new DAOs, repositories) and port the pure-Kotlin computation engine (daily targets, milestones, badges, streaks) from the existing TypeScript codebase.

**Architecture:** Repository pattern bridges Room DAOs to ViewModels. Engine modules are pure Kotlin `object` singletons with no Android dependencies, enabling easy unit testing. All database operations use coroutines (`suspend` functions) and `Flow` for reactive streams.

**Tech Stack:** Kotlin 2.1.0, Room 2.6.1, Hilt 2.54, Coroutines 1.9.0, JUnit 4, kotlinx-coroutines-test

**Note:** Database is at version 1 with `fallbackToDestructiveMigration()`. Bumping to version 2 will wipe data on upgrade — acceptable since this is pre-release.

**Spec:** `docs/MIGRATION_PLAN.md` (Week 1 section)

**Original TypeScript sources (for algorithm reference):**
- `../momentum/src/engine/computation.ts` — daily target, health, projection, weekly summary
- `../momentum/src/engine/milestones.ts` — milestone status evaluation
- `../momentum/src/utils/badges.ts` — badge definitions and progress
- `../momentum/src/db/queries.ts:599-638` — streak computation
- `../momentum/src/utils/dateUtils.ts` — date utilities

---

## Chunk 1: Test Infrastructure + Domain Models + DAO Extensions

### Task 1: Add test dependencies to build.gradle.kts

**Files:**
- Modify: `app/build.gradle.kts:42-71`

- [ ] **Step 1: Add test dependencies**

Add to the `dependencies` block in `app/build.gradle.kts`:

```kotlin
    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("androidx.room:room-testing:2.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.room:room-testing:2.6.1")
```

- [ ] **Step 2: Verify build compiles**

Run: `cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Create test directories**

```bash
mkdir -p app/src/test/java/com/momentum/app/engine
mkdir -p app/src/test/java/com/momentum/app/data/repository
mkdir -p app/src/androidTest/java/com/momentum/app/data/dao
```

- [ ] **Step 4: Commit**

```bash
git add app/build.gradle.kts app/src/test app/src/androidTest
git commit -m "chore: add test dependencies and create test directories"
```

---

### Task 2: Create domain models (DomainModels.kt)

**Files:**
- Create: `app/src/main/java/com/momentum/app/data/model/DomainModels.kt`

- [ ] **Step 1: Create DomainModels.kt**

```kotlin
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
```

- [ ] **Step 2: Verify compilation**

Run: `./gradlew app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/data/model/DomainModels.kt
git commit -m "feat: add domain models for dashboard, badges, milestones, and projections"
```

---

### Task 3: Add new entities (TimerSession, Settings) and update database

**Files:**
- Modify: `app/src/main/java/com/momentum/app/data/model/Entities.kt:1-82`
- Modify: `app/src/main/java/com/momentum/app/data/db/MomentumDatabase.kt:1-25`

- [ ] **Step 1: Add TimerSessionEntity and SettingsEntity to Entities.kt**

Append after the `ProjectTagMap` class (after line 81):

```kotlin
@Entity(tableName = "timer_sessions")
data class TimerSessionEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val startTime: String,
    val endTime: String? = null,
    val durationMinutes: Double? = null,
    val date: String,
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val key: String,
    val value: String,
)
```

- [ ] **Step 2: Update MomentumDatabase to include new entities and DAOs**

Replace the entire `MomentumDatabase.kt` with:

```kotlin
package com.momentum.app.data.db

import androidx.room.*
import com.momentum.app.data.dao.*
import com.momentum.app.data.model.*

@Database(
    entities = [
        ProjectEntity::class,
        TaskEntity::class,
        LogEntity::class,
        MilestoneEntity::class,
        TagEntity::class,
        ProjectTagMap::class,
        TimerSessionEntity::class,
        SettingsEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class MomentumDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun taskDao(): TaskDao
    abstract fun logDao(): LogDao
    abstract fun milestoneDao(): MilestoneDao
    abstract fun tagDao(): TagDao
    abstract fun settingsDao(): SettingsDao
    abstract fun timerDao(): TimerDao
}
```

- [ ] **Step 3: Verify compilation**

Run: `./gradlew app:compileDebugKotlin`
Expected: Will fail — SettingsDao and TimerDao don't exist yet. That's expected; we create them in the next task.

- [ ] **Step 4: Commit (entities only, DB will be fixed in next task)**

Do NOT commit yet — wait until Task 4 completes so the build is green.

---

### Task 4: Create SettingsDao and TimerDao

**Files:**
- Create: `app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt`
- Create: `app/src/main/java/com/momentum/app/data/dao/TimerDao.kt`
- Modify: `app/src/main/java/com/momentum/app/di/DatabaseModule.kt:29-33`

- [ ] **Step 1: Create SettingsDao.kt**

```kotlin
package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.SettingsEntity

@Dao
interface SettingsDao {
    @Query("SELECT value FROM settings WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Upsert
    suspend fun set(entity: SettingsEntity)
}
```

- [ ] **Step 2: Create TimerDao.kt**

```kotlin
package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.TimerSessionEntity

@Dao
interface TimerDao {
    @Query("SELECT * FROM timer_sessions WHERE endTime IS NULL LIMIT 1")
    suspend fun getActiveSession(): TimerSessionEntity?

    @Insert
    suspend fun insert(session: TimerSessionEntity)

    @Query("UPDATE timer_sessions SET endTime = :endTime, durationMinutes = :duration WHERE id = :id")
    suspend fun stop(id: String, endTime: String, duration: Double)

    @Query("SELECT * FROM timer_sessions WHERE projectId = :projectId ORDER BY startTime DESC LIMIT :limit")
    suspend fun getRecentSessions(projectId: String, limit: Int = 10): List<TimerSessionEntity>
}
```

- [ ] **Step 3: Add new DAOs to DatabaseModule.kt**

Add after line 33 (after `provideTagDao`):

```kotlin
    @Provides fun provideSettingsDao(db: MomentumDatabase) = db.settingsDao()
    @Provides fun provideTimerDao(db: MomentumDatabase) = db.timerDao()
```

- [ ] **Step 4: Verify compilation**

Run: `./gradlew app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit (includes Task 3 changes)**

```bash
git add app/src/main/java/com/momentum/app/data/model/Entities.kt \
       app/src/main/java/com/momentum/app/data/db/MomentumDatabase.kt \
       app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt \
       app/src/main/java/com/momentum/app/data/dao/TimerDao.kt \
       app/src/main/java/com/momentum/app/di/DatabaseModule.kt
git commit -m "feat: add timer sessions and settings entities, DAOs, and DI wiring"
```

---

### Task 5: Extend existing DAOs with additional queries

**Files:**
- Modify: `app/src/main/java/com/momentum/app/data/dao/ProjectDao.kt:1-23`
- Modify: `app/src/main/java/com/momentum/app/data/dao/TaskDao.kt:1-26`
- Modify: `app/src/main/java/com/momentum/app/data/dao/LogDao.kt:1-23`
- Modify: `app/src/main/java/com/momentum/app/data/dao/MilestoneDao.kt:1-16`

- [ ] **Step 1: Extend ProjectDao**

Add before the closing `}` of `ProjectDao`:

```kotlin
    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    suspend fun getAllProjects(): List<ProjectEntity>

    @Query("SELECT COUNT(*) FROM projects WHERE archived = 0")
    suspend fun getActiveProjectCount(): Int
```

Note: `getTotalLogged` and `getLoggedForDate` already exist in LogDao — do not duplicate them here. ProjectRepository depends on both ProjectDao and LogDao.

- [ ] **Step 2: Extend TaskDao**

Add before the closing `}` of `TaskDao`:

```kotlin
    @Query("SELECT * FROM tasks WHERE goalId = :goalId ORDER BY completedAt IS NOT NULL, createdAt DESC")
    suspend fun getTasksForGoal(goalId: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE completedAt IS NOT NULL AND completedAt >= :start AND completedAt <= :end")
    suspend fun getCompletedTasksForDateRange(start: String, end: String): List<TaskEntity>
```

Note: `getTasksForRange(start, end)` already exists in TaskDao — do not add a duplicate. The existing method covers date range queries.

- [ ] **Step 3: Extend LogDao**

Add before the closing `}` of `LogDao`:

```kotlin
    @Query("SELECT * FROM logs WHERE projectId = :projectId ORDER BY date DESC, createdAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getLogsPaginated(projectId: String, limit: Int, offset: Int): List<LogEntity>

    @Query("SELECT * FROM logs WHERE projectId = :projectId AND date = :date")
    suspend fun getLogsForDate(projectId: String, date: String): List<LogEntity>

    @Query("SELECT COUNT(*) FROM logs WHERE projectId = :projectId")
    suspend fun getLogCount(projectId: String): Int

    @Insert
    suspend fun insertAll(logs: List<LogEntity>)

    @Query("SELECT date, SUM(amount) as total FROM logs WHERE projectId = :projectId GROUP BY date ORDER BY date DESC LIMIT :limit")
    suspend fun getDailyTotals(projectId: String, limit: Int = 60): List<DailyTotal>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM logs WHERE projectId = :projectId AND date >= :startDate AND date <= :endDate")
    suspend fun getTotalLoggedForRange(projectId: String, startDate: String, endDate: String): Double

    @Query("SELECT * FROM logs WHERE id = :id")
    suspend fun getById(id: String): LogEntity?

    @Query("UPDATE logs SET amount = :amount, note = :note, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateLog(id: String, amount: Double, note: String, updatedAt: String)
```

Also add this data class at the top of LogDao.kt (after the imports):

```kotlin
data class DailyTotal(val date: String, val total: Double)
```

- [ ] **Step 4: Extend MilestoneDao**

Add before the closing `}` of `MilestoneDao`:

```kotlin
    @Query("UPDATE milestones SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)
```

- [ ] **Step 5: Verify compilation**

Run: `./gradlew app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/momentum/app/data/dao/ProjectDao.kt \
       app/src/main/java/com/momentum/app/data/dao/TaskDao.kt \
       app/src/main/java/com/momentum/app/data/dao/LogDao.kt \
       app/src/main/java/com/momentum/app/data/dao/MilestoneDao.kt
git commit -m "feat: extend DAOs with queries for dashboard, pagination, and stats"
```

---

## Chunk 2: Repositories

### Task 6: Create ProjectRepository

**Files:**
- Create: `app/src/main/java/com/momentum/app/data/repository/ProjectRepository.kt`

- [ ] **Step 1: Create ProjectRepository.kt**

```kotlin
package com.momentum.app.data.repository

import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.MilestoneDao
import com.momentum.app.data.dao.ProjectDao
import com.momentum.app.data.dao.TagDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.*
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.engine.MilestoneEngine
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
    private val taskDao: TaskDao,
    private val tagDao: TagDao,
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
```

- [ ] **Step 2: Verify compilation**

Run: `./gradlew app:compileDebugKotlin`
Expected: Will fail — engine classes don't exist yet. That's expected at this point.

- [ ] **Step 3: Commit (will be committed together after engines are built in Chunk 3)**

Do NOT commit yet — wait until engines exist so the build is green.

---

### Task 7: Create LogRepository

**Files:**
- Create: `app/src/main/java/com/momentum/app/data/repository/LogRepository.kt`

- [ ] **Step 1: Create LogRepository.kt**

```kotlin
package com.momentum.app.data.repository

import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.model.LogEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LogRepository @Inject constructor(
    private val logDao: LogDao,
) {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    suspend fun addLog(
        projectId: String,
        date: String,
        amount: Double,
        note: String = "",
        metric: String = "",
    ) {
        val now = LocalDate.now().format(dateFmt)
        logDao.upsert(
            LogEntity(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                date = date,
                amount = amount,
                note = note,
                metric = metric,
                createdAt = now,
            )
        )
    }

    suspend fun updateLog(id: String, amount: Double, note: String) {
        val now = LocalDate.now().format(dateFmt)
        logDao.updateLog(id, amount, note, now)
    }

    suspend fun deleteLog(id: String) = logDao.delete(id)

    suspend fun getLogsPaginated(
        projectId: String,
        page: Int,
        pageSize: Int = 20,
    ): List<LogEntity> = logDao.getLogsPaginated(projectId, pageSize, page * pageSize)

    suspend fun getLogsForDate(projectId: String, date: String): List<LogEntity> =
        logDao.getLogsForDate(projectId, date)

    suspend fun batchAddLogs(entries: List<LogEntity>) = logDao.insertAll(entries)

    suspend fun getLogCount(projectId: String): Int = logDao.getLogCount(projectId)
}
```

- [ ] **Step 2: Commit (deferred — same as Task 6)**

---

### Task 8: Create TaskRepository

**Files:**
- Create: `app/src/main/java/com/momentum/app/data/repository/TaskRepository.kt`

- [ ] **Step 1: Create TaskRepository.kt**

```kotlin
package com.momentum.app.data.repository

import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.TaskEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val taskDao: TaskDao,
) {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    fun getTasksForDate(date: String): Flow<List<TaskEntity>> = taskDao.getTasksForDate(date)

    fun getActiveTasks(): Flow<List<TaskEntity>> = taskDao.getActiveTasks()

    suspend fun create(task: TaskEntity) = taskDao.upsert(task)

    suspend fun update(task: TaskEntity) = taskDao.upsert(task)

    suspend fun complete(id: String) {
        val now = LocalDate.now().format(dateFmt)
        taskDao.setCompleted(id, now)
    }

    suspend fun uncomplete(id: String) = taskDao.setCompleted(id, null)

    suspend fun delete(id: String) = taskDao.delete(id)

    suspend fun getTasksForGoal(goalId: String): List<TaskEntity> =
        taskDao.getTasksForGoal(goalId)

    suspend fun getUpcoming(afterDate: String, days: Int = 7): List<TaskEntity> {
        val endDate = LocalDate.parse(afterDate, dateFmt).plusDays(days.toLong()).format(dateFmt)
        return taskDao.getTasksForRange(afterDate, endDate)
    }
}
```

- [ ] **Step 2: Commit (deferred — same as Task 6)**

---

## Chunk 3: Engine — Pure Kotlin Computation

### Task 9: Create DailyTargetEngine with tests

**Files:**
- Create: `app/src/main/java/com/momentum/app/engine/DailyTargetEngine.kt`
- Create: `app/src/test/java/com/momentum/app/engine/DailyTargetEngineTest.kt`

This is the most complex engine — a faithful port of `computation.ts:computeDaily()`.

- [ ] **Step 1: Write the failing tests**

```kotlin
package com.momentum.app.engine

import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.ProjectHealth
import ProjectionStatus
import org.junit.Assert.*
import org.junit.Test

class DailyTargetEngineTest {

    private fun makeProject(
        totalTarget: Double? = 100.0,
        startDate: String = "2026-03-01",
        deadline: String? = "2026-03-31",
        unit: String = "hours",
        planningMode: String = "fixed",
    ) = ProjectEntity(
        id = "p1",
        name = "Test Project",
        totalTarget = totalTarget,
        startDate = startDate,
        deadline = deadline,
        unit = unit,
        planningMode = planningMode,
        createdAt = "2026-03-01",
    )

    // --- computeDaily tests ---

    @Test
    fun `before start date returns zero result`() {
        val project = makeProject(startDate = "2026-04-01")
        val result = DailyTargetEngine.compute(
            project = project, totalLogged = 0.0, loggedToday = 0.0,
            milestones = emptyList(), todayStr = "2026-03-14",
        )
        assertEquals(0.0, result.finalRequired, 0.001)
        assertEquals("Project not started.", result.message)
    }

    @Test
    fun `after deadline returns zero result`() {
        val project = makeProject(deadline = "2026-03-10")
        val result = DailyTargetEngine.compute(
            project = project, totalLogged = 50.0, loggedToday = 0.0,
            milestones = emptyList(), todayStr = "2026-03-15",
        )
        assertEquals(0.0, result.finalRequired, 0.001)
        assertEquals("Past deadline.", result.message)
    }

    @Test
    fun `even distribution when no explicit plan`() {
        // 100 total, 0 logged, 20 days remaining (Mar 11 to Mar 31 = 20 days)
        val project = makeProject()
        val result = DailyTargetEngine.compute(
            project = project, totalLogged = 0.0, loggedToday = 0.0,
            milestones = emptyList(), todayStr = "2026-03-11",
        )
        // 100 remaining / 20 days = 5.0 per day
        assertEquals(5.0, result.finalRequired, 0.1)
    }

    @Test
    fun `explicit plannedToday overrides auto-distribution`() {
        val project = makeProject()
        val result = DailyTargetEngine.compute(
            project = project, totalLogged = 0.0, loggedToday = 0.0,
            milestones = emptyList(), plannedToday = 8.0, todayStr = "2026-03-11",
        )
        // plannedToday=8.0 is higher than auto-distributed ~5.0, so final should be >= 8
        assertTrue("Explicit plan should be respected", result.finalRequired >= 8.0)
    }

    @Test
    fun `behind schedule increases daily requirement`() {
        // Day 15 of 30: should have ~50 logged, but only logged 20
        val project = makeProject()
        val result = DailyTargetEngine.compute(
            project = project, totalLogged = 20.0, loggedToday = 0.0,
            milestones = emptyList(), todayStr = "2026-03-16",
        )
        // Should be more than the base rate of ~3.33/day
        assertTrue("Required should be > 5.0 when behind", result.finalRequired > 5.0)
        assertTrue("Lag should be > 0", result.lag > 0)
    }

    @Test
    fun `ahead of schedule reduces daily requirement with floor`() {
        // Day 15 of 30: should have ~50, but logged 70
        val project = makeProject()
        val result = DailyTargetEngine.compute(
            project = project, totalLogged = 70.0, loggedToday = 0.0,
            milestones = emptyList(), todayStr = "2026-03-16",
        )
        assertTrue("Lead should be > 0", result.lead > 0)
        // Should not go below 25% of planned
        assertTrue("Required should be >= 0", result.finalRequired >= 0)
    }

    @Test
    fun `milestone drives higher requirement`() {
        val project = makeProject()
        val milestone = MilestoneEntity(
            id = "m1", projectId = "p1", name = "Halfway",
            date = "2026-03-20", targetPercent = 50.0, targetUnits = null,
        )
        val result = DailyTargetEngine.compute(
            project = project, totalLogged = 10.0, loggedToday = 0.0,
            milestones = listOf(milestone), todayStr = "2026-03-14",
        )
        // Milestone requires 50 by Mar 20; 40 remaining / 6 days ≈ 6.67
        assertTrue("Milestone should push required higher", result.finalRequired >= 6.0)
    }

    @Test
    fun `no target no deadline shows simple message`() {
        val project = makeProject(totalTarget = null, deadline = null)
        val result = DailyTargetEngine.compute(
            project = project, totalLogged = 5.0, loggedToday = 0.0,
            milestones = emptyList(), todayStr = "2026-03-14",
        )
        assertEquals(0.0, result.finalRequired, 0.001)
    }

    // --- computeHealth tests ---

    @Test
    fun `health on_track when ratio above 90 percent`() {
        // Day 10 of 30, expected ~33.3, logged 35
        val project = makeProject()
        val health = DailyTargetEngine.computeHealth(project, 35.0, "2026-03-11")
        assertEquals(ProjectHealth.ON_TRACK, health)
    }

    @Test
    fun `health at_risk when ratio between 80 and 90 percent`() {
        // Day 15 of 30, expected ~50, logged 42
        val project = makeProject()
        val health = DailyTargetEngine.computeHealth(project, 42.0, "2026-03-16")
        assertEquals(ProjectHealth.AT_RISK, health)
    }

    @Test
    fun `health behind when ratio below 80 percent`() {
        // Day 15 of 30, expected ~50, logged 20
        val project = makeProject()
        val health = DailyTargetEngine.computeHealth(project, 20.0, "2026-03-16")
        assertEquals(ProjectHealth.BEHIND, health)
    }

    @Test
    fun `health on_track when no target or deadline`() {
        val project = makeProject(totalTarget = null, deadline = null)
        val health = DailyTargetEngine.computeHealth(project, 0.0, "2026-03-14")
        assertEquals(ProjectHealth.ON_TRACK, health)
    }

    // --- computeProjection tests ---

    @Test
    fun `projection early when pace exceeds requirement`() {
        val project = makeProject()
        val projection = DailyTargetEngine.computeProjection(
            project, totalLogged = 60.0, last7DaysTotal = 35.0, todayStr = "2026-03-16",
        )
        assertEquals(ProjectionStatus.EARLY, projection.status)
        assertNotNull(projection.completionDate)
    }

    @Test
    fun `projection delayed when pace is zero`() {
        val project = makeProject()
        val projection = DailyTargetEngine.computeProjection(
            project, totalLogged = 10.0, last7DaysTotal = 0.0, todayStr = "2026-03-16",
        )
        assertEquals(ProjectionStatus.DELAYED, projection.status)
    }

    @Test
    fun `projection complete when nothing remains`() {
        val project = makeProject()
        val projection = DailyTargetEngine.computeProjection(
            project, totalLogged = 100.0, last7DaysTotal = 10.0, todayStr = "2026-03-16",
        )
        assertEquals(ProjectionStatus.EARLY, projection.status)
        assertEquals("2026-03-16", projection.completionDate)
    }

    // --- computeWeeklySummary tests ---

    @Test
    fun `weekly summary computes totals and best day`() {
        val data = listOf("2026-03-10" to 3.0, "2026-03-11" to 5.0, "2026-03-12" to 2.0)
        val summary = DailyTargetEngine.computeWeeklySummary(data)
        assertEquals(10.0, summary.totalLogged, 0.001)
        assertEquals(10.0 / 3, summary.avgPerDay, 0.01)
        assertEquals("2026-03-11", summary.bestDay?.date)
        assertEquals(5.0, summary.bestDay?.amount ?: 0.0, 0.001)
    }

    @Test
    fun `weekly summary empty data`() {
        val summary = DailyTargetEngine.computeWeeklySummary(emptyList())
        assertEquals(0.0, summary.totalLogged, 0.001)
        assertNull(summary.bestDay)
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew app:testDebugUnitTest --tests "com.momentum.app.engine.DailyTargetEngineTest" --info`
Expected: FAIL — `DailyTargetEngine` class doesn't exist

- [ ] **Step 3: Implement DailyTargetEngine.kt**

```kotlin
package com.momentum.app.engine

import com.momentum.app.data.model.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import ceil
import kotlin.math.max
import kotlin.math.roundToInt

object DailyTargetEngine {

    private const val MINIMUM_FLOOR_RATIO = 0.25
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    data class DailyResult(
        val planned: Double,
        val totalRequired: Double,
        val milestoneRequired: Double,
        val finalRequired: Double,
        val lag: Double,
        val lead: Double,
        val message: String,
        val activeMilestone: MilestoneEntity?,
    )

    private fun fmtNum(n: Double): String {
        val rounded = (n * 10).roundToInt() / 10.0
        return if (rounded == rounded.toLong().toDouble()) {
            rounded.toLong().toString()
        } else {
            rounded.toString()
        }
    }

    private fun daysBetween(start: String, end: String): Long {
        val s = LocalDate.parse(start, dateFmt)
        val e = LocalDate.parse(end, dateFmt)
        return ChronoUnit.DAYS.between(s, e)
    }

    private fun isBefore(a: String, b: String): Boolean =
        LocalDate.parse(a, dateFmt).isBefore(LocalDate.parse(b, dateFmt))

    private fun isAfter(a: String, b: String): Boolean =
        LocalDate.parse(a, dateFmt).isAfter(LocalDate.parse(b, dateFmt))

    private fun today(): String = LocalDate.now().format(dateFmt)

    private fun zeroResult(message: String) = DailyResult(
        planned = 0.0, totalRequired = 0.0, milestoneRequired = 0.0,
        finalRequired = 0.0, lag = 0.0, lead = 0.0, message = message,
        activeMilestone = null,
    )

    fun compute(
        project: ProjectEntity,
        totalLogged: Double,
        loggedToday: Double,
        milestones: List<MilestoneEntity>,
        plannedToday: Double = 0.0,
        todayStr: String = today(),
    ): DailyResult {
        // Boundary: before start date
        if (project.startDate != null && isBefore(todayStr, project.startDate)) {
            return zeroResult("Project not started.")
        }

        // Boundary: after deadline
        if (project.deadline != null && isAfter(todayStr, project.deadline)) {
            return zeroResult("Past deadline.")
        }

        val T = project.totalTarget ?: 0.0
        val L = totalLogged
        val D = project.deadline
        val startDate = project.startDate ?: todayStr

        // Step 1: Determine planned amount (use explicit plan or even distribution)
        var planned = plannedToday
        if (planned == 0.0 && T > 0 && D != null) {
            val daysRemaining = max(daysBetween(todayStr, D), 1)
            val loggedBeforeToday = L - loggedToday
            planned = (T - loggedBeforeToday) / daysRemaining
        }

        // Step 2: Calculate total required today with compensation
        var totalRequired = planned
        if (T > 0 && D != null) {
            val totalDays = max(daysBetween(startDate, D), 1)
            val elapsed = max(daysBetween(startDate, todayStr), 0)
            val daysRemaining = max(daysBetween(todayStr, D), 1)
            val loggedBeforeToday = L - loggedToday
            val rTotal = T - loggedBeforeToday
            totalRequired = rTotal / daysRemaining

            val expectedProgress = T * (elapsed.toDouble() / totalDays)
            val lagAmount = expectedProgress - loggedBeforeToday

            if (lagAmount > 0) {
                // Behind: compensate
                totalRequired = maxOf(lagAmount + planned, planned, rTotal / daysRemaining)
            } else {
                // Ahead: reduce with floor
                val lead = abs(lagAmount)
                val minimumFloor = planned * MINIMUM_FLOOR_RATIO
                totalRequired = maxOf(planned - lead, minimumFloor, 0.0)
            }
        }

        // Step 3: Milestone-driven requirement
        var milestoneRequired = 0.0
        var activeMilestone: MilestoneEntity? = null

        val pendingMilestones = milestones
            .filter { it.status == "pending" && !isBefore(it.date, todayStr) }
            .sortedBy { it.date }

        for (m in pendingMilestones) {
            val mTarget = if (m.targetPercent != null && T > 0) {
                T * (m.targetPercent / 100.0)
            } else {
                m.targetUnits ?: 0.0
            }

            if (L < mTarget) {
                activeMilestone = m
                val mRemaining = mTarget - L
                val mDaysRemaining = max(daysBetween(todayStr, m.date), 1)
                milestoneRequired = mRemaining / mDaysRemaining
                break
            }
        }

        // Step 5: Final = max of all constraints
        val finalRequired = maxOf(planned, totalRequired, milestoneRequired, 0.0)
        val finalRounded = max((finalRequired * 10).roundToInt() / 10.0, 0.0)

        // Compute lag/lead and message
        var lag = 0.0
        var lead = 0.0
        var message = ""
        val isHistorical = isBefore(todayStr, today())

        if (T > 0 && D != null) {
            val totalDays = max(daysBetween(startDate, D), 1)
            val elapsed = max(daysBetween(startDate, todayStr), 0)
            val loggedBeforeToday = L - loggedToday
            val expectedProgress = T * (elapsed.toDouble() / totalDays)
            val diff = expectedProgress - loggedBeforeToday

            if (isHistorical && loggedToday == 0.0 && totalLogged == 0.0) {
                message = "No data for this date."
            } else if (diff > 0) {
                lag = diff
                message = if (isHistorical && loggedToday == 0.0) {
                    "No data for this date."
                } else {
                    "You need ${fmtNum(finalRounded)} ${project.unit} today to get back on track."
                }
            } else {
                lead = abs(diff)
                message = if (lead < 0.05) {
                    "Right on track. Keep it up!"
                } else {
                    "You're ahead by ${fmtNum(lead)} ${project.unit}. Keep it up!"
                }
            }
        } else {
            message = if (finalRounded > 0) {
                "Target: ${fmtNum(finalRounded)} ${project.unit} today."
            } else {
                ""
            }
        }

        // Encouraging message for new projects
        val elapsedDays = if (project.startDate != null) daysBetween(project.startDate, todayStr) else 0
        if (loggedToday == 0.0 && elapsedDays <= 2 && !isHistorical) {
            message = "Start logging to build momentum!"
        }

        // Overachieving today
        if (loggedToday > finalRounded && finalRounded > 0) {
            message = "Great work! You've logged ${fmtNum(loggedToday)} of ${fmtNum(finalRounded)} ${project.unit}."
        }

        return DailyResult(
            planned = planned,
            totalRequired = totalRequired,
            milestoneRequired = milestoneRequired,
            finalRequired = finalRounded,
            lag = lag,
            lead = lead,
            message = message,
            activeMilestone = activeMilestone,
        )
    }

    fun computeHealth(
        project: ProjectEntity,
        totalLogged: Double,
        todayStr: String = today(),
    ): ProjectHealth {
        if (project.totalTarget == null || project.deadline == null) {
            return ProjectHealth.ON_TRACK
        }

        val T = project.totalTarget
        val startDate = project.startDate ?: todayStr
        val totalDays = max(daysBetween(startDate, project.deadline), 1)
        val elapsed = daysBetween(startDate, todayStr)

        if (elapsed <= 0) return ProjectHealth.ON_TRACK

        val requiredSlope = T / totalDays
        val actualSlope = totalLogged / elapsed

        val ratio = if (requiredSlope > 0) actualSlope / requiredSlope else 1.0

        return when {
            ratio >= 0.9 -> ProjectHealth.ON_TRACK
            ratio >= 0.8 -> ProjectHealth.AT_RISK
            else -> ProjectHealth.BEHIND
        }
    }

    fun computeProjection(
        project: ProjectEntity,
        totalLogged: Double,
        last7DaysTotal: Double,
        todayStr: String = today(),
    ): ProjectProjection {
        if (project.totalTarget == null) {
            return ProjectProjection(null, ProjectionStatus.ON_TIME, 0)
        }

        val remaining = project.totalTarget - totalLogged
        if (remaining <= 0) {
            return ProjectProjection(todayStr, ProjectionStatus.EARLY, 0)
        }

        val recentAvg = last7DaysTotal / 7.0
        if (recentAvg <= 0) {
            return ProjectProjection(null, ProjectionStatus.DELAYED, 999)
        }

        val projectedDays = ceil(remaining / recentAvg).toLong()
        val completionDate = LocalDate.parse(todayStr, dateFmt).plusDays(projectedDays).format(dateFmt)

        if (project.deadline == null) {
            return ProjectProjection(completionDate, ProjectionStatus.ON_TIME, 0)
        }

        val daysBeforeDeadline = daysBetween(completionDate, project.deadline)

        return if (daysBeforeDeadline >= 0) {
            val status = if (daysBeforeDeadline > 2) ProjectionStatus.EARLY else ProjectionStatus.ON_TIME
            ProjectProjection(completionDate, status, 0)
        } else {
            ProjectProjection(completionDate, ProjectionStatus.DELAYED, abs(daysBeforeDeadline))
        }
    }

    fun computeWeeklySummary(
        dailyData: List<Pair<String, Double>>,
    ): WeeklySummary {
        val totalLogged = dailyData.sumOf { it.second }
        val avgPerDay = if (dailyData.isNotEmpty()) totalLogged / dailyData.size else 0.0
        val bestDay = dailyData.maxByOrNull { it.second }?.takeIf { it.second > 0 }

        return WeeklySummary(
            totalLogged = totalLogged,
            avgPerDay = avgPerDay,
            completionPercent = 0.0,
            activeStreak = 0,
            bestDay = bestDay?.let { BestDay(it.first, it.second) },
        )
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew app:testDebugUnitTest --tests "com.momentum.app.engine.DailyTargetEngineTest" --info`
Expected: ALL PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/engine/DailyTargetEngine.kt \
       app/src/test/java/com/momentum/app/engine/DailyTargetEngineTest.kt
git commit -m "feat: port DailyTargetEngine with health, projection, and weekly summary"
```

---

### Task 10: Create MilestoneEngine with tests

**Files:**
- Create: `app/src/main/java/com/momentum/app/engine/MilestoneEngine.kt`
- Create: `app/src/test/java/com/momentum/app/engine/MilestoneEngineTest.kt`

- [ ] **Step 1: Write the failing tests**

```kotlin
package com.momentum.app.engine

import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.data.model.ProjectEntity
import org.junit.Assert.*
import org.junit.Test

class MilestoneEngineTest {

    private val project = ProjectEntity(
        id = "p1", name = "Test", totalTarget = 100.0,
        startDate = "2026-03-01", deadline = "2026-03-31",
        unit = "hours", createdAt = "2026-03-01",
    )

    @Test
    fun `completes milestone when totalLogged meets target percent`() {
        val milestones = listOf(
            MilestoneEntity("m1", "p1", "Halfway", "2026-03-20", targetPercent = 50.0, targetUnits = null),
        )
        val result = MilestoneEngine.evaluate(milestones, 55.0, project)
        assertEquals("completed", result.milestones[0].status)
        assertTrue(result.justCompleted)
    }

    @Test
    fun `marks milestone missed when date has passed`() {
        val milestones = listOf(
            MilestoneEntity("m1", "p1", "Early Check", "2026-03-10", targetPercent = 30.0, targetUnits = null),
        )
        val result = MilestoneEngine.evaluate(milestones, 10.0, project, todayStr = "2026-03-15")
        assertEquals("missed", result.milestones[0].status)
        assertFalse(result.justCompleted)
    }

    @Test
    fun `leaves pending milestone unchanged when not yet met`() {
        val milestones = listOf(
            MilestoneEntity("m1", "p1", "Halfway", "2026-03-20", targetPercent = 50.0, targetUnits = null),
        )
        val result = MilestoneEngine.evaluate(milestones, 30.0, project, todayStr = "2026-03-14")
        assertEquals("pending", result.milestones[0].status)
        assertFalse(result.justCompleted)
    }

    @Test
    fun `skips already completed milestones`() {
        val milestones = listOf(
            MilestoneEntity("m1", "p1", "Done", "2026-03-10", targetPercent = 20.0, targetUnits = null, status = "completed"),
        )
        val result = MilestoneEngine.evaluate(milestones, 50.0, project)
        assertEquals("completed", result.milestones[0].status)
        assertFalse(result.justCompleted)
    }

    @Test
    fun `uses targetUnits when targetPercent is null`() {
        val milestones = listOf(
            MilestoneEntity("m1", "p1", "Units Check", "2026-03-20", targetPercent = null, targetUnits = 40.0),
        )
        val result = MilestoneEngine.evaluate(milestones, 40.0, project)
        assertEquals("completed", result.milestones[0].status)
        assertTrue(result.justCompleted)
    }

    // --- computeHealth tests ---

    @Test
    fun `milestone health computes days left and required per day`() {
        val milestone = MilestoneEntity("m1", "p1", "Halfway", "2026-03-24", targetPercent = 50.0, targetUnits = null)
        val health = MilestoneEngine.computeHealth(milestone, 100.0, 20.0, "2026-03-14")
        // target = 50% of 100 = 50, remaining = 30, days left = 10
        assertEquals(50.0, health.targetAmount, 0.001)
        assertEquals(20.0, health.currentAmount, 0.001)
        assertEquals(10, health.daysLeft)
        assertEquals(3.0, health.requiredPerDay, 0.001) // 30 / 10
    }

    @Test
    fun `milestone health 100 percent when already met`() {
        val milestone = MilestoneEntity("m1", "p1", "Done", "2026-03-24", targetPercent = 50.0, targetUnits = null)
        val health = MilestoneEngine.computeHealth(milestone, 100.0, 60.0, "2026-03-14")
        assertEquals(100.0, health.currentPercent, 0.001)
        assertEquals(0.0, health.requiredPerDay, 0.001)
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew app:testDebugUnitTest --tests "com.momentum.app.engine.MilestoneEngineTest" --info`
Expected: FAIL

- [ ] **Step 3: Implement MilestoneEngine.kt**

```kotlin
package com.momentum.app.engine

import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.data.model.MilestoneHealth
import com.momentum.app.data.model.ProjectEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.max

object MilestoneEngine {

    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    data class EvalResult(
        val milestones: List<MilestoneEntity>,
        val justCompleted: Boolean,
    )

    fun evaluate(
        milestones: List<MilestoneEntity>,
        totalLogged: Double,
        project: ProjectEntity,
        todayStr: String = LocalDate.now().format(dateFmt),
    ): EvalResult {
        var justCompleted = false
        val updated = milestones.map { m ->
            if (m.status != "pending") return@map m

            val mTarget = if (m.targetPercent != null && (project.totalTarget ?: 0.0) > 0) {
                project.totalTarget!! * (m.targetPercent / 100.0)
            } else {
                m.targetUnits ?: 0.0
            }

            when {
                totalLogged >= mTarget -> {
                    justCompleted = true
                    m.copy(status = "completed")
                }
                ChronoUnit.DAYS.between(
                    LocalDate.parse(m.date, dateFmt),
                    LocalDate.parse(todayStr, dateFmt),
                ) > 0 -> {
                    m.copy(status = "missed")
                }
                else -> m
            }
        }

        return EvalResult(updated, justCompleted)
    }

    fun computeHealth(
        milestone: MilestoneEntity,
        totalTarget: Double,
        totalLogged: Double,
        todayStr: String = LocalDate.now().format(dateFmt),
    ): MilestoneHealth {
        val targetAmount = if (milestone.targetPercent != null && totalTarget > 0) {
            totalTarget * (milestone.targetPercent / 100.0)
        } else {
            milestone.targetUnits ?: 0.0
        }

        val currentPercent = if (targetAmount > 0) (totalLogged / targetAmount) * 100.0 else 0.0
        val daysLeft = max(
            ChronoUnit.DAYS.between(
                LocalDate.parse(todayStr, dateFmt),
                LocalDate.parse(milestone.date, dateFmt),
            ), 0
        )
        val remaining = max(targetAmount - totalLogged, 0.0)
        val requiredPerDay = if (daysLeft > 0) remaining / daysLeft else remaining

        return MilestoneHealth(
            milestone = milestone,
            targetAmount = targetAmount,
            currentAmount = totalLogged,
            targetPercent = 100.0,
            currentPercent = minOf(currentPercent, 100.0),
            daysLeft = daysLeft,
            requiredPerDay = requiredPerDay,
        )
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew app:testDebugUnitTest --tests "com.momentum.app.engine.MilestoneEngineTest" --info`
Expected: ALL PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/engine/MilestoneEngine.kt \
       app/src/test/java/com/momentum/app/engine/MilestoneEngineTest.kt
git commit -m "feat: port MilestoneEngine with status evaluation and health computation"
```

---

### Task 11: Create BadgeEngine with tests

**Files:**
- Create: `app/src/main/java/com/momentum/app/engine/BadgeEngine.kt`
- Create: `app/src/test/java/com/momentum/app/engine/BadgeEngineTest.kt`

- [ ] **Step 1: Write the failing tests**

```kotlin
package com.momentum.app.engine

import com.momentum.app.data.model.BadgeStats
import org.junit.Assert.*
import org.junit.Test

class BadgeEngineTest {

    @Test
    fun `first log badge earned with 1 total log`() {
        val stats = BadgeStats(totalLogs = 1, streak = 0, projectsCount = 1, totalHours = 0.5)
        val earned = BadgeEngine.getEarned(stats)
        assertTrue(earned.any { it.id == "first_log" })
    }

    @Test
    fun `no badges earned with zero stats`() {
        val stats = BadgeStats(totalLogs = 0, streak = 0, projectsCount = 0, totalHours = 0.0)
        val earned = BadgeEngine.getEarned(stats)
        assertTrue(earned.isEmpty())
    }

    @Test
    fun `streak badges earned at correct thresholds`() {
        val stats = BadgeStats(totalLogs = 10, streak = 7, projectsCount = 1, totalHours = 5.0)
        val earned = BadgeEngine.getEarned(stats)
        assertTrue(earned.any { it.id == "streak_3" })
        assertTrue(earned.any { it.id == "streak_7" })
        assertFalse(earned.any { it.id == "streak_14" })
    }

    @Test
    fun `all 12 badges defined`() {
        assertEquals(12, BadgeEngine.ALL_BADGES.size)
    }

    @Test
    fun `next badge progress returns first unearned`() {
        val stats = BadgeStats(totalLogs = 1, streak = 0, projectsCount = 1, totalHours = 0.5)
        val progress = BadgeEngine.getNextProgress(stats)
        assertNotNull(progress)
        assertEquals("streak_3", progress!!.badge.id)
    }

    @Test
    fun `next badge progress returns null when all earned`() {
        val stats = BadgeStats(totalLogs = 100, streak = 30, projectsCount = 3, totalHours = 100.0)
        val progress = BadgeEngine.getNextProgress(stats)
        assertNull(progress)
    }

    @Test
    fun `multi_project badge requires 3 projects`() {
        val stats2 = BadgeStats(totalLogs = 10, streak = 3, projectsCount = 2, totalHours = 5.0)
        assertFalse(BadgeEngine.getEarned(stats2).any { it.id == "multi_project" })

        val stats3 = BadgeStats(totalLogs = 10, streak = 3, projectsCount = 3, totalHours = 5.0)
        assertTrue(BadgeEngine.getEarned(stats3).any { it.id == "multi_project" })
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew app:testDebugUnitTest --tests "com.momentum.app.engine.BadgeEngineTest" --info`
Expected: FAIL

- [ ] **Step 3: Implement BadgeEngine.kt**

```kotlin
package com.momentum.app.engine

import com.momentum.app.data.model.Badge
import com.momentum.app.data.model.BadgeProgress
import com.momentum.app.data.model.BadgeStats

object BadgeEngine {

    private data class BadgeDef(
        val badge: Badge,
        val condition: (BadgeStats) -> Boolean,
        val field: (BadgeStats) -> Double,
        val target: Double,
    )

    private val BADGE_DEFS: List<BadgeDef> = listOf(
        BadgeDef(
            Badge("first_log", "First Step", "navigation", "#6366F1", "#EEF2FF", "Logged your first entry"),
            { it.totalLogs >= 1 }, { it.totalLogs.toDouble() }, 1.0,
        ),
        BadgeDef(
            Badge("streak_3", "Getting Going", "feather", "#22C55E", "#F0FDF4", "3-day streak"),
            { it.streak >= 3 }, { it.streak.toDouble() }, 3.0,
        ),
        BadgeDef(
            Badge("streak_7", "Week Warrior", "zap", "#F59E0B", "#FFFBEB", "7-day streak"),
            { it.streak >= 7 }, { it.streak.toDouble() }, 7.0,
        ),
        BadgeDef(
            Badge("streak_14", "Unstoppable", "trending-up", "#EF4444", "#FEF2F2", "14-day streak"),
            { it.streak >= 14 }, { it.streak.toDouble() }, 14.0,
        ),
        BadgeDef(
            Badge("streak_30", "Legendary", "award", "#D97706", "#FFF7ED", "30-day streak"),
            { it.streak >= 30 }, { it.streak.toDouble() }, 30.0,
        ),
        BadgeDef(
            Badge("logs_10", "Consistent", "edit-3", "#8B5CF6", "#F5F3FF", "10 total logs"),
            { it.totalLogs >= 10 }, { it.totalLogs.toDouble() }, 10.0,
        ),
        BadgeDef(
            Badge("logs_50", "Dedicated", "shield", "#0EA5E9", "#F0F9FF", "50 total logs"),
            { it.totalLogs >= 50 }, { it.totalLogs.toDouble() }, 50.0,
        ),
        BadgeDef(
            Badge("logs_100", "Centurion", "star", "#D97706", "#FFFBEB", "100 total logs"),
            { it.totalLogs >= 100 }, { it.totalLogs.toDouble() }, 100.0,
        ),
        BadgeDef(
            Badge("hours_10", "Time Keeper", "clock", "#14B8A6", "#F0FDFA", "10 hours tracked"),
            { it.totalHours >= 10 }, { it.totalHours }, 10.0,
        ),
        BadgeDef(
            Badge("hours_50", "Marathon", "activity", "#EC4899", "#FDF2F8", "50 hours tracked"),
            { it.totalHours >= 50 }, { it.totalHours }, 50.0,
        ),
        BadgeDef(
            Badge("hours_100", "Deep Worker", "cpu", "#6366F1", "#EEF2FF", "100 hours tracked"),
            { it.totalHours >= 100 }, { it.totalHours }, 100.0,
        ),
        BadgeDef(
            Badge("multi_project", "Multi-tasker", "layers", "#F97316", "#FFF7ED", "3+ active projects"),
            { it.projectsCount >= 3 }, { it.projectsCount.toDouble() }, 3.0,
        ),
    )

    val ALL_BADGES: List<Badge> = BADGE_DEFS.map { it.badge }

    fun getEarned(stats: BadgeStats): List<Badge> =
        BADGE_DEFS.filter { it.condition(stats) }.map { it.badge }

    fun getNextProgress(stats: BadgeStats): BadgeProgress? {
        for (def in BADGE_DEFS) {
            if (!def.condition(stats)) {
                val current = def.field(stats)
                return BadgeProgress(
                    badge = def.badge,
                    current = current,
                    target = def.target,
                    percent = minOf((current / def.target) * 100.0, 99.0),
                )
            }
        }
        return null
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew app:testDebugUnitTest --tests "com.momentum.app.engine.BadgeEngineTest" --info`
Expected: ALL PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/engine/BadgeEngine.kt \
       app/src/test/java/com/momentum/app/engine/BadgeEngineTest.kt
git commit -m "feat: port BadgeEngine with 12 badges and next-progress tracking"
```

---

### Task 12: Create StreakEngine with tests

**Files:**
- Create: `app/src/main/java/com/momentum/app/engine/StreakEngine.kt`
- Create: `app/src/test/java/com/momentum/app/engine/StreakEngineTest.kt`

- [ ] **Step 1: Write the failing tests**

```kotlin
package com.momentum.app.engine

import com.momentum.app.data.dao.DailyTotal
import org.junit.Assert.*
import org.junit.Test

class StreakEngineTest {

    @Test
    fun `zero streak when no logs`() {
        val streak = StreakEngine.computeFromDailyTotals(emptyList(), "2026-03-14")
        assertEquals(0, streak)
    }

    @Test
    fun `streak of 3 for consecutive days`() {
        val dailyTotals = listOf(
            DailyTotal("2026-03-14", 2.0),
            DailyTotal("2026-03-13", 1.5),
            DailyTotal("2026-03-12", 3.0),
        )
        val streak = StreakEngine.computeFromDailyTotals(dailyTotals, "2026-03-14")
        assertEquals(3, streak)
    }

    @Test
    fun `streak breaks on gap`() {
        val dailyTotals = listOf(
            DailyTotal("2026-03-14", 2.0),
            DailyTotal("2026-03-13", 1.5),
            // gap on 2026-03-12
            DailyTotal("2026-03-11", 3.0),
        )
        val streak = StreakEngine.computeFromDailyTotals(dailyTotals, "2026-03-14")
        assertEquals(2, streak)
    }

    @Test
    fun `streak starts from yesterday if today has no log`() {
        val dailyTotals = listOf(
            DailyTotal("2026-03-13", 1.5),
            DailyTotal("2026-03-12", 3.0),
            DailyTotal("2026-03-11", 2.0),
        )
        val streak = StreakEngine.computeFromDailyTotals(dailyTotals, "2026-03-14")
        assertEquals(3, streak)
    }

    @Test
    fun `zero amount days do not count`() {
        val dailyTotals = listOf(
            DailyTotal("2026-03-14", 2.0),
            DailyTotal("2026-03-13", 0.0), // zero doesn't count
        )
        val streak = StreakEngine.computeFromDailyTotals(dailyTotals, "2026-03-14")
        assertEquals(1, streak)
    }

    @Test
    fun `rest days do not break streak`() {
        // 2026-03-15 is a Sunday (rest day 0=Sunday)
        val dailyTotals = listOf(
            DailyTotal("2026-03-16", 2.0), // Monday
            // 2026-03-15 = Sunday (rest day, no log needed)
            DailyTotal("2026-03-14", 3.0), // Saturday
            DailyTotal("2026-03-13", 1.0), // Friday
        )
        val streak = StreakEngine.computeFromDailyTotals(dailyTotals, "2026-03-16", restDaysJson = "[0]")
        assertEquals(3, streak) // Sun doesn't break it
    }

    @Test
    fun `rest days with no rest config still break streak`() {
        val dailyTotals = listOf(
            DailyTotal("2026-03-16", 2.0),
            // gap on 2026-03-15
            DailyTotal("2026-03-14", 3.0),
        )
        val streak = StreakEngine.computeFromDailyTotals(dailyTotals, "2026-03-16", restDaysJson = "[]")
        assertEquals(1, streak)
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew app:testDebugUnitTest --tests "com.momentum.app.engine.StreakEngineTest" --info`
Expected: FAIL

- [ ] **Step 3: Implement StreakEngine.kt**

```kotlin
package com.momentum.app.engine

import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.dao.LogDao
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object StreakEngine {

    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    /**
     * Parses the project's restDays JSON string (e.g. "[0,6]" for Sun/Sat) into a set of day-of-week indices.
     * 0=Sunday, 6=Saturday. Maps to java.time.DayOfWeek (1=Monday..7=Sunday).
     */
    private fun parseRestDays(restDaysJson: String): Set<Int> {
        return try {
            restDaysJson.trim('[', ']').split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun isRestDay(date: LocalDate, restDayIndices: Set<Int>): Boolean {
        // restDays uses 0=Sunday convention; LocalDate.dayOfWeek uses 1=Monday..7=Sunday
        val sundayBasedIndex = date.dayOfWeek.value % 7 // Monday=1..Sunday=0
        return sundayBasedIndex in restDayIndices
    }

    /**
     * Computes streak from pre-fetched daily totals (for unit testing without DB).
     * dailyTotals should be ordered by date DESC.
     * restDaysJson: project's rest days config, e.g. "[0,6]" for Sun/Sat.
     * Rest days do not break streaks.
     */
    fun computeFromDailyTotals(
        dailyTotals: List<DailyTotal>,
        todayStr: String,
        restDaysJson: String = "[]",
    ): Int {
        val datesWithLogs = dailyTotals
            .filter { it.total > 0 }
            .map { it.date }
            .toSet()

        val restDayIndices = parseRestDays(restDaysJson)
        var checkDate = LocalDate.parse(todayStr, dateFmt)

        // If today has no log and is not a rest day, start counting from yesterday
        if (!datesWithLogs.contains(todayStr) && !isRestDay(checkDate, restDayIndices)) {
            checkDate = checkDate.minusDays(1)
        }

        var streak = 0
        for (i in 0 until 60) {
            val dateStr = checkDate.format(dateFmt)
            if (datesWithLogs.contains(dateStr)) {
                streak++
                checkDate = checkDate.minusDays(1)
            } else if (isRestDay(checkDate, restDayIndices)) {
                // Rest days don't break streaks but don't count toward them
                checkDate = checkDate.minusDays(1)
            } else {
                break
            }
        }

        return streak
    }

    /**
     * Computes streak by querying the LogDao directly.
     * Used by repositories at runtime.
     */
    suspend fun computeStreak(
        projectId: String,
        logDao: LogDao,
        restDaysJson: String = "[]",
        todayStr: String = LocalDate.now().format(dateFmt),
    ): Int {
        val dailyTotals = logDao.getDailyTotals(projectId, 60)
        return computeFromDailyTotals(dailyTotals, todayStr, restDaysJson)
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew app:testDebugUnitTest --tests "com.momentum.app.engine.StreakEngineTest" --info`
Expected: ALL PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/engine/StreakEngine.kt \
       app/src/test/java/com/momentum/app/engine/StreakEngineTest.kt
git commit -m "feat: port StreakEngine with consecutive-day tracking"
```

---

## Chunk 4: Wire It All Together + Final Verification

### Task 13: Commit repositories (now that engines exist)

**Files:**
- Already created in Tasks 6-8

- [ ] **Step 1: Verify full compilation**

Run: `./gradlew app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Commit all repositories**

```bash
git add app/src/main/java/com/momentum/app/data/repository/ProjectRepository.kt \
       app/src/main/java/com/momentum/app/data/repository/LogRepository.kt \
       app/src/main/java/com/momentum/app/data/repository/TaskRepository.kt
git commit -m "feat: add ProjectRepository, LogRepository, and TaskRepository"
```

---

### Task 14: Run all tests and verify clean build

- [ ] **Step 1: Run all unit tests**

Run: `./gradlew app:testDebugUnitTest --info`
Expected: ALL PASS (DailyTargetEngineTest, MilestoneEngineTest, BadgeEngineTest, StreakEngineTest)

- [ ] **Step 2: Run full debug build**

Run: `./gradlew app:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Verify file structure**

Expected new/modified files:
```
app/src/main/java/com/momentum/app/
├── data/
│   ├── dao/
│   │   ├── LogDao.kt          (modified — new queries)
│   │   ├── MilestoneDao.kt    (modified — updateStatus)
│   │   ├── ProjectDao.kt      (modified — new queries)
│   │   ├── SettingsDao.kt     (new)
│   │   ├── TaskDao.kt         (modified — new queries)
│   │   └── TimerDao.kt        (new)
│   ├── db/
│   │   └── MomentumDatabase.kt (modified — v2, new entities)
│   ├── model/
│   │   ├── DomainModels.kt    (new)
│   │   └── Entities.kt        (modified — timer + settings entities)
│   └── repository/
│       ├── LogRepository.kt   (new)
│       ├── ProjectRepository.kt (new)
│       └── TaskRepository.kt  (new)
├── di/
│   └── DatabaseModule.kt      (modified — new DAOs)
└── engine/
    ├── BadgeEngine.kt         (new)
    ├── DailyTargetEngine.kt   (new)
    ├── MilestoneEngine.kt     (new)
    └── StreakEngine.kt         (new)

app/src/test/java/com/momentum/app/engine/
├── BadgeEngineTest.kt         (new)
├── DailyTargetEngineTest.kt   (new)
├── MilestoneEngineTest.kt     (new)
└── StreakEngineTest.kt         (new)
```

- [ ] **Step 4: Final summary commit if any loose ends**

Only if there are uncommitted changes from fixes during verification.
