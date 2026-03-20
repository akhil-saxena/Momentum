# Polish & Analytics Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Polish UI/UX (haptics, toasts, empty states, accessibility, widgets) and add Firebase Analytics for Play Store release.

**Architecture:** Eight independent layers implemented as separate commits. Widget fix first, then new widgets, analytics, UI fixes, and finally feedback/polish layers. Each layer touches a distinct set of concerns to minimize merge conflicts.

**Tech Stack:** Kotlin, Jetpack Compose, Glance (widgets), Firebase Analytics, Hilt, Room

**Spec:** `docs/superpowers/specs/2026-03-15-polish-analytics-design.md`

---

## Chunk 1: Fix Widget + New Widgets

### Task 1: Fix existing MomentumWidget

**Files:**
- Modify: `app/src/main/java/com/momentum/app/widget/MomentumWidget.kt`
- Modify: `app/src/main/res/xml/momentum_widget_info.xml`
- Modify: `app/src/main/res/layout/widget_loading.xml`

- [ ] **Step 1: Wrap WidgetContent in GlanceTheme**

In `MomentumWidget.kt`, change `provideContent` block:

```kotlin
provideContent {
    GlanceTheme {
        WidgetContent(data, updatedAt)
    }
}
```

- [ ] **Step 2: Add error handling around loadWidgetData**

Wrap the DB access in try/catch so the widget doesn't crash on first install:

```kotlin
private suspend fun loadWidgetData(context: Context): List<WidgetGoal> {
    return try {
        val db = Room.databaseBuilder(context, MomentumDatabase::class.java, "momentum.db")
            .addMigrations(*MomentumDatabase.ALL_MIGRATIONS)
            .fallbackToDestructiveMigration()
            .build()
        // ... existing query logic ...
    } catch (_: Exception) {
        emptyList()
    }
}
```

Note: Need to expose `ALL_MIGRATIONS` array from `MomentumDatabase` if not already exposed, so the widget uses the same migrations instead of just `fallbackToDestructiveMigration()`.

- [ ] **Step 3: Improve widget_loading.xml**

Replace bare `TextView` with styled layout:

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:gravity="center"
    android:padding="12dp"
    android:background="?android:attr/colorBackground">
    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Loading Momentum…"
        android:textSize="14sp"
        android:textColor="?android:attr/textColorSecondary" />
</LinearLayout>
```

- [ ] **Step 4: Add previewImage and widgetFeatures to widget info XML**

In `momentum_widget_info.xml`, add:
```xml
android:previewLayout="@layout/widget_loading"
```

- [ ] **Step 5: Verify build compiles**

Run: `./gradlew assembleDebug`

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/momentum/app/widget/MomentumWidget.kt \
       app/src/main/res/xml/momentum_widget_info.xml \
       app/src/main/res/layout/widget_loading.xml \
       app/src/main/java/com/momentum/app/data/db/MomentumDatabase.kt
git commit -m "fix: widget crash on placement - add GlanceTheme, error handling, migrations"
```

---

### Task 2: Create DailySummaryWidget

**Files:**
- Create: `app/src/main/java/com/momentum/app/widget/DailySummaryWidget.kt`
- Create: `app/src/main/res/xml/daily_summary_widget_info.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/res/values/strings.xml`

- [ ] **Step 1: Create widget info XML**

Create `app/src/main/res/xml/daily_summary_widget_info.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:minWidth="250dp"
    android:minHeight="60dp"
    android:targetCellWidth="4"
    android:targetCellHeight="1"
    android:resizeMode="horizontal|vertical"
    android:widgetCategory="home_screen"
    android:updatePeriodMillis="3600000"
    android:initialLayout="@layout/widget_loading"
    android:previewLayout="@layout/widget_loading"
    android:description="@string/widget_daily_summary_description" />
```

- [ ] **Step 2: Add string resource**

In `strings.xml`, add:
```xml
<string name="widget_daily_summary_description">Today\'s goal targets and tasks at a glance</string>
```

- [ ] **Step 3: Create DailySummaryWidget.kt**

```kotlin
package com.momentum.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.room.Room
import com.momentum.app.MainActivity
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DailySummaryWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadData(context) }
        provideContent {
            GlanceTheme {
                DailySummaryContent(data)
            }
        }
    }

    private suspend fun loadData(context: Context): DailySummaryData {
        return try {
            val db = Room.databaseBuilder(context, MomentumDatabase::class.java, "momentum.db")
                .fallbackToDestructiveMigration()
                .build()
            val today = DateUtils.today()
            val projects = db.projectDao().getAllProjects().filter { it.archived == 0 }

            var totalRequired = 0.0
            var totalLogged = 0.0
            projects.forEach { project ->
                val logged = db.logDao().getTotalLogged(project.id)
                val loggedToday = db.logDao().getLoggedForDate(project.id, today)
                val milestones = db.milestoneDao().getForProject(project.id)
                val daily = DailyTargetEngine.compute(project, logged, loggedToday, milestones, todayStr = today)
                totalRequired += daily.finalRequired
                totalLogged += loggedToday
            }

            val tasksDue = db.taskDao().getTasksDueOn(today).filter { it.completedAt == null }.size

            DailySummaryData(
                goalCount = projects.size,
                totalRequired = totalRequired,
                totalLogged = totalLogged,
                tasksDue = tasksDue,
            )
        } catch (_: Exception) {
            DailySummaryData(0, 0.0, 0.0, 0)
        }
    }
}

private data class DailySummaryData(
    val goalCount: Int,
    val totalRequired: Double,
    val totalLogged: Double,
    val tasksDue: Int,
)

@Composable
private fun DailySummaryContent(data: DailySummaryData) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(12.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Column {
            Text(
                text = "Today",
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GlanceTheme.colors.onSurface),
            )
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = "%.1f logged · %.1f remaining across %d goals".format(
                    data.totalLogged, (data.totalRequired - data.totalLogged).coerceAtLeast(0.0), data.goalCount
                ),
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )
            if (data.tasksDue > 0) {
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = "${data.tasksDue} task${if (data.tasksDue != 1) "s" else ""} due today",
                    style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
                )
            }
        }
    }
}

class DailySummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = DailySummaryWidget()
}
```

- [ ] **Step 4: Register in AndroidManifest.xml**

Add before `</application>`:
```xml
<receiver android:name=".widget.DailySummaryWidgetReceiver" android:exported="true">
    <intent-filter>
        <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
    </intent-filter>
    <meta-data android:name="android.appwidget.provider" android:resource="@xml/daily_summary_widget_info" />
</receiver>
```

- [ ] **Step 5: Verify build**

Run: `./gradlew assembleDebug`

- [ ] **Step 6: Commit**

```bash
git commit -m "feat: add Daily Summary home screen widget"
```

---

### Task 3: Create StreakWidget

**Files:**
- Create: `app/src/main/java/com/momentum/app/widget/StreakWidget.kt`
- Create: `app/src/main/res/xml/streak_widget_info.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/res/values/strings.xml`

- [ ] **Step 1: Create widget info XML** (`app/src/main/res/xml/streak_widget_info.xml`)

Size: 2x1 (120dp x 60dp). Same pattern as daily_summary_widget_info but `targetCellWidth="2"`.

- [ ] **Step 2: Add string resource**

```xml
<string name="widget_streak_description">Your current best streak</string>
```

- [ ] **Step 3: Create StreakWidget.kt**

Shows the highest active streak across all goals. Displays large number + "day streak" + goal name. Taps open `MainActivity` with `goal_id` extra. Uses `StreakEngine.computeStreak()` for each active project, picks the highest.

- [ ] **Step 4: Register in AndroidManifest.xml**

Same pattern as DailySummaryWidget.

- [ ] **Step 5: Verify build + Commit**

```bash
git commit -m "feat: add Streak home screen widget"
```

---

### Task 4: Create QuoteWidget

**Files:**
- Create: `app/src/main/java/com/momentum/app/widget/QuoteWidget.kt`
- Create: `app/src/main/res/xml/quote_widget_info.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/res/values/strings.xml`

- [ ] **Step 1: Create widget info XML**

Size: 4x1 (250dp x 60dp).

- [ ] **Step 2: Create QuoteWidget.kt**

Uses `QuoteRepository().getDailyQuote()` (instantiate directly — widget runs in separate process without Hilt). Displays quote text + author. Tap opens `MainActivity`.

Note: `QuoteRepository` has no dependencies (uses `@Inject constructor()`) so it can be instantiated directly.

- [ ] **Step 3: Register in manifest + string resource + Commit**

```bash
git commit -m "feat: add motivational Quote home screen widget"
```

---

### Task 5: Create TasksWidget

**Files:**
- Create: `app/src/main/java/com/momentum/app/widget/TasksWidget.kt`
- Create: `app/src/main/res/xml/tasks_widget_info.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/res/values/strings.xml`

- [ ] **Step 1: Create widget info XML**

Size: 4x2 (250dp x 110dp).

- [ ] **Step 2: Create TasksWidget.kt**

Shows up to 5 incomplete tasks due today. Each row shows task title. Header "Tasks Due Today" taps to open Tasks tab. Uses `TaskDao.getTasksDueOn(today)`.

- [ ] **Step 3: Register in manifest + string + Commit**

```bash
git commit -m "feat: add Tasks home screen widget"
```

---

## Chunk 2: Firebase Analytics

### Task 6: Firebase setup

**Files:**
- Modify: `build.gradle.kts` (root)
- Modify: `app/build.gradle.kts`
- Modify: `.gitignore`

- [ ] **Step 1: Add google-services plugin to root build.gradle.kts**

Add to plugins block:
```kotlin
id("com.google.gms.google-services") version "4.4.2" apply false
```

- [ ] **Step 2: Apply plugin in app/build.gradle.kts**

Add to plugins block:
```kotlin
id("com.google.gms.google-services")
```

- [ ] **Step 3: Add Firebase dependencies in app/build.gradle.kts**

Add to dependencies:
```kotlin
// Firebase Analytics
implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
implementation("com.google.firebase:firebase-analytics")
```

- [ ] **Step 4: Add google-services.json to .gitignore**

Append: `app/google-services.json`

- [ ] **Step 5: Commit**

```bash
git commit -m "build: add Firebase Analytics dependencies and google-services plugin"
```

---

### Task 7: Create Analytics helper

**Files:**
- Create: `app/src/main/java/com/momentum/app/util/Analytics.kt`

- [ ] **Step 1: Create Analytics.kt**

Singleton object wrapping `FirebaseAnalytics` with typed methods for all ~20 events from the spec. Each event is a dedicated function — no raw strings in calling code.

Key methods: `screenView(name)`, `goalCreated(unit, hasDeadline, hasTarget)`, `goalEdited()`, `goalArchived()`, `goalDeleted()`, `progressLogged(source)`, `logEdited()`, `logDeleted()`, `timerStarted()`, `timerStopped(durationSeconds)`, `taskCreated(hasGoal, isRecurring)`, `taskCompleted()`, `taskDeleted()`, `milestoneCreated()`, `milestoneAchieved()`, `badgeEarned(badgeId)`, `backupExported(destination)`, `backupRestored(source)`, `themeChanged(mode)`, `widgetQuickLog()`

Use lazy initialization: `private val fa by lazy { Firebase.analytics }` so it doesn't crash if `google-services.json` is missing during development.

- [ ] **Step 2: Commit**

```bash
git commit -m "feat: add Analytics helper with typed event methods"
```

---

### Task 8: Add analytics events to ViewModels and Screens

**Files:**
- Modify: All screen composables (add `screenView` in `LaunchedEffect`)
- Modify: `GoalDetailViewModel.kt`, `GoalsViewModel.kt`, `NewGoalViewModel.kt`, `EditGoalViewModel.kt`, `AddMilestoneViewModel.kt`, `TasksViewModel.kt`, `LogHistoryViewModel.kt`, `SettingsViewModel.kt`, `QuickLogViewModel.kt`

- [ ] **Step 1: Add screen_view events**

In each screen composable, add at top of function body:
```kotlin
LaunchedEffect(Unit) { Analytics.screenView("GoalDetail") }
```

Screens: GoalsScreen, TasksScreen, CalendarScreen, GoalDetailScreen, NewGoalScreen, EditGoalScreen, SettingsScreen, LogHistoryScreen, AddMilestoneScreen.

- [ ] **Step 2: Add action events to ViewModels**

Add `Analytics.xxx()` calls inside ViewModel functions, after the action succeeds. For example in `GoalDetailViewModel.logProgress()`:
```kotlin
Analytics.progressLogged("manual")
```

Add all ~20 events per the spec table.

- [ ] **Step 3: Add widget analytics**

In `QuickLogViewModel.log()`, add `Analytics.widgetQuickLog()`.

- [ ] **Step 4: Verify build**

Run: `./gradlew assembleDebug`

- [ ] **Step 5: Commit**

```bash
git commit -m "feat: add analytics events to all screens and ViewModels"
```

---

## Chunk 3: UI Fixes

### Task 9: Move TaskCard checkbox to right

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/components/TaskCard.kt`

- [ ] **Step 1: Swap Row children order**

In `TaskCard.kt`, inside the `Row`, move the checkbox `Box` (lines 93-131) to AFTER the content `Column` (lines 134-199). Adjust padding: remove `end = Spacing.lg` from Row, add `start = Spacing.lg` to content Column, keep `Spacing.md` on checkbox.

The Row becomes:
```kotlin
Row(
    modifier = Modifier
        .fillMaxWidth()
        .padding(start = Spacing.lg, top = Spacing.xs, bottom = Spacing.xs),
    verticalAlignment = Alignment.CenterVertically,
) {
    // Content area first
    Column(modifier = Modifier.weight(1f).clickable(onClick = onClick)) {
        // ... title + metadata (existing code)
    }
    // Checkbox at right
    Box(
        modifier = Modifier.clickable(onClick = onToggle).padding(Spacing.md).size(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        // ... checkbox circle (existing code)
    }
}
```

- [ ] **Step 2: Verify build + Commit**

```bash
git commit -m "fix: move task checkbox to right side of card"
```

---

### Task 10: Add archived goals to GoalsScreen

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/GoalsViewModel.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/GoalsScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/data/repository/ProjectRepository.kt`

- [ ] **Step 1: Add getArchivedProjects() to ProjectRepository**

```kotlin
suspend fun getArchivedProjects(): List<ProjectEntity> =
    projectDao.getAllProjects().filter { it.archived == 1 }
```

- [ ] **Step 2: Add archived state to GoalsViewModel**

Add state:
```kotlin
private val _archivedProjects = MutableStateFlow<List<ProjectEntity>>(emptyList())
val archivedProjects: StateFlow<List<ProjectEntity>> = _archivedProjects.asStateFlow()
```

In `refresh()`, add:
```kotlin
_archivedProjects.value = projectRepo.getArchivedProjects()
```

- [ ] **Step 3: Add archived section to GoalsScreen**

Mirror the `TasksScreen` pattern:
1. Collect `archivedProjects` from ViewModel
2. Add `showArchived` state
3. After the main `LazyColumn`, add a sticky `TextButton` footer: `"Archived (N)"` / `"Hide archived (N)"`
4. When expanded, show archived projects in the LazyColumn as dimmed cards with swipe-to-restore (calls `unarchiveProject`) and swipe-to-delete (calls `deleteProject`)

- [ ] **Step 4: Verify build + Commit**

```bash
git commit -m "feat: show archived goals with sticky footer toggle"
```

---

### Task 11: Add cloud sync time setting

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/SettingsViewModel.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/SettingsScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/DriveBackupSheet.kt`
- Modify: `app/src/main/java/com/momentum/app/MomentumApp.kt`

- [ ] **Step 1: Add sync time state to SettingsViewModel**

Add `_syncHour` / `_syncMinute` StateFlows (default 2:00 AM). Load from `SettingsDao` in `init`. Add `setSyncTime(hour, minute)` that persists and reschedules the backup worker.

```kotlin
private val _syncHour = MutableStateFlow(2)
val syncHour: StateFlow<Int> = _syncHour.asStateFlow()
private val _syncMinute = MutableStateFlow(0)
val syncMinute: StateFlow<Int> = _syncMinute.asStateFlow()

fun setSyncTime(hour: Int, minute: Int) {
    _syncHour.value = hour
    _syncMinute.value = minute
    viewModelScope.launch {
        settingsDao.set(SettingsEntity("sync_hour", hour.toString()))
        settingsDao.set(SettingsEntity("sync_minute", minute.toString()))
        rescheduleBackupWorker(hour, minute)
    }
}
```

- [ ] **Step 2: Add rescheduleBackupWorker()**

Calculate initial delay from now to next occurrence of the target time, then enqueue with `ExistingPeriodicWorkPolicy.UPDATE`:

```kotlin
private fun rescheduleBackupWorker(hour: Int, minute: Int) {
    val now = java.time.LocalDateTime.now()
    var target = now.toLocalDate().atTime(hour, minute)
    if (target.isBefore(now)) target = target.plusDays(1)
    val delayMinutes = java.time.Duration.between(now, target).toMinutes()

    val request = PeriodicWorkRequestBuilder<BackupWorker>(24, TimeUnit.HOURS)
        .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "daily_backup", ExistingPeriodicWorkPolicy.UPDATE, request,
    )
}
```

- [ ] **Step 3: Update SettingsScreen cloud sync menu item**

The existing Cloud Sync row currently shows the email. Append the sync time:
```kotlin
val syncTimeText = if (driveEmail != null) {
    val h = syncHour; val m = syncMinute
    val h12 = if (h % 12 == 0) 12 else h % 12
    val amPm = if (h < 12) "AM" else "PM"
    "$driveEmail · Syncs at %d:%02d %s".format(h12, m, amPm)
} else "Not connected"
```

- [ ] **Step 4: Add time picker to DriveBackupSheet**

After the "Backup Now" button, add a row with "Auto-sync time" label and a `TimePicker` trigger:
```kotlin
var showSyncTimePicker by remember { mutableStateOf(false) }
Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
) {
    Text("Auto-sync time", style = MaterialTheme.typography.bodyMedium)
    TextButton(onClick = { showSyncTimePicker = true }) {
        Text(formatTime(syncHour, syncMinute))
    }
}
```

Add `syncHour`, `syncMinute`, `onSyncTimeChanged` parameters to `DriveBackupSheet`.

- [ ] **Step 5: Update MomentumApp.scheduleDailyBackup()**

Read sync time from settings before scheduling:
```kotlin
private fun scheduleDailyBackup() {
    val db = Room.databaseBuilder(this, MomentumDatabase::class.java, "momentum.db")
        .fallbackToDestructiveMigration().build()
    // Read sync time (default 2:00 AM)
    // ... schedule with initial delay targeting that time
}
```

Actually, simpler: keep the default 24h periodic schedule in MomentumApp (it runs roughly daily), and let the SettingsViewModel's `setSyncTime()` reschedule with `UPDATE` policy when the user changes the time. This avoids blocking `Application.onCreate`.

- [ ] **Step 6: Verify build + Commit**

```bash
git commit -m "feat: add configurable cloud sync time with display in settings"
```

---

## Chunk 4: Feedback & Polish

### Task 12: Add haptic feedback

**Files:**
- Modify: ~10 screen composables (see spec Layer 2 table)

- [ ] **Step 1: Add haptics to goal screens**

In composable callbacks (not ViewModels), add `HapticUtils.xxx(context)`:
- `SmartLogModal` onSubmit → `success`
- `TimerWidget` start → `medium`, stop → `success`
- `NewGoalScreen` save → `success`
- `EditGoalScreen` save → `success`, archive → `medium`, delete → `error`
- `GoalsScreen` archive → `medium`, delete → `error`
- `AddMilestoneScreen` save → `success`

- [ ] **Step 2: Add haptics to task screens**

- `QuickTaskSheet` submit → `success`
- `TaskCard` toggle complete → `success`
- `TaskDetailSheet` delete → `error`

- [ ] **Step 3: Add haptics to other screens**

- `EditLogModal` save → `light`, delete → `error`
- `CalendarGrid` day click → `light`
- `GoalsScreen` chip tap → `light`
- `SettingsScreen` backup export → `success`, restore → `success`

- [ ] **Step 4: Verify build + Commit**

```bash
git commit -m "feat: add haptic feedback to meaningful interactions"
```

---

### Task 13: Add toast and snackbar feedback

**Files:**
- Modify: Same screen composables as haptics

- [ ] **Step 1: Add simple toasts for create/save actions**

Use `Toast.makeText(context, message, Toast.LENGTH_SHORT).show()` in composable callbacks:

- Goal created → "Goal created"
- Goal saved → "Changes saved"
- Progress logged → "Logged X units" (use actual amount + unit from ViewModel result)
- Task created → "Task added"
- Task completed → "Task completed"
- Milestone created → "Milestone added"
- Log edited → "Log updated"
- Backup exported → "Backup saved"
- Backup restored → "Data restored"

- [ ] **Step 2: Add undo snackbars for archive/delete actions**

For archive and delete actions, use `SnackbarHost` + `SnackbarResult`:

```kotlin
val snackbarHostState = remember { SnackbarHostState() }
// In Scaffold: snackbarHost = { SnackbarHost(snackbarHostState) }

// On delete:
scope.launch {
    val result = snackbarHostState.showSnackbar(
        message = "Goal deleted",
        actionLabel = "Undo",
        duration = SnackbarDuration.Short,
    )
    if (result == SnackbarResult.ActionPerformed) {
        // Undo the action
    }
}
```

Actions with undo: goal archived, goal deleted, task deleted, log deleted.

Note: Implementing true undo requires either soft-delete or caching the deleted entity. For simplicity, archive actions can undo by calling `unarchive`. For hard deletes, if undo is complex, use a confirmation dialog instead of snackbar undo. Evaluate per-action.

- [ ] **Step 3: Verify build + Commit**

```bash
git commit -m "feat: add toast confirmations and undo snackbars for actions"
```

---

### Task 14: Improve empty states

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/logs/LogHistoryScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/calendar/DayDetailSheet.kt`

- [ ] **Step 1: Replace bare empty text in GoalDetailScreen**

Find "No logs yet", "No tasks yet", "No milestones" text and replace with `EmptyState()` composable:

```kotlin
EmptyState(
    title = "No logs yet",
    subtitle = "Start logging to track progress",
    icon = FeatherIcon.resolve("clock"),
)
```

Same for tasks (icon: "check-circle") and milestones (icon: "flag").

- [ ] **Step 2: Improve LogHistoryScreen empty state**

Replace minimal empty message with `EmptyState(title = "No logs yet", icon = FeatherIcon.resolve("book-open"))`.

- [ ] **Step 3: Improve DayDetailSheet empty state**

Add `EmptyState(title = "Nothing logged this day", icon = FeatherIcon.resolve("calendar"))` when no logs/tasks exist for the selected day.

- [ ] **Step 4: Commit**

```bash
git commit -m "fix: replace bare empty text with EmptyState component"
```

---

### Task 15: Add loading states

**Files:**
- Modify: `GoalDetailScreen.kt`, `TasksScreen.kt`, `CalendarScreen.kt`

- [ ] **Step 1: Add loading indicator to GoalDetailScreen**

When `project` state is null (initial load), show centered `CircularProgressIndicator()` instead of the content.

- [ ] **Step 2: Add loading indicator to TasksScreen**

When `tasks` is null (change initial value from `emptyList()` to `null` in ViewModel, use `List<TaskWithGoal>?`), show loading.

Actually — simpler approach: add an `isLoading` StateFlow to the ViewModels that need it (GoalDetailViewModel already loads everything in `loadAll()`). Set `_isLoading = true` at start, `false` at end. Show `CircularProgressIndicator` when true.

- [ ] **Step 3: Commit**

```bash
git commit -m "fix: add loading indicators while data loads"
```

---

### Task 16: Add accessibility content descriptions

**Files:**
- Modify: `ProgressRing.kt`, `GoalDetailScreen.kt`, `TaskCard.kt`, `CalendarGrid.kt`, `ConfettiOverlay.kt`, `TimerWidget.kt`

- [ ] **Step 1: Add semantics to ProgressRing**

```kotlin
Canvas(
    modifier = modifier.size(size).semantics {
        contentDescription = "${(progress * 100).toInt()}% complete"
    },
) { ... }
```

- [ ] **Step 2: Add content descriptions to icon buttons**

In `GoalDetailScreen` top bar: back button → "Navigate back", edit button → "Edit goal".
In `TaskCard` checkbox: "Mark task complete" / "Task completed".
In `TimerWidget`: "Start timer" / "Stop timer".

- [ ] **Step 3: Add semantics to CalendarGrid day cells**

```kotlin
Modifier.semantics { contentDescription = "$dayLabel, $logCount logs" }
```

- [ ] **Step 4: Add semantics to ConfettiOverlay**

```kotlin
Canvas(modifier = modifier.semantics { contentDescription = "Celebration animation" }) { ... }
```

- [ ] **Step 5: Commit**

```bash
git commit -m "fix: add accessibility content descriptions to UI components"
```

---

### Task 17: Fix spacing tokens

**Files:**
- Modify: `SettingsScreen.kt` + any others found

- [ ] **Step 1: Replace hardcoded dp values**

In `SettingsScreen.kt`, find hardcoded `14.dp` and replace with `Spacing.md` (16.dp).

Scan other modified files for stray hardcoded `dp` values and replace with nearest `Spacing.*` or `Radius.*` token.

- [ ] **Step 2: Commit**

```bash
git commit -m "fix: replace hardcoded dp values with design tokens"
```

---

## Execution Notes

- **google-services.json:** User must add their own file to `app/` after adding SHA fingerprint to Firebase project. Build will fail without it — `Analytics.kt` uses lazy init to gracefully handle missing config during development.
- **Widget testing:** Widgets must be tested on a real device or emulator — Glance widgets don't render in Compose previews.
- **TaskDao.getTasksDueOn():** Verify this query exists. If not, add it: `@Query("SELECT * FROM tasks WHERE dueDate = :date") suspend fun getTasksDueOn(date: String): List<TaskEntity>`
