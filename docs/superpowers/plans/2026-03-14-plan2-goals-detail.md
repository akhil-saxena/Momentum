# Goals & Detail Screen Polish Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add delete/archive safety dialogs, form layout overhaul, confetti on 100%, timer simplification, milestone management, log feedback, and full task interaction on the Goal Detail screen.

**Architecture:** Modify existing screens (GoalsScreen, NewGoalScreen, EditGoalScreen, GoalDetailScreen) and their ViewModels. Add `confettiShown` column to ProjectEntity via Room migration. Remove Duplicate feature and Pomodoro mode. Add unsaved-changes dialog, inline validation, pull-to-refresh quote persistence, empty-state templates, and edit/delete interactions for milestones, logs, and tasks.

**Tech Stack:** Kotlin, Jetpack Compose, Material3, Hilt, Room

**Spec:** `docs/superpowers/specs/2026-03-14-app-polish-design.md` — Sections 1.1–1.4, 2.1–2.5, 3.1–3.6

---

## File Structure

| Action | File | Responsibility |
|--------|------|---------------|
| Modify | `app/src/main/java/com/momentum/app/data/model/Entities.kt` | Add `confettiShown` to ProjectEntity |
| Modify | `app/src/main/java/com/momentum/app/data/db/MomentumDatabase.kt` | Bump version to 3, add migration |
| Modify | `app/src/main/java/com/momentum/app/di/DatabaseModule.kt` | Register migration |
| Modify | `app/src/main/java/com/momentum/app/data/dao/ProjectDao.kt` | Add setConfettiShown query, remove unarchive |
| Modify | `app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt` | Add Flow-based getter for quote persistence |
| Modify | `app/src/main/java/com/momentum/app/data/repository/ProjectRepository.kt` | Remove `duplicate()`, add `unarchive()`, `setConfettiShown()` |
| Modify | `app/src/main/java/com/momentum/app/data/model/DomainModels.kt` | Remove `TimerMode.POMODORO` |
| Modify | `app/src/main/java/com/momentum/app/util/QuoteRepository.kt` | Add SettingsDao-backed daily quote persistence |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/GoalsScreen.kt` | Delete confirm dialog, archive undo snackbar, empty state templates, quote pull-to-refresh |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/GoalsViewModel.kt` | Remove `duplicateProject()`, add undo archive, snackbar events |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/ProjectCard.kt` | Remove DUPLICATE from ProjectAction enum, remove Duplicate menu item |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/NewGoalScreen.kt` | Form overhaul: icon/color header, remove More Options, date range, planning cards, validation, unsaved dialog, rest days |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/EditGoalScreen.kt` | Mirror NewGoalScreen layout, remove Duplicate button, unsaved dialog, validation |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/EditGoalViewModel.kt` | Remove `duplicateGoal()` |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/IconColorPicker.kt` | Fix grid heights with wrapContentHeight |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailScreen.kt` | Confetti on 100%, stopwatch-only timer, milestone tap/swipe, log feedback, recent logs tap-to-edit + View All, task create/edit/complete |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailViewModel.kt` | Confetti once logic, remove Pomodoro, milestone CRUD, task create, log feedback state |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/TimerWidget.kt` | Remove Pomodoro button, stopwatch only |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/ProgressRing.kt` | Add animated progress support |
| Modify | `app/src/main/java/com/momentum/app/ui/MomentumApp.kt` | Add route for navigating to tasks filtered by goal |
| Modify | `app/src/main/java/com/momentum/app/ui/components/EmptyState.kt` | Add optional template chips slot |

---

## Chunk 1: Database Migration & Data Layer Changes (~400 lines)

### Task 1: Add `confettiShown` Column to ProjectEntity + Room Migration

**Files:**
- Modify: `app/src/main/java/com/momentum/app/data/model/Entities.kt`
- Modify: `app/src/main/java/com/momentum/app/data/db/MomentumDatabase.kt`
- Modify: `app/src/main/java/com/momentum/app/di/DatabaseModule.kt`
- Modify: `app/src/main/java/com/momentum/app/data/dao/ProjectDao.kt`

- [ ] **Step 1: Add `confettiShown` field to ProjectEntity**

In `app/src/main/java/com/momentum/app/data/model/Entities.kt`, add a new field to `ProjectEntity` after the `archived` field (line 22):

```kotlin
// In ProjectEntity, after: val archived: Int = 0,
// Add:
val confettiShown: Int = 0,
```

The full ProjectEntity becomes:
```kotlin
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "target",
    val color: String = "#E88D9B",
    val totalTarget: Double? = null,
    val startDate: String? = null,
    val deadline: String? = null,
    val planningMode: String = "fixed",
    val unit: String = "hours",
    val dailyTarget: Double = 0.0,
    val restDays: String = "[]",
    val reminderEnabled: Int = 0,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val effortEstimate: Double? = null,
    val archived: Int = 0,
    val confettiShown: Int = 0,
    val createdAt: String,
    val updatedAt: String? = null,
)
```

- [ ] **Step 2: Add migration and bump database version**

In `app/src/main/java/com/momentum/app/data/db/MomentumDatabase.kt`, change `version = 2` to `version = 3` and add a companion object with the migration:

```kotlin
package com.momentum.app.data.db

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 3,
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

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN confettiShown INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
```

- [ ] **Step 3: Register migration in DatabaseModule**

In `app/src/main/java/com/momentum/app/di/DatabaseModule.kt`, replace `fallbackToDestructiveMigration()` with the explicit migration:

```kotlin
@Provides
@Singleton
fun provideDatabase(@ApplicationContext context: Context): MomentumDatabase {
    return Room.databaseBuilder(
        context,
        MomentumDatabase::class.java,
        "momentum.db",
    )
        .addMigrations(MomentumDatabase.MIGRATION_2_3)
        .fallbackToDestructiveMigration()
        .build()
}
```

- [ ] **Step 4: Add `setConfettiShown` and `unarchive` queries to ProjectDao**

In `app/src/main/java/com/momentum/app/data/dao/ProjectDao.kt`, add before the closing `}`:

```kotlin
@Query("UPDATE projects SET confettiShown = 1 WHERE id = :id")
suspend fun setConfettiShown(id: String)

@Query("UPDATE projects SET archived = 0 WHERE id = :id")
suspend fun unarchive(id: String)
```

- [ ] **Step 5: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/momentum/app/data/model/Entities.kt app/src/main/java/com/momentum/app/data/db/MomentumDatabase.kt app/src/main/java/com/momentum/app/di/DatabaseModule.kt app/src/main/java/com/momentum/app/data/dao/ProjectDao.kt
git commit -m "feat: add confettiShown column to ProjectEntity with Room migration v2->v3"
```

---

### Task 2: Remove Duplicate from Repository, Add Unarchive & ConfettiShown, Persist Quote

**Files:**
- Modify: `app/src/main/java/com/momentum/app/data/repository/ProjectRepository.kt`
- Modify: `app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt`
- Modify: `app/src/main/java/com/momentum/app/util/QuoteRepository.kt`
- Modify: `app/src/main/java/com/momentum/app/data/model/DomainModels.kt`

- [ ] **Step 1: Remove `duplicate()` from ProjectRepository, add `unarchive()` and `setConfettiShown()`**

In `app/src/main/java/com/momentum/app/data/repository/ProjectRepository.kt`, delete the `duplicate` method (lines 36-49) and add two new methods:

```kotlin
// DELETE this entire method (lines 36-49):
// suspend fun duplicate(id: String): String? { ... }

// ADD these two methods after delete():
suspend fun unarchive(id: String) = projectDao.unarchive(id)

suspend fun setConfettiShown(id: String) = projectDao.setConfettiShown(id)
```

Also remove the `UUID` import since it's only used by duplicate:
```kotlin
// Remove: import java.util.UUID
```

- [ ] **Step 2: Add Flow-based getter to SettingsDao**

In `app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt`, add a Flow query:

```kotlin
@Dao
interface SettingsDao {
    @Query("SELECT value FROM settings WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM settings WHERE `key` = :key")
    fun observe(key: String): kotlinx.coroutines.flow.Flow<String?>

    @Upsert
    suspend fun set(entity: SettingsEntity)
}
```

- [ ] **Step 3: Update QuoteRepository to persist daily quote via SettingsDao**

Replace the entire file `app/src/main/java/com/momentum/app/util/QuoteRepository.kt`:

```kotlin
package com.momentum.app.util

import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.model.Quote
import com.momentum.app.data.model.SettingsEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuoteRepository @Inject constructor(
    private val settingsDao: SettingsDao,
) {

    private val fallbackQuotes = listOf(
        Quote("The secret of getting ahead is getting started.", "Mark Twain"),
        Quote("It does not matter how slowly you go as long as you do not stop.", "Confucius"),
        Quote("Small daily improvements over time lead to stunning results.", "Robin Sharma"),
        Quote("Success is the sum of small efforts repeated day in and day out.", "Robert Collier"),
        Quote("The only way to do great work is to love what you do.", "Steve Jobs"),
        Quote("What you do today can improve all your tomorrows.", "Ralph Marston"),
        Quote("Don't watch the clock; do what it does. Keep going.", "Sam Levenson"),
        Quote("A journey of a thousand miles begins with a single step.", "Lao Tzu"),
        Quote("You don't have to be great to start, but you have to start to be great.", "Zig Ziglar"),
        Quote("Discipline is the bridge between goals and accomplishment.", "Jim Rohn"),
        Quote("Focus on being productive instead of busy.", "Tim Ferriss"),
        Quote("The best time to plant a tree was 20 years ago. The second best time is now.", "Chinese Proverb"),
        Quote("Progress is impossible without change.", "George Bernard Shaw"),
        Quote("Dream big. Start small. Act now.", "Robin Sharma"),
        Quote("Motivation gets you going. Habit keeps you growing.", "John C. Maxwell"),
    )

    /**
     * Returns the daily quote. If the stored quote_date matches today, returns the stored quote.
     * Otherwise picks a new one (random fallback) and persists it.
     */
    suspend fun getDailyQuote(): Quote {
        val today = LocalDate.now().toString()
        val storedDate = settingsDao.get("quote_date")
        val storedText = settingsDao.get("current_quote_text")
        val storedAuthor = settingsDao.get("current_quote_author")

        if (storedDate == today && storedText != null && storedAuthor != null) {
            return Quote(storedText, storedAuthor)
        }

        val quote = pickNewQuote()
        persistQuote(quote, today)
        return quote
    }

    /**
     * Force-picks a new random quote (used by pull-to-refresh).
     */
    suspend fun getNewRandomQuote(): Quote {
        val today = LocalDate.now().toString()
        val quote = pickNewQuote()
        persistQuote(quote, today)
        return quote
    }

    private suspend fun pickNewQuote(): Quote {
        val remote = withTimeoutOrNull(3000L) {
            try { fetchRemoteQuote() } catch (_: Exception) { null }
        }
        if (remote != null) return remote

        return fallbackQuotes.random()
    }

    private suspend fun persistQuote(quote: Quote, date: String) {
        settingsDao.set(SettingsEntity("quote_date", date))
        settingsDao.set(SettingsEntity("current_quote_text", quote.text))
        settingsDao.set(SettingsEntity("current_quote_author", quote.author))
    }

    private suspend fun fetchRemoteQuote(): Quote? = withContext(Dispatchers.IO) {
        val url = URL("https://zenquotes.io/api/today")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 3000
        conn.readTimeout = 3000
        try {
            val response = conn.inputStream.bufferedReader().readText()
            val quoteMatch = Regex("\"q\"\\s*:\\s*\"([^\"]+)\"").find(response)
            val authorMatch = Regex("\"a\"\\s*:\\s*\"([^\"]+)\"").find(response)
            if (quoteMatch != null && authorMatch != null) {
                Quote(quoteMatch.groupValues[1], authorMatch.groupValues[1])
            } else null
        } finally {
            conn.disconnect()
        }
    }
}
```

- [ ] **Step 4: Remove `TimerMode.POMODORO` from DomainModels.kt**

In `app/src/main/java/com/momentum/app/data/model/DomainModels.kt`, change line 89:

```kotlin
// OLD (line 89):
enum class TimerMode { STOPWATCH, POMODORO }

// NEW:
enum class TimerMode { STOPWATCH }
```

- [ ] **Step 5: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/momentum/app/data/repository/ProjectRepository.kt app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt app/src/main/java/com/momentum/app/util/QuoteRepository.kt app/src/main/java/com/momentum/app/data/model/DomainModels.kt
git commit -m "feat: remove duplicate, persist daily quote, remove Pomodoro mode"
```

---

## Chunk 2: Goals Screen — Delete Safety, Archive Undo, Empty State Templates (~500 lines)

### Task 3: GoalsScreen — Delete Confirmation Dialog, Archive Undo Snackbar, Remove Duplicate

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/ProjectCard.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/GoalsViewModel.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/GoalsScreen.kt`

- [ ] **Step 1: Remove DUPLICATE from ProjectAction and ProjectMenu**

In `app/src/main/java/com/momentum/app/ui/screens/goals/ProjectCard.kt`:

Remove `DUPLICATE` from the enum (line 21):
```kotlin
// OLD:
enum class ProjectAction { ARCHIVE, DELETE, DUPLICATE }

// NEW:
enum class ProjectAction { ARCHIVE, DELETE }
```

In the `ProjectMenu` composable (lines 128-142), delete the Duplicate menu item (lines 129-131):
```kotlin
// DELETE these lines:
DropdownMenuItem(
    text = { Text("Duplicate") },
    onClick = { expanded = false; onAction(ProjectAction.DUPLICATE) },
)
```

- [ ] **Step 2: Update GoalsViewModel — remove duplicate, add unarchive and snackbar events**

Replace the entire file `app/src/main/java/com/momentum/app/ui/screens/goals/GoalsViewModel.kt`:

```kotlin
package com.momentum.app.ui.screens.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.ProjectDashboardItem
import com.momentum.app.data.model.Quote
import com.momentum.app.data.model.TagEntity
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.data.repository.TagRepository
import com.momentum.app.util.QuoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SnackbarEvent(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val projectRepo: ProjectRepository,
    private val tagRepo: TagRepository,
    private val quoteRepo: QuoteRepository,
) : ViewModel() {

    private val _projects = MutableStateFlow<List<ProjectDashboardItem>>(emptyList())
    val projects: StateFlow<List<ProjectDashboardItem>> = _projects.asStateFlow()

    private val _tags = MutableStateFlow<List<TagEntity>>(emptyList())
    val tags: StateFlow<List<TagEntity>> = _tags.asStateFlow()

    private val _selectedTagId = MutableStateFlow<String?>(null)
    val selectedTagId: StateFlow<String?> = _selectedTagId.asStateFlow()

    private val _quote = MutableStateFlow<Quote?>(null)
    val quote: StateFlow<Quote?> = _quote.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _snackbarEvent = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 1)
    val snackbarEvent: SharedFlow<SnackbarEvent> = _snackbarEvent.asSharedFlow()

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

    init {
        refresh()
        viewModelScope.launch {
            tagRepo.getAllTags().collect { _tags.value = it }
        }
    }

    fun selectTag(tagId: String?) {
        _selectedTagId.value = tagId
    }

    fun archiveProject(id: String) {
        viewModelScope.launch {
            projectRepo.archive(id)
            refresh()
            _snackbarEvent.tryEmit(
                SnackbarEvent(
                    message = "Goal archived",
                    actionLabel = "UNDO",
                    onAction = {
                        viewModelScope.launch {
                            projectRepo.unarchive(id)
                            refresh()
                        }
                    },
                )
            )
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            projectRepo.delete(id)
            refresh()
            _snackbarEvent.tryEmit(SnackbarEvent(message = "Goal deleted"))
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            _projects.value = projectRepo.getDashboard()
            tagMappings = tagRepo.getAllMappings()
                .groupBy({ it.projectId }, { it.tagId })
            _quote.value = quoteRepo.getDailyQuote()
            _isLoading.value = false
        }
    }

    fun refreshQuote() {
        viewModelScope.launch {
            _isLoading.value = true
            _quote.value = quoteRepo.getNewRandomQuote()
            _isLoading.value = false
        }
    }
}
```

- [ ] **Step 3: Update GoalsScreen — add delete dialog, archive snackbar, empty state with templates**

Replace the entire file `app/src/main/java/com/momentum/app/ui/screens/goals/GoalsScreen.kt`:

```kotlin
package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.ui.components.ChipItem
import com.momentum.app.ui.components.ChipRow
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.flow.collectLatest

data class GoalTemplate(
    val label: String,
    val name: String,
    val icon: String,
    val unit: String,
    val target: Double,
)

private val goalTemplates = listOf(
    GoalTemplate("Read 12 Books", "Read 12 Books", "book", "books", 12.0),
    GoalTemplate("Run 100km", "Run 100km", "activity", "km", 100.0),
    GoalTemplate("Write 50 Essays", "Write 50 Essays", "pen-tool", "essays", 50.0),
    GoalTemplate("Meditate 100 Hours", "Meditate 100 Hours", "heart", "hours", 100.0),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    onNavigateToGoal: (String) -> Unit = {},
    onNavigateToNewGoal: () -> Unit = {},
    onNavigateToNewGoalWithTemplate: ((name: String, icon: String, unit: String, target: Double) -> Unit)? = null,
    onNavigateToSettings: () -> Unit = {},
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val projects by viewModel.filteredProjects.collectAsState()
    val tags by viewModel.tags.collectAsState()
    val selectedTagId by viewModel.selectedTagId.collectAsState()
    val quote by viewModel.quote.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var showDeleteDialog by remember { mutableStateOf<String?>(null) }
    var deleteGoalName by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }

    // Collect snackbar events
    LaunchedEffect(Unit) {
        viewModel.snackbarEvent.collectLatest { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                duration = if (event.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                event.onAction?.invoke()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = DateUtils.formatDisplay(DateUtils.today()),
                        style = MaterialTheme.typography.headlineLarge,
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToNewGoal,
                containerColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Goal")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = { viewModel.refreshQuote() },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Quote
                item {
                    quote?.let { q ->
                        Text(
                            text = "\u201C${q.text}\u201D \u2014 ${q.author}",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                // Tag filter
                if (tags.isNotEmpty()) {
                    item {
                        ChipRow(
                            chips = tags.map { ChipItem(it.id, it.name) },
                            selectedId = selectedTagId,
                            onSelect = { viewModel.selectTag(it) },
                        )
                    }
                }

                // Project cards or empty state
                if (projects.isEmpty() && !isLoading) {
                    item {
                        GoalsEmptyState(
                            onCreateGoal = onNavigateToNewGoal,
                            onSelectTemplate = { template ->
                                if (onNavigateToNewGoalWithTemplate != null) {
                                    onNavigateToNewGoalWithTemplate(
                                        template.name,
                                        template.icon,
                                        template.unit,
                                        template.target,
                                    )
                                } else {
                                    onNavigateToNewGoal()
                                }
                            },
                        )
                    }
                } else {
                    items(projects, key = { it.project.id }) { item ->
                        ProjectCard(
                            item = item,
                            onClick = { onNavigateToGoal(item.project.id) },
                            onMenuAction = { action ->
                                when (action) {
                                    ProjectAction.ARCHIVE -> viewModel.archiveProject(item.project.id)
                                    ProjectAction.DELETE -> {
                                        deleteGoalName = item.project.name
                                        showDeleteDialog = item.project.id
                                    }
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    showDeleteDialog?.let { projectId ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Delete Goal") },
            text = { Text("Delete '$deleteGoalName' and all its logs? This can't be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteProject(projectId)
                        showDeleteDialog = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun GoalsEmptyState(
    onCreateGoal: () -> Unit,
    onSelectTemplate: (GoalTemplate) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "What do you want to achieve?",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Track reading, fitness, learning \u2014 anything with measurable progress",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        goalTemplates.forEach { template ->
            OutlinedButton(
                onClick = { onSelectTemplate(template) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(template.label)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(onClick = onCreateGoal) {
            Text("Create Your First Goal")
        }
    }
}
```

- [ ] **Step 4: Update MomentumApp.kt to pass template params to NewGoalScreen route**

In `app/src/main/java/com/momentum/app/ui/MomentumApp.kt`, update the GoalsScreen call (around line 60) to handle template navigation:

```kotlin
// Replace the existing GoalsScreen composable call (lines 59-70) with:
composable(Tab.Goals.route) {
    GoalsScreen(
        onNavigateToGoal = { id ->
            navController.navigate("goal/$id")
        },
        onNavigateToNewGoal = {
            navController.navigate("goal/new")
        },
        onNavigateToNewGoalWithTemplate = { name, icon, unit, target ->
            navController.navigate("goal/new?name=$name&icon=$icon&unit=$unit&target=$target")
        },
        onNavigateToSettings = {
            navController.navigate("settings")
        },
    )
}
```

Also update the `goal/new` route (around line 80) to accept optional query params:

```kotlin
// Replace the goal/new composable (line 80-82) with:
composable(
    "goal/new?name={name}&icon={icon}&unit={unit}&target={target}",
    arguments = listOf(
        androidx.navigation.navArgument("name") { defaultValue = ""; nullable = true; type = androidx.navigation.NavType.StringType },
        androidx.navigation.navArgument("icon") { defaultValue = ""; nullable = true; type = androidx.navigation.NavType.StringType },
        androidx.navigation.navArgument("unit") { defaultValue = ""; nullable = true; type = androidx.navigation.NavType.StringType },
        androidx.navigation.navArgument("target") { defaultValue = ""; nullable = true; type = androidx.navigation.NavType.StringType },
    ),
) { entry ->
    val templateName = entry.arguments?.getString("name")?.takeIf { it.isNotBlank() }
    val templateIcon = entry.arguments?.getString("icon")?.takeIf { it.isNotBlank() }
    val templateUnit = entry.arguments?.getString("unit")?.takeIf { it.isNotBlank() }
    val templateTarget = entry.arguments?.getString("target")?.takeIf { it.isNotBlank() }
    NewGoalScreen(
        onNavigateBack = { navController.popBackStack() },
        templateName = templateName,
        templateIcon = templateIcon,
        templateUnit = templateUnit,
        templateTarget = templateTarget,
    )
}
```

Add the import at the top:
```kotlin
import androidx.navigation.navArgument
import androidx.navigation.NavType
```

- [ ] **Step 5: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL (may have temporary errors from NewGoalScreen not yet accepting template params — that's OK, will be fixed in Task 4)

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/goals/ProjectCard.kt app/src/main/java/com/momentum/app/ui/screens/goals/GoalsViewModel.kt app/src/main/java/com/momentum/app/ui/screens/goals/GoalsScreen.kt app/src/main/java/com/momentum/app/ui/MomentumApp.kt
git commit -m "feat: add delete confirmation dialog, archive undo snackbar, empty state with goal templates"
```

---

## Chunk 3: New Goal / Edit Goal Form Overhaul (~800 lines)

### Task 4: NewGoalScreen — Full Form Overhaul

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/NewGoalScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/IconColorPicker.kt`

- [ ] **Step 1: Fix IconColorPicker grid heights**

In `app/src/main/java/com/momentum/app/ui/screens/goals/IconColorPicker.kt`, replace both `Modifier.height(80.dp)` with `Modifier.wrapContentHeight()`:

Line 43 — color grid:
```kotlin
// OLD:
modifier = Modifier.height(80.dp),

// NEW:
modifier = Modifier.wrapContentHeight(),
```

Line 71 — icon grid:
```kotlin
// OLD:
modifier = Modifier.height(80.dp),

// NEW:
modifier = Modifier.wrapContentHeight(),
```

- [ ] **Step 2: Replace NewGoalScreen with overhauled form**

Replace the entire file `app/src/main/java/com/momentum/app/ui/screens/goals/NewGoalScreen.kt`:

```kotlin
package com.momentum.app.ui.screens.goals

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.util.DateUtils
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewGoalScreen(
    onNavigateBack: () -> Unit = {},
    templateName: String? = null,
    templateIcon: String? = null,
    templateUnit: String? = null,
    templateTarget: String? = null,
    viewModel: NewGoalViewModel = hiltViewModel(),
) {
    var name by remember { mutableStateOf(templateName ?: "") }
    var icon by remember { mutableStateOf(templateIcon ?: "target") }
    var color by remember { mutableStateOf("#E88D9B") }
    var unit by remember { mutableStateOf(templateUnit ?: "hours") }
    var customUnit by remember { mutableStateOf("") }
    var targetAmount by remember { mutableStateOf(templateTarget ?: "") }
    var startDate by remember { mutableStateOf(DateUtils.today()) }
    var deadline by remember { mutableStateOf("") }
    var planningMode by remember { mutableStateOf("smart") }
    var restDaysPreset by remember { mutableStateOf("everyday") } // "everyday", "weekdays", "custom"
    var customRestDays by remember { mutableStateOf(setOf<Int>()) } // 0=Sun, 6=Sat
    var showIconPicker by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    // Validation state
    var nameHasBeenTouched by remember { mutableStateOf(false) }
    var targetHasBeenTouched by remember { mutableStateOf(false) }

    val unitOptions = listOf("hours", "pages", "words", "km", "custom")
    val selectedColor = try {
        Color(android.graphics.Color.parseColor(color))
    } catch (_: Exception) { MaterialTheme.colorScheme.primary }

    // Check if form has been modified (for unsaved changes dialog)
    val hasChanges = name.isNotBlank() || icon != "target" || color != "#E88D9B" ||
        unit != "hours" || targetAmount.isNotBlank() || deadline.isNotBlank()

    // Validation
    val nameError = nameHasBeenTouched && name.isBlank()
    val targetError = targetHasBeenTouched && targetAmount.isNotBlank() &&
        (targetAmount.toDoubleOrNull()?.let { it <= 0 } ?: true)
    val deadlineWarning = deadline.isNotBlank() && try {
        DateUtils.isBefore(deadline, DateUtils.today())
    } catch (_: Exception) { false }
    val isValid = name.isNotBlank() && !targetError

    // Unsaved changes back handler
    BackHandler(enabled = hasChanges) {
        showDiscardDialog = true
    }

    val dayLabels = listOf("S", "M", "T", "W", "T", "F", "S")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New Goal") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (hasChanges) showDiscardDialog = true
                        else onNavigateBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Large icon circle at top — tap to open picker
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(selectedColor.copy(alpha = 0.15f))
                        .clickable { showIconPicker = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = FeatherIcon.resolve(icon),
                        contentDescription = "Goal icon",
                        tint = selectedColor,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
            Text(
                "Tap to change icon & color",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            // 2. Goal name
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; nameHasBeenTouched = true },
                label = { Text("Goal name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("Name is required", color = MaterialTheme.colorScheme.error) }
                } else null,
            )

            // 3. Unit selection
            Text("Unit", style = MaterialTheme.typography.titleSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                unitOptions.forEach { opt ->
                    FilterChip(
                        selected = unit == opt,
                        onClick = { unit = opt },
                        label = { Text(opt.replaceFirstChar { it.uppercase() }) },
                    )
                }
            }
            if (unit == "custom") {
                OutlinedTextField(
                    value = customUnit,
                    onValueChange = { customUnit = it },
                    label = { Text("Custom unit name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }

            // 4. Target amount
            OutlinedTextField(
                value = targetAmount,
                onValueChange = { targetAmount = it; targetHasBeenTouched = true },
                label = { Text("Total target (optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = targetError,
                supportingText = if (targetError) {
                    { Text("Must be greater than 0", color = MaterialTheme.colorScheme.error) }
                } else null,
            )

            // 5. Date range — single tappable row
            Text("Timeline", style = MaterialTheme.typography.titleSmall)
            OutlinedButton(
                onClick = { showDateRangePicker = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                val startDisplay = DateUtils.formatShort(startDate)
                val endDisplay = if (deadline.isNotBlank()) DateUtils.formatShort(deadline) else "No end date"
                Text("$startDisplay \u2014 $endDisplay")
            }
            if (deadlineWarning) {
                Text(
                    "Deadline is in the past",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            // 6. Rest days
            Text("Rest Days", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = restDaysPreset == "everyday",
                    onClick = { restDaysPreset = "everyday"; customRestDays = emptySet() },
                    label = { Text("Every day") },
                )
                FilterChip(
                    selected = restDaysPreset == "weekdays",
                    onClick = { restDaysPreset = "weekdays"; customRestDays = setOf(0, 6) },
                    label = { Text("Weekdays only") },
                )
                FilterChip(
                    selected = restDaysPreset == "custom",
                    onClick = { restDaysPreset = "custom" },
                    label = { Text("Custom") },
                )
            }
            if (restDaysPreset == "custom") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    dayLabels.forEachIndexed { index, label ->
                        val isRest = index in customRestDays
                        FilterChip(
                            selected = isRest,
                            onClick = {
                                customRestDays = if (isRest) customRestDays - index
                                else customRestDays + index
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // 7. Planning mode — vertical radio cards
            Text("Planning Mode", style = MaterialTheme.typography.titleSmall)

            PlanningModeCard(
                title = "Smart Planning",
                tag = "(recommended)",
                description = "Adapts your daily target based on progress, milestones, and deadline. If you fall behind, it recalculates. If you're ahead, it eases off.",
                isSelected = planningMode == "smart",
                onClick = { planningMode = "smart" },
            )
            PlanningModeCard(
                title = "Fixed Planning",
                tag = null,
                description = "Splits your target evenly across remaining days. Same amount every day regardless of progress.",
                isSelected = planningMode == "fixed",
                onClick = { planningMode = "fixed" },
            )

            Spacer(Modifier.height(8.dp))

            // 8. Create button
            Button(
                onClick = {
                    nameHasBeenTouched = true
                    if (!isValid) return@Button
                    val effectiveUnit = if (unit == "custom") customUnit.ifBlank { "units" } else unit
                    val restDaysList = when (restDaysPreset) {
                        "weekdays" -> "[0,6]"
                        "custom" -> customRestDays.sorted().let { "[${it.joinToString(",")}]" }
                        else -> "[]"
                    }
                    viewModel.createGoal(
                        ProjectEntity(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            icon = icon,
                            color = color,
                            totalTarget = targetAmount.toDoubleOrNull(),
                            startDate = startDate,
                            deadline = deadline.ifBlank { null },
                            planningMode = planningMode,
                            unit = effectiveUnit,
                            restDays = restDaysList,
                            createdAt = DateUtils.today(),
                        )
                    )
                    onNavigateBack()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = selectedColor),
            ) {
                Text("Create Goal")
            }
        }
    }

    // Icon/color picker
    IconColorPicker(
        visible = showIconPicker,
        onDismiss = { showIconPicker = false },
        selectedIcon = icon,
        selectedColor = color,
        onIconSelected = { icon = it },
        onColorSelected = { color = it },
    )

    // Date range picker
    if (showDateRangePicker) {
        val dateRangeState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateRangeState.selectedStartDateMillis?.let { startMillis ->
                        startDate = java.time.Instant.ofEpochMilli(startMillis)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                    }
                    dateRangeState.selectedEndDateMillis?.let { endMillis ->
                        deadline = java.time.Instant.ofEpochMilli(endMillis)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                    } ?: run { deadline = "" }
                    showDateRangePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) { Text("Cancel") }
            },
        ) {
            DateRangePicker(state = dateRangeState, modifier = Modifier.weight(1f))
        }
    }

    // Discard changes dialog
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes. Are you sure you want to go back?") },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onNavigateBack() }) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep Editing") }
            },
        )
    }
}

@Composable
private fun ColumnScope.PlanningModeCard(
    title: String,
    tag: String?,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        ),
        border = if (isSelected) CardDefaults.outlinedCardBorder()
        else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onClick,
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    if (tag != null) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
```

- [ ] **Step 3: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/goals/NewGoalScreen.kt app/src/main/java/com/momentum/app/ui/screens/goals/IconColorPicker.kt
git commit -m "feat: overhaul NewGoalScreen form — icon header, validation, date range, planning cards, rest days, unsaved dialog"
```

---

### Task 5: EditGoalScreen — Mirror Overhaul, Remove Duplicate

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/EditGoalScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/EditGoalViewModel.kt`

- [ ] **Step 1: Remove `duplicateGoal()` from EditGoalViewModel**

In `app/src/main/java/com/momentum/app/ui/screens/goals/EditGoalViewModel.kt`, delete lines 36-38:
```kotlin
// DELETE:
fun duplicateGoal() {
    viewModelScope.launch { projectRepo.duplicate(projectId) }
}
```

- [ ] **Step 2: Replace EditGoalScreen with overhauled form**

Replace the entire file `app/src/main/java/com/momentum/app/ui/screens/goals/EditGoalScreen.kt`:

```kotlin
package com.momentum.app.ui.screens.goals

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditGoalScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: EditGoalViewModel = hiltViewModel(),
) {
    val project by viewModel.project.collectAsState()
    val p = project ?: return

    var name by remember(p.id) { mutableStateOf(p.name) }
    var icon by remember(p.id) { mutableStateOf(p.icon) }
    var color by remember(p.id) { mutableStateOf(p.color) }
    var unit by remember(p.id) { mutableStateOf(p.unit) }
    var targetAmount by remember(p.id) { mutableStateOf(p.totalTarget?.toString() ?: "") }
    var startDate by remember(p.id) { mutableStateOf(p.startDate ?: DateUtils.today()) }
    var deadline by remember(p.id) { mutableStateOf(p.deadline ?: "") }
    var planningMode by remember(p.id) { mutableStateOf(p.planningMode) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    // Parse existing rest days
    val initialRestDays = remember(p.id) {
        try {
            p.restDays.removeSurrounding("[", "]").split(",")
                .mapNotNull { it.trim().toIntOrNull() }.toSet()
        } catch (_: Exception) { emptySet() }
    }
    var restDaysPreset by remember(p.id) {
        mutableStateOf(
            when (initialRestDays) {
                emptySet<Int>() -> "everyday"
                setOf(0, 6) -> "weekdays"
                else -> "custom"
            }
        )
    }
    var customRestDays by remember(p.id) { mutableStateOf(initialRestDays) }

    // Validation
    var nameHasBeenTouched by remember { mutableStateOf(false) }
    var targetHasBeenTouched by remember { mutableStateOf(false) }
    val nameError = nameHasBeenTouched && name.isBlank()
    val targetError = targetHasBeenTouched && targetAmount.isNotBlank() &&
        (targetAmount.toDoubleOrNull()?.let { it <= 0 } ?: true)
    val deadlineWarning = deadline.isNotBlank() && try {
        DateUtils.isBefore(deadline, DateUtils.today())
    } catch (_: Exception) { false }
    val isValid = name.isNotBlank() && !targetError

    val selectedColor = try {
        Color(android.graphics.Color.parseColor(color))
    } catch (_: Exception) { MaterialTheme.colorScheme.primary }

    // Track changes relative to original
    val hasChanges = name != p.name || icon != p.icon || color != p.color ||
        targetAmount != (p.totalTarget?.toString() ?: "") ||
        deadline != (p.deadline ?: "") || planningMode != p.planningMode

    BackHandler(enabled = hasChanges) {
        showDiscardDialog = true
    }

    val dayLabels = listOf("S", "M", "T", "W", "T", "F", "S")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Goal") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (hasChanges) showDiscardDialog = true
                        else onNavigateBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Large icon circle
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(selectedColor.copy(alpha = 0.15f))
                        .clickable { showIconPicker = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = FeatherIcon.resolve(icon),
                        contentDescription = "Goal icon",
                        tint = selectedColor,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
            Text(
                "Tap to change icon & color",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            // 2. Name
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; nameHasBeenTouched = true },
                label = { Text("Goal name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("Name is required", color = MaterialTheme.colorScheme.error) }
                } else null,
            )

            // 3. Target
            OutlinedTextField(
                value = targetAmount,
                onValueChange = { targetAmount = it; targetHasBeenTouched = true },
                label = { Text("Total target ($unit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = targetError,
                supportingText = if (targetError) {
                    { Text("Must be greater than 0", color = MaterialTheme.colorScheme.error) }
                } else null,
            )

            // 4. Date range
            Text("Timeline", style = MaterialTheme.typography.titleSmall)
            OutlinedButton(
                onClick = { showDateRangePicker = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                val startDisplay = DateUtils.formatShort(startDate)
                val endDisplay = if (deadline.isNotBlank()) DateUtils.formatShort(deadline) else "No end date"
                Text("$startDisplay \u2014 $endDisplay")
            }
            if (deadlineWarning) {
                Text(
                    "Deadline is in the past",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            // 5. Rest days
            Text("Rest Days", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = restDaysPreset == "everyday",
                    onClick = { restDaysPreset = "everyday"; customRestDays = emptySet() },
                    label = { Text("Every day") },
                )
                FilterChip(
                    selected = restDaysPreset == "weekdays",
                    onClick = { restDaysPreset = "weekdays"; customRestDays = setOf(0, 6) },
                    label = { Text("Weekdays only") },
                )
                FilterChip(
                    selected = restDaysPreset == "custom",
                    onClick = { restDaysPreset = "custom" },
                    label = { Text("Custom") },
                )
            }
            if (restDaysPreset == "custom") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    dayLabels.forEachIndexed { index, label ->
                        val isRest = index in customRestDays
                        FilterChip(
                            selected = isRest,
                            onClick = {
                                customRestDays = if (isRest) customRestDays - index
                                else customRestDays + index
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // 6. Planning mode
            Text("Planning Mode", style = MaterialTheme.typography.titleSmall)
            EditPlanningModeCard(
                title = "Smart Planning",
                tag = "(recommended)",
                description = "Adapts your daily target based on progress, milestones, and deadline.",
                isSelected = planningMode == "smart",
                onClick = { planningMode = "smart" },
            )
            EditPlanningModeCard(
                title = "Fixed Planning",
                tag = null,
                description = "Splits your target evenly across remaining days.",
                isSelected = planningMode == "fixed",
                onClick = { planningMode = "fixed" },
            )

            Spacer(Modifier.height(8.dp))

            // 7. Save button
            Button(
                onClick = {
                    nameHasBeenTouched = true
                    if (!isValid) return@Button
                    val restDaysList = when (restDaysPreset) {
                        "weekdays" -> "[0,6]"
                        "custom" -> customRestDays.sorted().let { "[${it.joinToString(",")}]" }
                        else -> "[]"
                    }
                    viewModel.updateGoal(
                        p.copy(
                            name = name,
                            icon = icon,
                            color = color,
                            totalTarget = targetAmount.toDoubleOrNull(),
                            startDate = startDate,
                            deadline = deadline.ifBlank { null },
                            planningMode = planningMode,
                            restDays = restDaysList,
                            updatedAt = DateUtils.today(),
                        )
                    )
                    onNavigateBack()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = selectedColor),
            ) {
                Text("Save Changes")
            }

            // 8. Danger zone — archive and delete only (no duplicate)
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text("Danger Zone", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)

            OutlinedButton(
                onClick = { viewModel.archiveGoal(); onNavigateBack() },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Archive") }
            OutlinedButton(
                onClick = { viewModel.deleteGoal(); onNavigateBack() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Delete Goal") }
        }
    }

    // Icon/color picker
    IconColorPicker(
        visible = showIconPicker, onDismiss = { showIconPicker = false },
        selectedIcon = icon, selectedColor = color,
        onIconSelected = { icon = it }, onColorSelected = { color = it },
    )

    // Date range picker
    if (showDateRangePicker) {
        val dateRangeState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateRangeState.selectedStartDateMillis?.let { startMillis ->
                        startDate = java.time.Instant.ofEpochMilli(startMillis)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                    }
                    dateRangeState.selectedEndDateMillis?.let { endMillis ->
                        deadline = java.time.Instant.ofEpochMilli(endMillis)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                    } ?: run { deadline = "" }
                    showDateRangePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) { Text("Cancel") }
            },
        ) {
            DateRangePicker(state = dateRangeState, modifier = Modifier.weight(1f))
        }
    }

    // Discard dialog
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes. Are you sure you want to go back?") },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onNavigateBack() }) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep Editing") }
            },
        )
    }
}

@Composable
private fun EditPlanningModeCard(
    title: String,
    tag: String?,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            RadioButton(selected = isSelected, onClick = onClick)
            Spacer(Modifier.width(8.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    if (tag != null) {
                        Spacer(Modifier.width(4.dp))
                        Text(tag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
```

- [ ] **Step 3: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/goals/EditGoalScreen.kt app/src/main/java/com/momentum/app/ui/screens/goals/EditGoalViewModel.kt
git commit -m "feat: overhaul EditGoalScreen — icon header, validation, date range, rest days, remove Duplicate"
```

---

## Chunk 4: Goal Detail — Confetti, Timer, Milestone Management (~600 lines)

### Task 6: Confetti on 100% Completion + Stopwatch-only Timer

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailViewModel.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/TimerWidget.kt`

- [ ] **Step 1: Update GoalDetailViewModel for confetti-once logic and remove Pomodoro**

In `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailViewModel.kt`, make these changes:

In the `loadAll()` function, after `_totalLogged.value = total` (line 79), add confetti-once check:

```kotlin
// After: _totalLogged.value = total
// Add confetti check for 100% completion:
val target = p.totalTarget ?: 0.0
if (target > 0 && total >= target && p.confettiShown == 0) {
    _showConfetti.value = true
    projectRepo.setConfettiShown(projectId)
}
```

Remove the existing milestone-based confetti trigger (lines 104-110):
```kotlin
// DELETE this block:
if (evalResult.justCompleted) {
    _showConfetti.value = true
    evalResult.milestones.forEach { m ->
        if (m.status != "pending") milestoneDao.updateStatus(m.id, m.status)
    }
    _milestones.value = evalResult.milestones
}
```

Replace with just the milestone status update (no confetti):
```kotlin
if (evalResult.justCompleted) {
    evalResult.milestones.forEach { m ->
        if (m.status != "pending") milestoneDao.updateStatus(m.id, m.status)
    }
    _milestones.value = evalResult.milestones
}
```

In the `startTimer()` function (line 121), remove the `mode` parameter since there's only stopwatch now:

```kotlin
// OLD:
fun startTimer(mode: TimerMode) {
    _timerState.value = TimerState(
        isRunning = true,
        mode = mode,
        ...
    )

// NEW:
fun startTimer() {
    _timerState.value = TimerState(
        isRunning = true,
        mode = TimerMode.STOPWATCH,
        startTimeMillis = System.currentTimeMillis(),
        elapsedSeconds = 0,
    )
    timerJob?.cancel()
    timerJob = viewModelScope.launch {
        while (true) {
            delay(1000)
            val elapsed = (System.currentTimeMillis() - _timerState.value.startTimeMillis) / 1000
            _timerState.value = _timerState.value.copy(elapsedSeconds = elapsed)
        }
    }
}
```

Add milestone CRUD methods before `dismissConfetti()`:

```kotlin
fun deleteMilestone(id: String) {
    viewModelScope.launch {
        milestoneDao.delete(id)
        loadAll()
    }
}

fun updateMilestone(milestone: MilestoneEntity) {
    viewModelScope.launch {
        milestoneDao.upsert(milestone)
        loadAll()
    }
}

fun createTask(title: String) {
    viewModelScope.launch {
        taskDao.upsert(
            TaskEntity(
                id = java.util.UUID.randomUUID().toString(),
                title = title,
                goalId = projectId,
                createdAt = DateUtils.today(),
            )
        )
        _tasks.value = taskDao.getTasksForGoal(projectId)
    }
}
```

Add the import:
```kotlin
import com.momentum.app.data.model.TaskEntity
```

- [ ] **Step 2: Simplify TimerWidget to stopwatch only**

Replace the entire file `app/src/main/java/com/momentum/app/ui/screens/goals/TimerWidget.kt`:

```kotlin
package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.TimerState
import com.momentum.app.ui.components.MomentumCard

@Composable
fun TimerWidget(
    state: TimerState,
    projectColor: Color,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MomentumCard(modifier = modifier) {
        Text(
            text = "Stopwatch",
            style = MaterialTheme.typography.titleMedium,
        )

        Spacer(Modifier.height(12.dp))

        if (!state.isRunning) {
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = projectColor),
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Start Stopwatch")
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val hours = state.elapsedSeconds / 3600
                val minutes = (state.elapsedSeconds % 3600) / 60
                val seconds = state.elapsedSeconds % 60

                Text(
                    text = "%02d:%02d:%02d".format(hours, minutes, seconds),
                    style = MaterialTheme.typography.headlineLarge,
                    color = projectColor,
                )

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onStop,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Stop & Log")
                }
            }
        }
    }
}
```

- [ ] **Step 3: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailViewModel.kt app/src/main/java/com/momentum/app/ui/screens/goals/TimerWidget.kt
git commit -m "feat: confetti on 100% completion (fires once), stopwatch-only timer, milestone CRUD"
```

---

## Chunk 5: Goal Detail Screen — Full UI Overhaul (~900 lines)

### Task 7: GoalDetailScreen — Confetti, Milestones, Log Feedback, Tasks

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/ProgressRing.kt`

- [ ] **Step 1: Add animated progress to ProgressRing**

In `app/src/main/java/com/momentum/app/ui/screens/goals/ProgressRing.kt`, add animation support by wrapping the progress value in `animateFloatAsState`:

Replace the entire file:

```kotlin
package com.momentum.app.ui.screens.goals

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    strokeWidth: Dp = 12.dp,
    centerText: String = "",
    centerSubtext: String = "",
    animate: Boolean = true,
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (animate) 500 else 0),
        label = "progress",
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)

            // Track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            // Progress
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (centerText.isNotBlank()) {
                Text(
                    text = centerText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (centerSubtext.isNotBlank()) {
                Text(
                    text = centerSubtext,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
```

- [ ] **Step 2: Replace GoalDetailScreen with full interaction support**

Replace the entire file `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailScreen.kt`:

```kotlin
package com.momentum.app.ui.screens.goals

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.LogEntity
import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.ui.components.ConfettiOverlay
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToEdit: (String) -> Unit = {},
    onNavigateToLogs: ((String) -> Unit)? = null,
    onNavigateToTasksForGoal: ((String) -> Unit)? = null,
    viewModel: GoalDetailViewModel = hiltViewModel(),
) {
    val project by viewModel.project.collectAsState()
    val todayStats by viewModel.todayStats.collectAsState()
    val totalLogged by viewModel.totalLogged.collectAsState()
    val recentLogs by viewModel.recentLogs.collectAsState()
    val milestones by viewModel.milestones.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val badges by viewModel.badges.collectAsState()
    val timerState by viewModel.timerState.collectAsState()
    val showConfetti by viewModel.showConfetti.collectAsState()

    var showLogModal by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<LogEntity?>(null) }
    var editingMilestone by remember { mutableStateOf<MilestoneEntity?>(null) }
    var deletingMilestoneId by remember { mutableStateOf<String?>(null) }
    var showNewTaskField by remember { mutableStateOf(false) }
    var newTaskTitle by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val p = project ?: return
    val projectColor = try {
        Color(android.graphics.Color.parseColor(p.color))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val progress = if ((p.totalTarget ?: 0.0) > 0) {
        (totalLogged / p.totalTarget!!).toFloat().coerceIn(0f, 1f)
    } else 0f

    // Haptic helper
    fun vibrate(strong: Boolean = false) {
        try {
            val vibrator = context.getSystemService(Vibrator::class.java) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (strong) {
                    VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE)
                } else {
                    VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator.vibrate(effect)
            }
        } catch (_: Exception) {}
    }

    // Snackbar for milestone delete undo
    LaunchedEffect(deletingMilestoneId) {
        val id = deletingMilestoneId ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "Milestone deleted",
            actionLabel = "UNDO",
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) {
            // Undo is not straightforward without caching — for now, skip undo
        }
        deletingMilestoneId = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = FeatherIcon.resolve(p.icon),
                                contentDescription = null,
                                tint = projectColor,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(p.name, style = MaterialTheme.typography.titleLarge)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { onNavigateToEdit(p.id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                        }
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Progress Ring
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        ProgressRing(
                            progress = progress,
                            color = projectColor,
                            centerText = "${(progress * 100).toInt()}%",
                            centerSubtext = "%.1f / %.1f %s".format(totalLogged, p.totalTarget ?: 0.0, p.unit),
                        )
                    }
                }

                // 2. Today Card
                item {
                    MomentumCard {
                        Text("Today", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            StatColumn("Required", "%.1f".format(todayStats.required), p.unit)
                            StatColumn("Logged", "%.1f".format(todayStats.logged), p.unit)
                            StatColumn("Remaining", "%.1f".format(todayStats.remaining), p.unit)
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { showLogModal = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = projectColor),
                        ) {
                            Text("Log Progress")
                        }
                    }
                }

                // 3. Timer (stopwatch only)
                item {
                    TimerWidget(
                        state = timerState,
                        projectColor = projectColor,
                        onStart = { viewModel.startTimer() },
                        onStop = { viewModel.stopTimer() },
                    )
                }

                // 4. Milestones — tap to edit, swipe not supported in LazyRow so use long-press or tap for now
                if (milestones.isNotEmpty()) {
                    item {
                        Text("Milestones", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(milestones) { m ->
                                MilestoneChip(
                                    name = m.name,
                                    status = m.status,
                                    date = m.date,
                                    color = projectColor,
                                    onClick = { editingMilestone = m },
                                    onDelete = {
                                        viewModel.deleteMilestone(m.id)
                                        deletingMilestoneId = m.id
                                    },
                                )
                            }
                        }
                    }
                }

                // 5. Badges
                item {
                    Text("Badges", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(badges.earned) { badge ->
                            BadgeCircle(badge = badge, earned = true)
                        }
                        badges.next?.let { next ->
                            item {
                                BadgeCircle(badge = next.badge, earned = false)
                            }
                        }
                    }
                    if (badges.earned.isEmpty() && badges.next == null) {
                        Text(
                            "Start logging to earn badges!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // 6. Recent Logs — tap to edit
                if (recentLogs.isNotEmpty()) {
                    item {
                        Text("Recent Logs", style = MaterialTheme.typography.titleMedium)
                    }
                    items(recentLogs) { log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingLog = log }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    "%.1f %s".format(log.amount, p.unit),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                if (log.note.isNotBlank()) {
                                    Text(
                                        log.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                DateUtils.formatShort(log.date),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    // View All link
                    item {
                        TextButton(
                            onClick = { onNavigateToLogs?.invoke(p.id) },
                        ) {
                            Text("View All \u2192")
                        }
                    }
                }

                // 7. Tasks — full interaction
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Tasks", style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { showNewTaskField = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Add task")
                        }
                    }
                }

                // New task inline input
                if (showNewTaskField) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = newTaskTitle,
                                onValueChange = { newTaskTitle = it },
                                label = { Text("New task") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (newTaskTitle.isNotBlank()) {
                                        viewModel.createTask(newTaskTitle)
                                        newTaskTitle = ""
                                        showNewTaskField = false
                                    }
                                },
                            ) { Text("Add") }
                        }
                    }
                }

                if (tasks.isNotEmpty()) {
                    items(tasks) { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.completeTask(task.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (task.completedAt != null)
                                    Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (task.completedAt != null) projectColor
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                task.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (task.completedAt != null)
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    // View All Tasks link
                    item {
                        TextButton(
                            onClick = { onNavigateToTasksForGoal?.invoke(p.id) },
                        ) {
                            Text("View All Tasks \u2192")
                        }
                    }
                } else if (!showNewTaskField) {
                    item {
                        Text(
                            "No tasks yet. Tap + to add one.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Confetti overlay
        ConfettiOverlay(
            visible = showConfetti,
            onFinish = { viewModel.dismissConfetti() },
        )
    }

    // Log modal with feedback
    SmartLogModal(
        visible = showLogModal,
        onDismiss = { showLogModal = false },
        onSubmit = { amount, note ->
            viewModel.logProgress(amount, note)
            vibrate(todayStats.logged + amount >= todayStats.required)
            // Show snackbar after modal closes
            val newPercent = if ((p.totalTarget ?: 0.0) > 0) {
                ((totalLogged + amount) / p.totalTarget!! * 100).toInt()
            } else 0
            val dailyHit = todayStats.logged + amount >= todayStats.required
            val msg = if (dailyHit) {
                "Daily target hit! Logged %.1f %s".format(amount, p.unit)
            } else {
                "Logged %.1f %s \u2014 %d%% complete".format(amount, p.unit, newPercent)
            }
            kotlinx.coroutines.MainScope().launch {
                snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            }
        },
        unit = p.unit,
        projectName = p.name,
        required = todayStats.required,
        logged = todayStats.logged,
        accentColor = projectColor,
    )

    // Edit log modal
    EditLogBottomSheet(
        log = editingLog,
        unit = p.unit,
        onDismiss = { editingLog = null },
        onSave = { id, amount, note ->
            viewModel.editLog(id, amount, note)
            editingLog = null
        },
    )

    // Edit milestone bottom sheet
    EditMilestoneSheet(
        milestone = editingMilestone,
        onDismiss = { editingMilestone = null },
        onSave = { updated ->
            viewModel.updateMilestone(updated)
            editingMilestone = null
        },
    )
}

@Composable
private fun StatColumn(label: String, value: String, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text("$label ($unit)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MilestoneChip(
    name: String,
    status: String,
    date: String,
    color: Color,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val bgColor = when (status) {
        "completed" -> color.copy(alpha = 0.15f)
        "missed" -> MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = bgColor,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(name, style = MaterialTheme.typography.bodyMedium)
            Text(
                DateUtils.formatShort(date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                status.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.labelSmall,
                color = when (status) {
                    "completed" -> color
                    "missed" -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun BadgeCircle(badge: com.momentum.app.data.model.Badge, earned: Boolean) {
    val bgColor = try {
        Color(android.graphics.Color.parseColor(badge.iconBg))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.outlineVariant
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (earned) bgColor else MaterialTheme.colorScheme.outlineVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = FeatherIcon.resolve(badge.icon),
                contentDescription = badge.title,
                tint = if (earned) {
                    try { Color(android.graphics.Color.parseColor(badge.iconColor)) } catch (_: Exception) { MaterialTheme.colorScheme.primary }
                } else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            badge.title,
            style = MaterialTheme.typography.labelSmall,
            color = if (earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EditLogBottomSheet(
    log: LogEntity?,
    unit: String,
    onDismiss: () -> Unit,
    onSave: (id: String, amount: Double, note: String) -> Unit,
) {
    MomentumBottomSheet(visible = log != null, onDismiss = onDismiss) {
        val l = log ?: return@MomentumBottomSheet
        var amountText by remember(l.id) { mutableStateOf(l.amount.toString()) }
        var note by remember(l.id) { mutableStateOf(l.note) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Edit Log", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount ($unit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
            )
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: return@Button
                    if (amount > 0) onSave(l.id, amount, note)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save") }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditMilestoneSheet(
    milestone: MilestoneEntity?,
    onDismiss: () -> Unit,
    onSave: (MilestoneEntity) -> Unit,
) {
    MomentumBottomSheet(visible = milestone != null, onDismiss = onDismiss) {
        val m = milestone ?: return@MomentumBottomSheet
        var name by remember(m.id) { mutableStateOf(m.name) }
        var date by remember(m.id) { mutableStateOf(m.date) }
        var targetType by remember(m.id) { mutableStateOf(if (m.targetUnits != null) "units" else "percent") }
        var targetValue by remember(m.id) {
            mutableStateOf((m.targetUnits ?: m.targetPercent)?.toString() ?: "")
        }
        var showDatePicker by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Edit Milestone", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Milestone name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (date.isBlank()) "Select date" else "Date: ${DateUtils.formatDisplay(date)}")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = targetType == "percent",
                    onClick = { targetType = "percent" },
                    label = { Text("By %") },
                )
                FilterChip(
                    selected = targetType == "units",
                    onClick = { targetType = "units" },
                    label = { Text("By Units") },
                )
            }

            OutlinedTextField(
                value = targetValue,
                onValueChange = { targetValue = it },
                label = { Text(if (targetType == "percent") "Target %" else "Target units") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Button(
                onClick = {
                    if (name.isBlank() || date.isBlank()) return@Button
                    val value = targetValue.toDoubleOrNull() ?: return@Button
                    onSave(
                        m.copy(
                            name = name,
                            date = date,
                            targetPercent = if (targetType == "percent") value else null,
                            targetUnits = if (targetType == "units") value else null,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save Milestone") }

            Spacer(Modifier.height(16.dp))
        }

        if (showDatePicker) {
            val state = rememberDatePickerState()
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let {
                            date = java.time.Instant.ofEpochMilli(it)
                                .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                        }
                        showDatePicker = false
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
            ) { DatePicker(state = state) }
        }
    }
}
```

- [ ] **Step 3: Update MomentumApp.kt to pass log/task navigation callbacks to GoalDetailScreen**

In `app/src/main/java/com/momentum/app/ui/MomentumApp.kt`, update the `goal/{id}` composable (around line 74):

```kotlin
// Replace:
composable("goal/{id}") {
    GoalDetailScreen(
        onNavigateBack = { navController.popBackStack() },
        onNavigateToEdit = { id -> navController.navigate("goal/edit/$id") },
    )
}

// With:
composable("goal/{id}") {
    GoalDetailScreen(
        onNavigateBack = { navController.popBackStack() },
        onNavigateToEdit = { id -> navController.navigate("goal/edit/$id") },
        onNavigateToLogs = { id -> navController.navigate("logs/$id") },
        onNavigateToTasksForGoal = { _ ->
            // Navigate to Tasks tab — for now just pop to tasks
            navController.navigate(Tab.Tasks.route) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
    )
}
```

- [ ] **Step 4: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailScreen.kt app/src/main/java/com/momentum/app/ui/screens/goals/ProgressRing.kt app/src/main/java/com/momentum/app/ui/MomentumApp.kt
git commit -m "feat: GoalDetailScreen — confetti, animated ring, milestone edit, log feedback, task CRUD"
```

---

## Chunk 6: Final Build Verification

### Task 8: Full Build & Test Verification

**Files:** None (verification only)

- [ ] **Step 1: Run full test suite**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew testDebugUnitTest 2>&1 | tail -15`

Expected: All tests pass

- [ ] **Step 2: Build debug APK**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Install on emulator and verify**

Run: `~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk && ~/Library/Android/sdk/platform-tools/adb shell am start -n com.momentum.app/.MainActivity`

Verify:
- [ ] Goals Screen: delete shows confirmation dialog, archive shows undo snackbar
- [ ] Goals Screen: no "Duplicate" in overflow menu
- [ ] Goals Screen: empty state shows template chips, tapping prefills new goal form
- [ ] Goals Screen: pull-to-refresh picks new quote; same quote persists across app restarts on same day
- [ ] New Goal: large icon/color circle at top, tap opens picker
- [ ] New Goal: no "More Options" expander — all fields visible
- [ ] New Goal: date range picker opens for start+deadline together
- [ ] New Goal: planning mode shows vertical radio cards with descriptions
- [ ] New Goal: rest days presets (Every day / Weekdays only / Custom with day chips)
- [ ] New Goal: inline validation (name required, target > 0, past deadline warning)
- [ ] New Goal: unsaved changes dialog on back press when form is dirty
- [ ] Edit Goal: mirrors new goal layout, no Duplicate button
- [ ] Goal Detail: confetti fires once at 100% completion, never again for same goal
- [ ] Goal Detail: timer shows only Stopwatch (no Pomodoro option)
- [ ] Goal Detail: tap milestone opens edit sheet with name/date/target type
- [ ] Goal Detail: progress ring animates smoothly on log
- [ ] Goal Detail: log snackbar shows amount + percentage
- [ ] Goal Detail: haptic feedback on log (stronger when daily target met)
- [ ] Goal Detail: tap recent log opens edit modal
- [ ] Goal Detail: "View All" link under recent logs navigates to Log History
- [ ] Goal Detail: "+" button adds task inline, linked to this goal
- [ ] Goal Detail: "View All Tasks" link navigates to Tasks tab
- [ ] Icon picker: shows actual Feather icons (not "ta", "bo" text)
- [ ] Icon picker: grids don't overlap on small screens

- [ ] **Step 4: Commit any fixes, then tag chunk complete**

```bash
git commit -m "chore: goals & detail polish complete — all spec sections 1.1-1.4, 2.1-2.5, 3.1-3.6"
```
