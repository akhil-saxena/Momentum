# Momentum — UI/UX Polish & Firebase Analytics

**Date:** 2026-03-15
**Status:** Draft
**Scope:** Polish UI/UX, add Firebase Analytics, fix widgets, add new widgets, minor UX improvements.

---

## Overview

Eight layers of work, each as a separate commit:

1. **Firebase Analytics** — Track screen views and ~20 meaningful user events
2. **Haptic Feedback** — Vibration on ~17 meaningful actions
3. **Toast Feedback** — User-facing confirmation messages for actions
4. **Empty/Loading States & Accessibility** — Consistent empty states, loading indicators, content descriptions
5. **Fix Existing Widget** — Debug and fix "Couldn't add widget" error
6. **New Widgets** — Daily Summary, Streak, Quote, Tasks widgets
7. **UI Fixes** — Checkbox position, archived goals, cloud sync time
8. **Spacing & Token Consistency** — Replace hardcoded `dp` values

---

## Layer 1: Firebase Analytics

### Setup

- Add `com.google.gms.google-services` plugin (v4.4.2) to root `build.gradle.kts`
- Apply plugin in `app/build.gradle.kts`
- Add `firebase-bom:33.7.0` + `firebase-analytics` dependency
- Add `app/google-services.json` to `.gitignore`
- **User action required:** Add SHA fingerprint to Firebase project, download `google-services.json` to `app/`

### Analytics Helper

Create `util/Analytics.kt` — a singleton object wrapping `FirebaseAnalytics` with typed methods. All event names are constants inside this object. No raw strings in screens/ViewModels.

### Events (~20)

| Event | Parameters | Trigger Location |
|-------|-----------|-----------------|
| `screen_view` | screen_name | Every screen composable (Goals, Tasks, Calendar, GoalDetail, NewGoal, EditGoal, Settings, LogHistory, AddMilestone) |
| `goal_created` | unit, has_deadline, has_target | NewGoalViewModel.createGoal() |
| `goal_edited` | — | EditGoalViewModel.updateGoal() |
| `goal_archived` | — | EditGoalViewModel.archiveGoal(), GoalsViewModel.archiveProject() |
| `goal_deleted` | — | EditGoalViewModel.deleteGoal(), GoalsViewModel.deleteProject() |
| `progress_logged` | source (manual / timer / widget) | GoalDetailViewModel.logProgress(), QuickLogViewModel.log() |
| `log_edited` | — | LogHistoryViewModel.editLog() |
| `log_deleted` | — | LogHistoryViewModel.deleteLog() |
| `timer_started` | — | GoalDetailViewModel (timer start) |
| `timer_stopped` | duration_seconds | GoalDetailViewModel (timer stop) |
| `task_created` | has_goal, is_recurring | TasksViewModel (task creation) |
| `task_completed` | — | TasksViewModel.completeTask(), GoalDetailViewModel.completeTask() |
| `task_deleted` | — | TasksViewModel (task deletion) |
| `milestone_created` | — | AddMilestoneViewModel.createMilestone() |
| `milestone_achieved` | — | GoalDetailViewModel (milestone status change) |
| `badge_earned` | badge_id | GoalDetailViewModel (badge state change) |
| `backup_exported` | destination (local / drive) | SettingsViewModel |
| `backup_restored` | source (local / drive) | SettingsViewModel |
| `theme_changed` | mode (light / dark / system) | SettingsViewModel |
| `widget_quick_log` | — | QuickLogViewModel.log() |

---

## Layer 2: Haptic Feedback

Uses existing `HapticUtils` patterns: `light` (30ms), `medium` (50ms), `success` (double-pulse), `error` (strong double-pulse).

**Implementation approach:** Haptics triggered from composable layer (ViewModels lack `Context`). Success/error haptics fire in action callbacks after ViewModel confirms completion.

| Action | Pattern | Location |
|--------|---------|----------|
| Log progress submitted | `success` | SmartLogModal onSubmit callback |
| Timer start | `medium` | TimerWidget start button |
| Timer stop | `success` | TimerWidget stop button |
| Goal created | `success` | NewGoalScreen save callback |
| Goal saved (edit) | `success` | EditGoalScreen save callback |
| Goal archived | `medium` | EditGoalScreen / GoalsScreen archive callback |
| Goal deleted | `error` | EditGoalScreen / GoalsScreen delete callback |
| Task created | `success` | QuickTaskSheet submit callback |
| Task completed | `success` | TaskCard / GoalDetailScreen completion callback |
| Task deleted | `error` | TaskDetailSheet delete callback |
| Milestone created | `success` | AddMilestoneScreen save callback |
| Log edited | `light` | EditLogModal save callback |
| Log deleted | `error` | EditLogModal delete callback |
| Backup exported | `success` | SettingsScreen / BackupSheet export callback |
| Backup restored | `success` | SettingsScreen restore callback |
| Calendar day selected | `light` | CalendarGrid day click |
| Chip/tag selection | `light` | GoalsScreen chip tap |

---

## Layer 3: Toast Feedback

Add `Toast.makeText()` confirmations for user actions. All toasts are short-duration. Triggered from the composable layer after ViewModel action completes.

| Action | Toast Message |
|--------|------|
| Goal created | "Goal created" |
| Goal saved (edit) | "Changes saved" |
| Goal archived | "Goal archived" |
| Goal deleted | "Goal deleted" |
| Progress logged | "Logged X units" (with actual amount + unit) |
| Task created | "Task added" |
| Task completed | "Task completed" |
| Task deleted | "Task deleted" |
| Milestone created | "Milestone added" |
| Log edited | "Log updated" |
| Log deleted | "Log deleted" |
| Backup exported (local) | "Backup saved" |
| Backup exported (drive) | Already shows message via `backupMessage` state |
| Backup restored | "Data restored" |
| Theme changed | (no toast — visual change is enough) |

**Undo snackbars** — simple toasts only for all actions except archive/delete, they'll have undo toasts

---

## Layer 4: Empty States, Loading States, Accessibility

### Empty States

Replace bare text with the existing `EmptyState` composable (icon + title + optional subtitle):

| Location | Icon | Title | Subtitle |
|----------|------|-------|----------|
| GoalDetailScreen — logs section | `clock` | "No logs yet" | "Start logging to track progress" |
| GoalDetailScreen — tasks section | `check-circle` | "No tasks yet" | "Add tasks to break down your goal" |
| GoalDetailScreen — milestones section | `flag` | "No milestones" | "Set checkpoints along the way" |
| LogHistoryScreen — empty list | `book-open` | "No logs yet" | — |
| CalendarScreen / DayDetailSheet — no data | `calendar` | "Nothing logged this day" | — |

### Loading States

Add centered `CircularProgressIndicator` while data loads:

| Screen | Condition |
|--------|-----------|
| GoalDetailScreen | Project data is null (initial load) |
| TasksScreen | Task list is null (initial load) |
| CalendarScreen | Month data is null (initial load) |

### Accessibility

| Component | Fix |
|-----------|-----|
| ProgressRing (Canvas) | Add `Modifier.semantics { contentDescription = "$percent% complete" }` |
| GoalDetailScreen top bar icons | Add descriptions: "Edit goal", "Navigate back" |
| TaskCard checkbox icon | "Mark task complete" / "Task completed" |
| CalendarGrid day cells | Descriptive labels: "March 15, 2 logs" |
| ConfettiOverlay Canvas | `semantics { contentDescription = "Celebration animation" }` |
| TimerWidget start/stop buttons | "Start timer" / "Stop timer" |

---

## Layer 5: Fix Existing Widget

The existing `MomentumWidget` shows "Couldn't add widget" when trying to place it.

### Likely causes to investigate and fix:

1. **Missing `android:exported` attribute** — The receiver has `android:exported="true"` (OK), but double-check.
2. **Database migration crash** — Widget uses `fallbackToDestructiveMigration()` but if the DB doesn't exist yet (fresh install), this can crash. Add try/catch around `loadWidgetData`.
3. **Missing `previewImage`** — Widget info XML has no `android:previewImage`, which can cause issues on some launchers. Add a preview image.
4. **`initialLayout` issues** — The `widget_loading.xml` uses a bare `TextView` with no background. Add a proper background.
5. **Glance version compatibility** — Verify Glance 1.1.1 works correctly on target devices.
6. **Theme issues** — `GlanceTheme.colors` may not resolve correctly without wrapping in `GlanceTheme { }`.

### Fix plan:
- Wrap `WidgetContent` in `GlanceTheme { }` in `provideContent`
- Add error handling around `loadWidgetData` with fallback empty state
- Improve `widget_loading.xml` with background and proper styling
- Add `android:previewImage` to widget info XML
- Add `android:widgetFeatures="reconfigurable"` for API 31+ compatibility
- Test widget placement

---

## Layer 6: New Widgets

Four new Glance widgets, each in its own file under `widget/`. Each needs:
- Widget class extending `GlanceAppWidget`
- Receiver class extending `GlanceAppWidgetReceiver`
- Widget info XML in `res/xml/`
- Registration in `AndroidManifest.xml`

### 6a: Daily Summary Widget (`DailySummaryWidget`)
- **Size:** 4x1 (250dp x 60dp)
- **Content:** "Today: X/Y units across N goals · M tasks due"
- **Data:** Sum of `finalRequired` across active goals, count of tasks due today
- **Tap:** Opens app to Goals tab

### 6b: Streak Widget (`StreakWidget`)
- **Size:** 2x1 (120dp x 60dp)
- **Content:** Large streak number + "day streak" label + goal name
- **Data:** Highest active streak from `StreakEngine` across all goals
- **Tap:** Opens app to that goal's detail

### 6c: Quote Widget (`QuoteWidget`)
- **Size:** 4x1 (250dp x 60dp)
- **Content:** Daily motivational quote + author
- **Data:** Uses `QuoteRepository.getDailyQuote()` (deterministic local fallback)
- **Tap:** Opens app

### 6d: Tasks Widget (`TasksWidget`)
- **Size:** 4x2 (250dp x 110dp)
- **Content:** Up to 5 tasks due today with checkboxes
- **Data:** Queries `TaskDao` for today's incomplete tasks
- **Tap on task:** Marks complete (via action callback)
- **Tap on header:** Opens Tasks tab

---

## Layer 7: UI Fixes

### 7a: Move TaskCard checkbox to right side

Currently: `[checkbox] [title + metadata]`
Change to: `[title + metadata] [checkbox]`

In `TaskCard.kt`, swap the order of the checkbox `Box` and the content `Column` within the `Row`. The checkbox area moves to the end. Adjust padding: `start = Spacing.lg` on the content, `end = Spacing.md` on the checkbox.

### 7b: Show archived goals in GoalsScreen

Mirror the pattern from `TasksScreen`: add a persistent sticky footer button at the bottom.

**Implementation:**
1. Add `archivedProjects` flow in `GoalsViewModel` (query `projectDao.getAllProjects().filter { it.archived == 1 }`)
2. Add `showArchived` state toggle in `GoalsScreen`
3. Add sticky `TextButton` at bottom: `"Archived (N)"` / `"Hide archived (N)"`
4. When expanded, show archived goal cards (dimmed) in the LazyColumn with swipe-to-restore and swipe-to-delete
5. Archived cards show as dimmed `ProjectCard` with no log button

### 7c: Cloud sync time setting

Add a configurable sync time for the periodic Google Drive backup.

**Implementation:**
1. Add `syncHour` / `syncMinute` state in `SettingsViewModel` (persisted via `SettingsDao` as `"sync_hour"` / `"sync_minute"`, default 2:00 AM)
2. In `SettingsScreen`, the Cloud Sync menu item currently shows email — append sync time: `"email@gmail.com · Syncs at 2:00 AM"`
3. In `DriveBackupSheet`, add a time picker row: "Auto-sync time" with hour/minute selector
4. When sync time changes, reschedule the `BackupWorker` periodic work with an initial delay calculated to hit the target time
5. Update `MomentumApp.scheduleDailyBackup()` to read the configured time from settings

---

## Layer 8: Spacing & Token Consistency

| File | Current | Fix |
|------|---------|-----|
| SettingsScreen row padding | Hardcoded `14.dp` | `Spacing.md` (16.dp) |
| Any stray hardcoded paddings found | Raw `dp` values | Map to nearest `Spacing.*` or `Radius.*` token |

Minor pass — caught opportunistically while touching files for other layers.

---

## Implementation Order

Layers should be implemented in this order due to dependencies:

1. **Layer 5** (fix widget) — must work before adding new widgets
2. **Layer 6** (new widgets) — depends on working widget infrastructure
3. **Layer 1** (analytics) — independent, foundational
4. **Layer 7** (UI fixes) — independent
5. **Layer 2** (haptics) — touches same files as Layer 3/4, do first
6. **Layer 3** (toasts) — touches same callbacks as haptics
7. **Layer 4** (empty/loading/a11y) — independent
8. **Layer 8** (spacing) — final cleanup pass

---

## Files Modified (estimated)

| Layer | New Files | Modified Files |
|-------|-----------|----------------|
| Analytics setup | `util/Analytics.kt` | `build.gradle.kts` (x2), `.gitignore` |
| Analytics events | — | ~12 ViewModels + ~9 Screens |
| Haptic feedback | — | ~10 Screens |
| Toast feedback | — | ~10 Screens (same files as haptics) |
| Empty/loading/a11y | — | ~6 Screens + ~4 Components |
| Fix widget | — | `MomentumWidget.kt`, `widget_loading.xml`, `momentum_widget_info.xml` |
| New widgets | 4 widget .kt files, 4 XML configs | `AndroidManifest.xml`, `strings.xml` |
| UI fixes | — | `TaskCard.kt`, `GoalsScreen.kt`, `GoalsViewModel.kt`, `SettingsScreen.kt`, `SettingsViewModel.kt`, `DriveBackupSheet.kt`, `MomentumApp.kt` |
| Spacing | — | `SettingsScreen.kt` + others |

---

## Out of Scope

- No new screens or navigation routes (archived goals use inline expansion, not a new screen)
- No database schema changes (sync time stored in existing `settings` key-value table)
- No dependency upgrades beyond Firebase
- No refactoring of existing architecture
- No changes to business logic (engines, repositories)

