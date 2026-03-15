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
| `screens/calendar/` | Monthly calendar grid, day detail sheet |
| `screens/logs/` | Log history, edit/delete modal |
| `screens/settings/` | Settings, backup/restore, Google Drive sync, privacy, terms |
| `components/` | 16 reusable composables (cards, buttons, progress bars, sheets, etc.) |
| `theme/` | Material 3 color scheme, typography, spacing tokens, icon mapping |

**Navigation** is handled by a single `NavHost` in `ui/MomentumApp.kt` with a swipeable
`HorizontalPager` for the three main tabs (Goals, Tasks, Calendar). Detail screens
are pushed onto the nav stack as separate composable destinations.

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

All engines are stateless — they take data in and return results. This makes them
trivially testable and reusable.

### Data Layer (`data/`)

**Room Database** (`MomentumDatabase`) with schema version 4 and 8 entities:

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

**Migrations** are defined inline in `MomentumDatabase` for schema evolution
(e.g., adding `confettiShown`, `effortEstimate`, timer sessions table).

## Dependency Injection (`di/`)

Hilt provides two modules:

- **`DatabaseModule`** — Singleton Room database instance + all 7 DAOs
- **`BackupModule`** — `GoogleDriveRepository` (requires `Context` for Google API client)

## Background Services

| Component | Type | Purpose |
|-----------|------|---------|
| `TimerService` | Foreground Service | Runs the stopwatch timer with a persistent notification. Broadcasts elapsed time via companion object `StateFlow`. |
| `BackupWorker` | WorkManager Worker | Scheduled periodic cloud backup to Google Drive. Enqueued as a unique periodic work request. |

## Widget (`widget/`)

`MomentumWidget` uses **Jetpack Glance** to render a home screen widget showing
the user's top 3 active goals with progress bars and a quick-log button.
Tapping a goal deep-links into the `GoalDetailScreen` via `QuickLogActivity`.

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

5. **Backup as JSON** — Full database export uses `kotlinx-serialization` for
   local JSON files and `Gson` for Google Drive API compatibility. Restore
   clears all tables before importing to avoid conflicts.

## Testing Strategy

```
app/src/test/
├── engine/
│   ├── DailyTargetEngineTest.kt    # Adaptive target computation
│   ├── StreakEngineTest.kt         # Streak calculation with rest days
│   ├── BadgeEngineTest.kt         # Badge earning and progress
│   └── MilestoneEngineTest.kt     # Milestone detection
├── data/repository/
│   └── TaskRecurrenceTest.kt      # Recurrence scheduling logic
└── ui/theme/
    └── FeatherIconsTest.kt        # Icon name resolution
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
| Icons | Feather Icons | 1.1.1 |
| Serialization | kotlinx-serialization | 1.7.3 |
| Cloud Sync | Google Drive API | v3 |
| Auth | Google Sign-In | 21.0.0 |
| Build | Gradle (KTS) | 8.7.3 |
| Min SDK | 26 (Android 8.0) | — |
| Target SDK | 35 | — |
