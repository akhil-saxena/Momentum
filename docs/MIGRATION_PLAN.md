# Momentum Native Android — Full Migration Plan

## Architecture

```
com.momentum.app/
├── data/
│   ├── db/          MomentumDatabase, migrations
│   ├── dao/         Room DAOs (5)
│   ├── model/       Entities + domain models
│   └── repository/  Repository classes (bridge DAO → ViewModel)
├── di/              Hilt modules
├── engine/          Pure Kotlin computation (daily targets, milestones, badges, streaks)
├── ui/
│   ├── theme/       Material 3 colors, typography, shapes
│   ├── components/  Shared composables (cards, chips, modals, pickers)
│   ├── screens/
│   │   ├── goals/       GoalsScreen, GoalDetailScreen, NewGoalScreen, EditGoalScreen
│   │   ├── tasks/       TasksScreen
│   │   ├── calendar/    CalendarScreen
│   │   ├── settings/    SettingsScreen
│   │   └── logs/        LogHistoryScreen
│   └── navigation/  NavHost, routes, bottom nav
├── util/            Date utils, haptics, notifications, export, quotes
├── sync/            Google Drive backup/restore
├── widget/          Home screen widget (Glance)
└── MomentumApp.kt   Hilt application
```

---

## Week 1: Data Layer + Engine

### Day 1-2: Room Database Complete

**Files to create:**

`data/model/Entities.kt` ✅ (done)
- ProjectEntity, TaskEntity, LogEntity, MilestoneEntity, TagEntity, ProjectTagMap

`data/model/DomainModels.kt` (new)
```
- ProjectDashboardItem(project, totalLogged, loggedToday, plannedToday, streak, health, requiredToday, requiredMessage)
- DailyPlan(id, projectId, date, plannedAmount, isSkipped)
- TimerSession(id, projectId, startTime, endTime, durationMinutes, date)
- WeeklySummary(totalLogged, avgPerDay, completionPercent, activeStreak, bestDay)
- MilestoneHealth(milestone, targetAmount, currentAmount, targetPercent, currentPercent, daysLeft, requiredPerDay)
- Badge(id, title, icon, iconColor, iconBg, description, condition)
- Quote(text, author)
```

`data/dao/ProjectDao.kt` ✅ (done — extend with):
```kotlin
@Query("SELECT * FROM projects WHERE archived = 0")
fun getActiveProjectsFlow(): Flow<List<ProjectEntity>>

@Query("SELECT COALESCE(SUM(amount), 0) FROM logs WHERE projectId = :id")
suspend fun getTotalLogged(id: String): Double

@Query("SELECT COALESCE(SUM(amount), 0) FROM logs WHERE projectId = :id AND date = :date")
suspend fun getLoggedForDate(id: String, date: String): Double

@Query("SELECT COUNT(*) FROM logs WHERE projectId = :id AND date = :date AND amount > 0")
suspend fun hasLoggedOnDate(id: String, date: String): Boolean
```

`data/dao/TaskDao.kt` ✅ (done — extend with):
```kotlin
@Query("SELECT * FROM tasks WHERE goalId = :goalId ORDER BY completedAt IS NOT NULL, createdAt DESC")
suspend fun getTasksForGoal(goalId: String): List<TaskEntity>

@Query("SELECT * FROM tasks WHERE completedAt IS NOT NULL AND completedAt >= :start AND completedAt <= :end")
suspend fun getCompletedTasksForDateRange(start: String, end: String): List<TaskEntity>

@Query("SELECT * FROM tasks WHERE dueDate >= :start AND dueDate <= :end AND (:goalId IS NULL OR goalId = :goalId)")
suspend fun getTasksForRange(start: String, end: String, goalId: String? = null): List<TaskEntity>
```

`data/dao/LogDao.kt` ✅ (done — extend with):
```kotlin
@Query("SELECT * FROM logs WHERE projectId = :projectId ORDER BY date DESC, createdAt DESC LIMIT :limit OFFSET :offset")
suspend fun getLogsPaginated(projectId: String, limit: Int, offset: Int): List<LogEntity>

@Query("SELECT * FROM logs WHERE projectId = :projectId AND date = :date")
suspend fun getLogsForDate(projectId: String, date: String): List<LogEntity>

@Query("SELECT COUNT(*) FROM logs WHERE projectId = :projectId")
suspend fun getLogCount(projectId: String): Int

@Insert
suspend fun insertAll(logs: List<LogEntity>)  // batch insert
```

`data/dao/SettingsDao.kt` (new):
```kotlin
@Dao
interface SettingsDao {
    @Query("SELECT value FROM settings WHERE key = :key")
    suspend fun get(key: String): String?

    @Query("INSERT OR REPLACE INTO settings (key, value) VALUES (:key, :value)")
    suspend fun set(key: String, value: String)
}
```

`data/dao/TimerDao.kt` (new):
```kotlin
@Dao
interface TimerDao {
    @Query("SELECT * FROM timer_sessions WHERE endTime IS NULL LIMIT 1")
    suspend fun getActiveSession(): TimerSessionEntity?

    @Insert
    suspend fun insert(session: TimerSessionEntity)

    @Query("UPDATE timer_sessions SET endTime = :endTime, durationMinutes = :duration WHERE id = :id")
    suspend fun stop(id: String, endTime: String, duration: Double)
}
```

### Day 3: Repositories

`data/repository/ProjectRepository.kt`:
```kotlin
@Singleton
class ProjectRepository @Inject constructor(
    private val projectDao: ProjectDao,
    private val logDao: LogDao,
    private val milestoneDao: MilestoneDao,
    private val taskDao: TaskDao,
) {
    fun getActiveProjects(): Flow<List<ProjectEntity>>
    suspend fun getById(id: String): ProjectEntity?
    suspend fun create(project: ProjectEntity)
    suspend fun update(project: ProjectEntity)
    suspend fun archive(id: String)
    suspend fun delete(id: String)
    suspend fun duplicate(id: String): String  // returns new id
    suspend fun getDashboard(): List<ProjectDashboardItem>
    suspend fun getProjectStats(id: String): ProjectStats
}
```

`data/repository/TaskRepository.kt`:
```kotlin
@Singleton
class TaskRepository @Inject constructor(private val taskDao: TaskDao) {
    fun getTasksForDate(date: String): Flow<List<TaskEntity>>
    suspend fun create(task: TaskEntity)
    suspend fun update(id: String, updates: Map<String, Any?>)
    suspend fun complete(id: String)
    suspend fun uncomplete(id: String)
    suspend fun delete(id: String)
    suspend fun getUpcoming(afterDate: String): List<TaskEntity>
}
```

`data/repository/LogRepository.kt`:
```kotlin
@Singleton
class LogRepository @Inject constructor(private val logDao: LogDao) {
    suspend fun addLog(projectId: String, date: String, amount: Double, note: String, metric: String)
    suspend fun updateLog(id: String, amount: Double, note: String)
    suspend fun deleteLog(id: String)
    suspend fun getLogsPaginated(projectId: String, page: Int, pageSize: Int = 20): List<LogEntity>
    suspend fun batchAddLogs(entries: List<LogEntity>)
}
```

### Day 4-5: Engine Port

`engine/DailyTargetEngine.kt`:
```kotlin
object DailyTargetEngine {
    data class DailyResult(
        val required: Double,
        val message: String,
        val status: Status,   // BEHIND, ON_TRACK, AHEAD, NO_DATA
    )

    fun compute(
        project: ProjectEntity,
        totalLogged: Double,
        loggedToday: Double,
        todayStr: String,
    ): DailyResult {
        // Port the 5-step algorithm from computation.ts:
        // 1. Determine planned amount
        // 2. Calculate total required today (with lag/lead)
        // 3. Calculate milestone-driven requirement
        // 4. Apply compensation
        // 5. Final = max of all constraints
    }
}
```

`engine/MilestoneEngine.kt`:
```kotlin
object MilestoneEngine {
    data class EvalResult(
        val milestones: List<MilestoneEntity>,
        val justCompleted: Boolean,
    )

    fun evaluate(
        milestones: List<MilestoneEntity>,
        totalLogged: Double,
        project: ProjectEntity,
    ): EvalResult
}
```

`engine/BadgeEngine.kt`:
```kotlin
object BadgeEngine {
    val ALL_BADGES: List<Badge> = listOf(
        Badge("first_step", "First Step", "Navigation", "#E8F5E9", "#4CAF82", "Log your first session") { it.totalLogs >= 1 },
        Badge("getting_going", "Getting Going", "Feather", "#E3F2FD", "#2196F3", "3-day streak") { it.streak >= 3 },
        // ... all 12 badges
    )

    fun getEarned(stats: BadgeStats): List<Badge>
    fun getNextProgress(stats: BadgeStats): Pair<Badge, Float>?
}
```

`engine/StreakEngine.kt`:
```kotlin
object StreakEngine {
    suspend fun computeStreak(projectId: String, logDao: LogDao, project: ProjectEntity): Int
    // Walk back from today, check each day: logged > 0 OR is rest day
}
```

---

## Week 2: Utilities + Theme Polish

### Day 1-2: Utilities

`util/DateUtils.kt`:
```kotlin
object DateUtils {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun today(): String = LocalDate.now().format(formatter)
    fun formatDisplay(date: String): String  // "Mar 14, 2026"
    fun formatShort(date: String): String    // "Mar 14"
    fun daysFromNow(date: String): Long
    fun daysBetween(a: String, b: String): Long
    fun addDays(date: String, days: Int): String
    fun getDaysInMonth(year: Int, month: Int): List<String>
    fun getWeekDayIndex(date: String): Int   // 0=Sunday
    fun isAfter(a: String, b: String): Boolean
    fun getDateRange(start: String, end: String): List<String>
}
```

`util/HapticUtils.kt`:
```kotlin
object HapticUtils {
    fun light(context: Context)
    fun medium(context: Context)
    fun success(context: Context)
    fun error(context: Context)
    // Uses VibrationEffect API (API 26+)
}
```

`util/NotificationUtils.kt`:
```kotlin
object NotificationUtils {
    fun createChannel(context: Context)
    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int)
    fun cancelAll(context: Context)
    // Uses WorkManager for reliable scheduling
}
```

`util/ExportUtils.kt`:
```kotlin
object ExportUtils {
    suspend fun exportJson(db: MomentumDatabase): String
    suspend fun exportCsv(db: MomentumDatabase): String
    suspend fun importJson(db: MomentumDatabase, json: String)
    fun shareFile(context: Context, content: String, filename: String)
}
```

`util/QuoteRepository.kt`:
```kotlin
@Singleton
class QuoteRepository @Inject constructor() {
    suspend fun getDailyQuote(): Quote
    // Fetch from zenquotes.io with 3s timeout
    // Fallback: deterministic local quote based on day-of-year
}
```

### Day 3-4: Theme Finalization

`ui/theme/Theme.kt` ✅ (done — extend with):
```kotlin
// Spacing tokens
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

// Project colors and icons
object ProjectDefaults {
    val COLORS = listOf("#E88D9B", "#7C6CF7", "#4CAF82", "#F0A050", ...)
    val ICONS = listOf("target", "book", "code", "music", ...)
}
```

`ui/theme/Type.kt`:
```kotlin
val MomentumTypography = Typography(
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelSmall = TextStyle(fontSize = 11.sp),
)
```

### Day 5: Shared Composables

`ui/components/MomentumCard.kt`:
```kotlin
@Composable
fun MomentumCard(modifier: Modifier, content: @Composable ColumnScope.() -> Unit)
// Material 3 Card with consistent elevation/shape/padding
```

`ui/components/ChipRow.kt`:
```kotlin
@Composable
fun ChipRow(chips: List<ChipItem>, selectedId: String?, onSelect: (String?) -> Unit)
// Horizontal scrollable FilterChip row
```

`ui/components/AnimatedProgressBar.kt`:
```kotlin
@Composable
fun AnimatedProgressBar(progress: Float, color: Color, modifier: Modifier)
// Smooth spring-animated horizontal bar
```

`ui/components/BottomSheetModal.kt`:
```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomentumBottomSheet(visible: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit)
// Reusable ModalBottomSheet wrapper
```

`ui/components/EmptyState.kt`:
```kotlin
@Composable
fun EmptyState(title: String, subtitle: String, ctaText: String?, onCta: (() -> Unit)?)
```

---

## Week 3: Goals Screen (Full)

### GoalsViewModel.kt
```kotlin
@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val projectRepo: ProjectRepository,
    private val tagRepo: TagRepository,
    private val quoteRepo: QuoteRepository,
) : ViewModel() {
    val projects: StateFlow<List<ProjectDashboardItem>>
    val tags: StateFlow<List<TagEntity>>
    val selectedTagId: StateFlow<String?>
    val quote: StateFlow<Quote?>
    val isLoading: StateFlow<Boolean>

    fun selectTag(tagId: String?)
    fun archiveProject(id: String)
    fun deleteProject(id: String)
    fun duplicateProject(id: String)
    fun refresh()
}
```

### GoalsScreen.kt
```kotlin
@Composable
fun GoalsScreen(
    onNavigateToGoal: (String) -> Unit,
    onNavigateToNewGoal: () -> Unit,
    onNavigateToSettings: () -> Unit,
)
```

Layout:
- TopAppBar: date (headlineLarge) + settings icon
- Quote text (bodySmall, italic, tertiary)
- Tag filter ChipRow
- LazyColumn of ProjectCard items
- FAB (bottom-right, primary color)
- Pull-to-refresh via Modifier.pullRefresh

### ProjectCard.kt
```kotlin
@Composable
fun ProjectCard(
    item: ProjectDashboardItem,
    onClick: () -> Unit,
    onMenuAction: (Action) -> Unit,
)
```

Layout:
- Row: colored dot + name + menu icon
- AnimatedProgressBar
- Row: "45% complete" + "12 days left" (or "3 days overdue")
- "Achieve 2.5 hours today" nudge text

---

## Week 4: Goal Detail Screen

### GoalDetailViewModel.kt
```kotlin
@HiltViewModel
class GoalDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,  // gets projectId from nav args
    private val projectRepo: ProjectRepository,
    private val logRepo: LogRepository,
    private val milestoneDao: MilestoneDao,
    private val taskDao: TaskDao,
) : ViewModel() {
    val project: StateFlow<ProjectEntity?>
    val todayStats: StateFlow<TodayStats>  // required, logged, remaining
    val recentLogs: StateFlow<List<LogEntity>>
    val milestones: StateFlow<List<MilestoneEntity>>
    val tasks: StateFlow<List<TaskEntity>>
    val badges: StateFlow<BadgeState>  // earned + next
    val timerState: StateFlow<TimerState>
    val showConfetti: StateFlow<Boolean>

    fun logProgress(amount: Double, note: String)
    fun startTimer(mode: TimerMode)
    fun stopTimer()
    fun editLog(id: String, amount: Double, note: String)
    fun deleteLog(id: String)
    fun completeTask(id: String)
}
```

### GoalDetailScreen.kt

Layout (LazyColumn):
1. Header: name + share/edit icons
2. Progress ring (Canvas draw arc)
3. Today card: Required / Logged / Remaining + "Log Progress" button
4. TimerWidget: mode selector + start/stop + elapsed
5. Milestones section: horizontal LazyRow of MilestoneCards
6. Badges section: horizontal LazyRow of badge circles
7. Recent logs (last 5) + "View all" link
8. Tasks for this goal

### SmartLogModal.kt (BottomSheet)
```kotlin
@Composable
fun SmartLogModal(
    visible: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, note: String) -> Unit,
    unit: String,
    projectName: String,
    required: Double,
    logged: Double,
    accentColor: Color,
    prefilledAmount: Double?,
)
```

### TimerWidget.kt
```kotlin
@Composable
fun TimerWidget(
    state: TimerState,
    projectColor: Color,
    onStart: (TimerMode) -> Unit,
    onStop: () -> Unit,
)
```

---

## Week 5: Tasks Screen

### TasksViewModel.kt
```kotlin
@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepo: TaskRepository,
    private val projectRepo: ProjectRepository,
) : ViewModel() {
    val activeTasks: StateFlow<List<TaskWithGoal>>
    val completedTasks: StateFlow<List<TaskWithGoal>>
    val upcomingTasks: StateFlow<List<TaskWithGoal>>
    val goals: StateFlow<List<ProjectEntity>>  // for goal picker

    fun createTask(title: String, dueDate: String?, dueTime: String?, goalId: String?, notes: String?)
    fun updateTask(id: String, updates: Map<String, Any?>)
    fun completeTask(id: String)
    fun uncompleteTask(id: String)
    fun deleteTask(id: String)
}
```

### TasksScreen.kt

Layout:
- TopAppBar: date + settings icon
- Active tasks section (LazyColumn)
- Collapsible: Completed (N) section
- Collapsible: Upcoming section
- Empty state with CTA
- FAB (bottom-right)

### QuickTaskSheet.kt (BottomSheet)
```kotlin
@Composable
fun QuickTaskSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (title, dueDate, dueTime, goalId, notes) -> Unit,
    goals: List<ProjectEntity>,
)
```

Fields: title TextField, date/time/goal chips, notes, Add button

### TaskDetailSheet.kt (BottomSheet)
```kotlin
@Composable
fun TaskDetailSheet(
    task: TaskEntity?,
    goals: List<ProjectEntity>,
    onDismiss: () -> Unit,
    onSave: (id, updates) -> Unit,
    onDelete: (id) -> Unit,
)
```

---

## Week 6: Calendar Screen

### CalendarViewModel.kt
```kotlin
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val projectRepo: ProjectRepository,
    private val logDao: LogDao,
    private val taskRepo: TaskRepository,
) : ViewModel() {
    val year: StateFlow<Int>
    val month: StateFlow<Int>
    val viewMode: StateFlow<ViewMode>  // TASKS or PROJECT
    val selectedProject: StateFlow<ProjectEntity?>
    val dayData: StateFlow<Map<String, DayInfo>>
    val selectedDay: StateFlow<String?>
    val dayDetail: StateFlow<DayDetail?>

    fun prevMonth()
    fun nextMonth()
    fun selectProject(project: ProjectEntity?)
    fun switchToTasksMode()
    fun selectDay(date: String)
    fun logProgress(date: String, amount: Double, note: String)
}
```

### CalendarScreen.kt

Layout:
- Project/Tasks chip row (horizontal scroll)
- Month navigation: < March 2026 >
- Weekday headers: S M T W T F S
- Calendar grid (7-column LazyVerticalGrid or custom Canvas)
- Day cells: colored circles for progress, dots for tasks
- Legend bar

### DayDetailSheet.kt (BottomSheet)
- Stats: Required / Logged / Remaining
- Log entries list
- Completed tasks list
- "Log Progress" button → SmartLogModal

---

## Week 7: Goal CRUD

### NewGoalScreen.kt
Progressive form with sections:
1. Name + icon/color picker (BottomSheet with grid)
2. Unit selection (FilterChips: hours, pages, words, km, custom)
3. Target amount (optional OutlinedTextField)
4. Expandable "More Options":
   - Date range: Material 3 DateRangePicker
   - Planning mode: smart/fixed toggle
   - Tags: chip creation + selection
   - Reminder: toggle + Material 3 TimePicker

### EditGoalScreen.kt
Same as NewGoal but pre-filled + danger zone:
- Duplicate / Archive / Delete buttons

### AddMilestoneScreen.kt
- Name TextField
- Date picker (Material 3 DatePicker)
- Target type chips: By Percentage / By Units
- Numeric input for target
- Create button

---

## Week 8: Timer + Logging

### Timer Implementation
```kotlin
class TimerService : Service() {
    // Foreground service for reliable timer even when app is backgrounded
    // Shows persistent notification with elapsed time
    // Survives process death via saved state
}
```

Or simpler: ViewModel with `System.currentTimeMillis()` diff (no service needed for MVP).

### EditLogModal.kt
- Amount TextField (decimal)
- Note TextField (multiline)
- Save button

### BatchLogModal.kt
- Date range picker
- Same/different amount toggle
- Per-day amount inputs
- Preview total
- Submit button

### LogHistoryScreen.kt
- SectionList grouped by date
- Each entry: amount + unit + note preview
- Edit/delete actions
- Pagination (LazyColumn with loadMore)

---

## Week 9: Settings + Infrastructure

### SettingsScreen.kt
Grouped preferences:
- Appearance: Dark mode switch
- Notifications: permission + default reminder time (TimePicker)
- Data: "Backup & Sync" → BackupSheet
- Version display

### BackupSheet.kt (BottomSheet)
- Export CSV
- Import JSON
- Google Drive sign-in/backup/restore
- Delete all data (with confirmation)

### Google Drive Integration
```kotlin
class GoogleDriveSync @Inject constructor(
    private val context: Context,
    private val db: MomentumDatabase,
) {
    suspend fun signIn(): GoogleSignInAccount
    suspend fun signOut()
    suspend fun backup()   // Export all tables → JSON → upload to Drive
    suspend fun restore()  // Download latest → parse → replace local DB
    fun getSyncStatus(): SyncStatus
}
```

Uses: Google Identity Services + Drive REST API

### Notifications
```kotlin
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // Show notification for daily reminder
    }
}
```

### ConfettiOverlay.kt
```kotlin
@Composable
fun ConfettiOverlay(visible: Boolean, onFinish: () -> Unit) {
    // Canvas with 40 animated particles
    // Random shapes, colors, rotation, fall trajectory
}
```

---

## Week 10: Widget + Polish + Launch

### Home Screen Widget (Glance)
```kotlin
class MomentumWidget : GlanceAppWidget() {
    @Composable
    override fun Content() {
        // Shows: top 3 goals with progress bars
        // "Achieve X hours today" for each
        // Tap → opens goal detail
    }
}
```

### Polish
- ProGuard/R8 rules → minimize APK (~15-20MB)
- Edge-to-edge + system bars handling
- Predictive back gesture support
- Splash screen (Android 12+ SplashScreen API)
- App icon (M-mountain, already designed)
- Smooth page transitions (Material motion)

### Launch
- Play Store listing: screenshots, description, feature graphic
- Firebase Crashlytics for crash reporting
- Internal testing track → open testing → production
- Version 1.0.0

---

## File Count Estimate

| Layer | Files | Lines (est.) |
|-------|-------|-------------|
| Data (entities, DAOs, repos) | 15 | ~1,200 |
| Engine (computation, badges, streaks) | 5 | ~600 |
| UI screens + ViewModels | 20 | ~3,000 |
| UI components (shared) | 15 | ~1,500 |
| Theme + navigation | 5 | ~300 |
| Utilities | 6 | ~500 |
| Sync + widget | 4 | ~400 |
| Config (gradle, manifest, etc.) | 8 | ~200 |
| **Total** | **~78 files** | **~7,700 lines** |

Compare: current React Native app is ~12,000 lines across ~45 source files. Kotlin is more concise due to Room codegen, Compose DSL, and coroutines.
