# Architecture

Momentum follows **MVVM (Model-View-ViewModel)** with a clean layered architecture.
The key design decision is an **engine layer** of pure Kotlin business logic with zero
Android dependencies, making the core algorithms trivially unit-testable.

## Layer Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                        UI Layer                                 │
│  Jetpack Compose screens + reusable components                  │
│  Material 3 · Glance widget · Navigation Compose                │
└──────────────────────────┬──────────────────────────────────────┘
                           │ StateFlow
┌──────────────────────────▼──────────────────────────────────────┐
│                     ViewModel Layer                              │
│  Screen-scoped ViewModels (Hilt-injected)                       │
│  Owns UI state, dispatches actions to repositories              │
└──────────┬──────────────────────────────────┬───────────────────┘
           │                                  │
┌──────────▼──────────┐          ┌────────────▼────────────────┐
│   Repository Layer  │          │       Engine Layer           │
│  Aggregates DAOs,   │─────────▶│  Pure Kotlin, no Android    │
│  computes dashboard │          │  DailyTarget · Streak        │
│  items              │          │  Badge · Milestone           │
└──────────┬──────────┘          └─────────────────────────────┘
           │
┌──────────▼──────────────────────────────────────────────────────┐
│                      Data Layer                                  │
│  Room Database (SQLite) · 8 entities · 7 DAOs                   │
│  Migrations · kotlinx-serialization for backup                  │
└─────────────────────────────────────────────────────────────────┘
```

## Layers in Detail

### UI Layer (`ui/`)

| Directory | Purpose |
|-----------|---------|
| `screens/goals/` | Goal list, detail, create, edit, milestones, progress ring, timer |
| `screens/tasks/` | Task list, quick-create sheet, detail sheet |
| `screens/today/` | Home tab: week row and one list merging the day's tasks and goals |
| `screens/calendar/` | Monthly calendar grid, day detail sheet |
| `screens/logs/` | Log history, edit/delete modal |
| `screens/settings/` | Settings, backup/restore, Google Drive sync, privacy, terms |
| `components/` | Reusable composables: cards, buttons, top bars, bottom bar, icon badge, sheets, charts |
| `theme/` | Color scheme and hues (`Theme.kt`), type scale (`Type.kt`), shapes (`Style.kt`), shadow and borders (`Surfaces.kt`), icon lookup (`AppIcons.kt`), size tokens (`Tokens.kt`) |

**Navigation** is handled by a single `NavHost` in `ui/MomentumApp.kt` with a swipeable
`HorizontalPager` for the seven home pages (Today, Tasks, Habits, Goals, Notes, Journal,
Calendar) and a floating dock (`ui/components/Dock.kt`). The dock has two rows: four items
either side of the add button are always in view, and five more follow the finger up from
under its handle. Search and Settings are dock items too, but open over the pages rather
than being pages. The add button opens an arc of things to create. The order of the dock is
the user's (`dock_order` in settings, arranged on the dock itself from Settings), and the
pager follows it; widgets still ask for a page by its old tab number, which `LegacyTabs`
maps. Detail screens are pushed onto the nav stack as separate composable destinations.

**Design system.** Screens are built from the shared pieces in `components/` and the
tokens in `theme/`, not from raw Material widgets: `MomentumCard` (the one card),
`IconBadge` and `TagPill` (what kind of thing a row is, and what it belongs to),
`MomentumTopBar` / `MomentumLargeTopBar`, `MomentumButton` /
`MomentumCircleButton`, `MomentumSegmented`, `MomentumBottomSheet`. A delete or a bulk move
is followed by `UndoBar.show(message) { restore }`: one message with an Undo button, hosted
above every screen in `MainActivity` so it outlives the screen that asked for it. Corner shapes come
from `Ui`, lift from `Modifier.raised`, margins and gaps from the layout roles in
`Spacing` (`screen`, `cardGap`, `field`, `sheet`), and per-kind colors from `Hue`.

### ViewModel Layer (`ui/screens/*/ViewModel.kt`)

Each screen has its own ViewModel that:

- Exposes a `StateFlow<UiState>` consumed by the Compose UI
- Calls repository/engine methods on `viewModelScope` coroutines
- Handles one-shot events (navigation, toasts) via `SharedFlow` or callback lambdas

ViewModels are injected by Hilt via `@HiltViewModel` and `hiltViewModel()`.

### Repository Layer (`data/repository/`)

| Repository | Responsibility |
|------------|---------------|
| `ProjectRepository` | CRUD for goals, builds `ProjectDashboardItem` by aggregating DAOs + engines |
| `LogRepository` | Log CRUD, triggers auto-backup on write, provides date-range queries |
| `TaskRepository` | Task CRUD, handles recurrence (daily/weekly/biweekly/monthly) on completion |
| `TagRepository` | Tag management and project-tag mapping |
| `BackupRepository` | JSON export/import of the entire database via `ExportUtils` |
| `GoogleDriveRepository` | Google Sign-In + Drive API for cloud backup/restore |

Repositories are `@Singleton` and injected by Hilt. They abstract the boundary
between ViewModels and the Room database.

### Engine Layer (`engine/`)

Pure Kotlin objects with **no Android imports**. This is the core business logic:

| Engine | What it computes |
|--------|-----------------|
| `DailyTargetEngine` | Adaptive daily target with lag compensation, milestone pressure, and health scoring. Also computes projections and weekly summaries. |
| `StreakEngine` | Consecutive activity streaks accounting for configurable rest days (e.g., weekends). |
| `BadgeEngine` | 12 achievement badges with tiered progress (e.g., "First Step", "Century Club", "Iron Will"). |
| `MilestoneEngine` | Milestone achievement detection and per-day requirement calculation. |
| `HabitEngine` | Which weekdays a habit is scheduled on, and its current streak, best streak and 30-day completion rate. |

All engines are stateless — they take data in and return results. This makes them
trivially testable and reusable.

### Data Layer (`data/`)

**Room Database** (`MomentumDatabase`) with schema version 6 and 12 entities:

| Entity | Table | Purpose |
|--------|-------|---------|
| `ProjectEntity` | `projects` | Goals with target, deadline, planning mode, rest days |
| `TaskEntity` | `tasks` | Tasks with recurrence, due dates, optional goal linkage |
| `LogEntity` | `logs` | Daily progress entries (amount + optional note) |
| `MilestoneEntity` | `milestones` | Intermediate checkpoints (percent or unit-based) |
| `TagEntity` | `tags` | Category labels with colors |
| `ProjectTagMap` | `project_tag_map` | Many-to-many relationship between projects and tags |
| `TimerSessionEntity` | `timer_sessions` | Stopwatch session data for time-tracked goals |
| `SettingsEntity` | `settings` | Key-value store (theme, backup email, preferences) |
| `HabitEntity` | `habits` | Habits: scheduled weekdays (bitmask), times per day, optional unit |
| `HabitLogEntity` | `habit_logs` | How many times a habit was done on a day (one row per habit and day) |
| `NoteEntity` | `notes` | Free-text notes, optionally about a goal, optionally pinned |
| `JournalEntryEntity` | `journal_entries` | One journal entry per day: text and an optional mood |

**Migrations** are defined inline in `MomentumDatabase` for schema evolution
(timer sessions + settings tables, `confettiShown`, `archivedAt`, performance indices, then habits, notes and the journal).
The complete 1→6 chain is registered in `DatabaseModule`; destructive fallback is used
only on downgrade. Schemas are exported to `app/schemas/` so migrations are validated
against the real DDL.

> Nothing outside `DatabaseModule` may call `Room.databaseBuilder`. Components that cannot
> take constructor injection (widget `AppWidgetProvider`s) resolve the singleton through
> `di/DatabaseEntryPoint`. A privately-built instance silently omits the migration chain.

## Dependency Injection (`di/`)

Hilt provides two modules:

- **`DatabaseModule`** — Singleton Room database instance + all 7 DAOs
- **`BackupModule`** — `GoogleDriveRepository` (requires `Context` for Google API client)

## Background Work

All background work runs through WorkManager with a Hilt-aware factory configured in
`MomentumApp`, so workers receive their DAOs by constructor injection.

| Component | Purpose |
|-----------|---------|
| `BackupWorker` | Periodic (and post-log one-shot) cloud backup to Google Drive. Retries up to 3 attempts. |
| `ReminderWorker` | Daily summary at the user's chosen time, saying how many tasks and habits are still open. |
| `TaskAlertWorker` | Per-task due-date alert, scheduled by `TaskAlertScheduler` at `dueDateTime − leadMinutes`. |
| `HabitReminderWorker` | Per-habit reminder on its scheduled days, queued by `HabitReminderScheduler`; each run queues the next. |

### Notifications

Each kind of notification has its own Android channel, all registered at start-up by
`NotificationChannels` so the system's settings list them from day one: **Daily summary**,
**Task alerts** and **Habit reminders**. Settings links to that system screen. Notifications
carry the item's own icon and colour as a badge, and their buttons ("Mark done", "Add one",
"In an hour") are handled by `NotificationActionReceiver` without opening the app.

## Sound and motion

- **Sounds** (`ui/sound/`): `SoundEvent` lists everything that makes a sound; each of the three
  `SoundPack`s has a WAV per event in `res/raw/<pack>_<event>.wav`. The files are synthesised
  (decaying sine partials and filtered noise), not sampled. `Sfx.play(event)` is callable from
  any composable; it respects the sound setting, the volume setting and the phone's ringer mode.
- **Header scene** (`ui/components/PixelScene.kt`): a pixel landscape that follows the clock.
  The sun and moon travel on arcs, the moon shows the real phase (`engine/Sky.kt`), palettes
  blend between parts of the day, and stars, clouds, birds, fireflies and fireworks animate at
  about fifteen frames a second. All motion stops when system animations are off.

## Widgets (`widget/`)

Six home screen widgets. All but the quote widget are classic `AppWidgetProvider` +
`RemoteViews` implementations; `QuoteWidget` uses **Jetpack Glance**.

| Widget | Shows |
|--------|-------|
| `GoalDetailsWidget` | Scrollable list of active goals with progress (`GoalListService`) |
| `TasksWidget` | Scrollable task list with tap-to-complete checkboxes (`TaskListService`) |
| `LogProgressWidget` | One configured goal + a quick-log button |
| `QuickActionsWidget` | "Log progress" and "New task" shortcuts |
| `QuickTaskWidget` | Single "New task" button |
| `QuoteWidget` | The day's motivational quote (Glance) |

Widgets run without Room. The app process writes a denormalised snapshot to
SharedPreferences via `WidgetDataProvider`, and widgets read from it; refreshes are
triggered by an explicit-package `com.momentum.goals.WIDGET_REFRESH` broadcast (implicit
broadcasts to manifest receivers are dropped on API 26+). The one write path — completing a
task from `TasksWidget` — goes through `DatabaseEntryPoint` inside `goAsync()`.

## Key Design Decisions

1. **Engine layer is pure Kotlin** — No `Context`, no `LiveData`, no Android SDK.
   All business rules are plain functions over plain data. This enables fast JVM
   unit tests without Robolectric or instrumented tests.

2. **Single-activity architecture** — One `MainActivity` with Compose Navigation.
   The bottom bar uses `HorizontalPager` for swipeable tabs rather than separate
   nav destinations, preserving scroll position across tab switches.

3. **StateFlow over LiveData** — All reactive state uses Kotlin `StateFlow` and
   `SharedFlow`, collected in Compose via `collectAsStateWithLifecycle()`.

4. **Repository as aggregator** — `ProjectRepository.getDashboard()` composes
   data from 3 DAOs + 2 engines into a single `ProjectDashboardItem` list,
   keeping the ViewModel thin.

5. **Backup as a zip** — A backup is a zip holding `backup.json` (the whole database,
   via Gson) and the journal photos as files under `photos/`, for both local export
   and Google Drive. JSON backups from earlier versions still restore, with or
   without photos embedded. Restore clears all tables before importing.

6. **Journal photos are files, not rows** — `JournalPhotos` copies a picked picture
   into the app's private `journal/` folder at a reduced size; the entry stores only
   the file name. A backup zip carries the photo files, so they restore on another
   phone.

7. **The journal lock uses the phone's own lock** — `JournalLock` asks the system
   prompt (fingerprint, face or screen lock) and keeps no PIN of its own.
   `LocalJournalLocked` tells screens and previews to hide journal text; the lock
   reopens after thirty seconds in the background. Android 8 has no prompt API, so
   there `MainActivity` shows the system's screen-lock confirmation instead.

8. **Layout follows the window** — `MainActivity` measures the window into a
   `WindowLayout` (`LocalWindowLayout`). `wide` (700dp and up) gives card lists two
   columns; `twoPane` (wide and landscape or squarish) puts Today's scene beside its
   list and the calendar's day beside its month; `compactHeight` (under 480dp, a
   phone on its side) moves navigation to a rail on the right and tightens headers.
   `listDetail` (840dp and up) keeps the Goals, Habits and Notes lists on screen with
   the chosen item beside them, in a small navigation graph of its own (`ListDetail`).
   Home tabs grow to 1080dp; pushed screens stay at phone width via `page(...)`.

9. **Small icons align to capitals** — `IconLabel` centres an icon on the text's
   capital letters rather than its line box. Use it for any icon that sits on a line
   of text instead of centring an `Icon` in a `Row`.

## Changing the data model

The database is at schema version 6. Once a build with version 6 is released, that version
is frozen: existing installs hold data in exactly that shape.

- **Any change to an entity needs a new version.** Raise `version` in `MomentumDatabase`,
  write `MIGRATION_n_(n+1)`, register it in `DatabaseModule`, and commit the schema file
  Room exports to `app/schemas`. Never edit a released version's migration.
- **Upgrades never drop data.** Only a downgrade falls back to a fresh database; an upgrade
  with a missing migration fails loudly instead of wiping.
- **New columns need a default.** `ALTER TABLE ... ADD COLUMN ... NOT NULL DEFAULT ...`, and
  the same default on the Kotlin field.
- **Backups must keep restoring.** A backup is the entities as JSON, so a field added later
  is absent from older backups. A required text field must also be defaulted in
  `ExportUtils.importFromJson`, because Gson does not apply Kotlin defaults.
- `MigrationSchemaTest` checks migrations against the exported schemas and `OldBackupTest`
  checks that an old backup still restores; extend both when the model changes.

## Testing Strategy

```
app/src/test/
├── engine/
│   ├── DailyTargetEngineTest.kt   # Adaptive target computation
│   ├── StreakEngineTest.kt        # Streak calculation with rest days
│   ├── BadgeEngineTest.kt         # Badge earning and progress
│   ├── MilestoneEngineTest.kt     # Milestone detection
│   ├── HabitEngineTest.kt         # Habit schedules, streaks, completion rate
│   └── AnalyticsEngineTest.kt     # Scores, trends, insights, goal strength
├── data/repository/
│   └── TaskRecurrenceTest.kt      # Recurrence scheduling logic
├── util/
│   └── ExportUtilsTest.kt         # CSV escaping + backup-file validation
└── ui/
    ├── theme/AppIconsTest.kt      # Icon name resolution
    └── animation/MotionPresetsTest.kt
```

The engine layer is the most heavily tested because it contains the core
business rules. Tests run on the JVM with no Android emulator required.

## Tech Stack Summary

| Concern | Technology | Version |
|---------|-----------|---------|
| Language | Kotlin | 2.1.0 |
| UI Framework | Jetpack Compose | BOM 2024.12.01 |
| Design System | Material 3 | Latest (BOM) |
| Navigation | Compose Navigation | 2.8.5 |
| Database | Room | 2.6.1 |
| DI | Hilt | 2.54 |
| Async | Coroutines | 1.9.0 |
| Background Work | WorkManager | 2.10.0 |
| Widget | Glance | 1.1.1 |
| Icons | Material Icons Extended (Rounded) | Compose BOM |
| Font | Plus Jakarta Sans (bundled, OFL) | variable |
| Serialization | kotlinx-serialization | 1.7.3 |
| Cloud Sync | Google Drive API | v3 |
| Auth | Google Sign-In | 21.0.0 |
| Build | Gradle (KTS) | 8.7.3 |
| Min SDK | 26 (Android 8.0) | — |
| Target SDK | 35 | — |
