# Momentum

A native Android app for tracking long-term goals with adaptive daily targets, streaks, milestones, and badges.

## What it does

Momentum helps you break down big goals into daily action. Set a target like "Read 50 books by December," and the app calculates how much you need to do each day. If you fall behind, it adapts. If you're ahead, it eases off.

### Features

- **Goal Tracking** — Create goals with targets, deadlines, and custom units (hours, pages, km, anything)
- **Smart Daily Targets** — Adaptive algorithm that recalculates your required daily effort based on progress, lag compensation, and upcoming milestones
- **Progress Logging** — Log progress manually or via a built-in stopwatch timer
- **Streaks** — Track consecutive days of activity with rest day support
- **Milestones** — Set intermediate checkpoints with percentage or unit-based targets
- **Badges** — Earn achievements for consistency, volume, and streaks
- **Tasks** — Manage tasks linked to goals with due dates, times, and recurrence
- **Calendar View** — Visualize daily progress across goals and tasks
- **Home Screen Widget** — View top goals and log progress without opening the app
- **Backup & Export** — Export data as JSON or CSV

### Architecture

```
UI (Compose)  →  ViewModels  →  Repositories  →  Room DAOs  →  SQLite
                                     ↑
                              Engine Layer
                         (DailyTarget, Streak,
                          Badge, Milestone)
```

- **MVVM** with Hilt dependency injection
- **Engine layer** — Pure Kotlin business logic (no Android dependencies), fully unit tested
- **Repository pattern** — Abstracts data access, aggregates across DAOs

## Tech Stack

| Layer | Technology |
|-------|-----------|
| UI | Jetpack Compose, Material 3 |
| Navigation | Compose Navigation |
| State | ViewModel + StateFlow |
| Database | Room (SQLite) |
| DI | Hilt |
| Background | WorkManager |
| Widget | Glance |
| Icons | Feather Icons |

## Project Structure

```
app/src/main/java/com/momentum/app/
├── data/
│   ├── dao/          # Room DAOs (Project, Task, Log, Milestone, Tag, Timer, Settings)
│   ├── db/           # Database class and migrations
│   ├── model/        # Entities and domain models
│   └── repository/   # Repository layer
├── di/               # Hilt modules
├── engine/           # Pure business logic (DailyTarget, Streak, Badge, Milestone)
├── ui/
│   ├── components/   # Reusable composables (cards, progress bars, sheets)
│   ├── screens/      # Screen composables + ViewModels
│   └── theme/        # Colors, typography, spacing, icon mapping
├── utils/            # Date, notification, export utilities
└── widget/           # Glance widget
```

## Building

Requires JDK 17.

```bash
# Debug build
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Install on connected device/emulator
./gradlew installDebug
```

## Requirements

- Android Studio Hedgehog or later
- JDK 17
- Android SDK 35 (compile), min SDK 26

## License

Private project. All rights reserved.
