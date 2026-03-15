# Momentum

A native Android app for tracking long-term goals with adaptive daily targets, streaks, milestones, and badges.

**[Download APK v1.0.1](https://github.com/akhil-saxena/momentum-android/releases/download/v1.0.1/momentum-v1.0.1-signed.apk)**

## What it does

Momentum helps you break down big goals into daily action. Set a target like "Read 50 books by December," and the app calculates how much you need to do each day. If you fall behind, it adapts. If you're ahead, it eases off.

## Features

- **Goal Tracking** — Create goals with targets, deadlines, and custom units (hours, pages, km, anything)
- **Smart Daily Targets** — Adaptive algorithm that recalculates daily effort based on progress, lag compensation, and upcoming milestones
- **Progress Logging** — Log progress manually or via a built-in stopwatch timer
- **Streaks** — Track consecutive days of activity with rest day support
- **Milestones** — Set intermediate checkpoints with percentage or unit-based targets
- **Badges** — Earn 12 achievements for consistency, volume, and streaks
- **Tasks** — Manage tasks linked to goals with due dates, times, and recurrence
- **Calendar View** — Visualize daily progress across goals and tasks
- **Home Screen Widget** — View top goals and log progress without opening the app
- **Cloud Sync** — Google Drive backup and restore
- **Local Backup** — Export/import data as JSON

## Architecture

Momentum uses **MVVM** with a clean layered architecture and a pure Kotlin engine layer:

```
┌───────────────────────────────────────────────┐
│             UI (Jetpack Compose)               │
│        Screens · Components · Theme            │
└────────────────────┬──────────────────────────┘
                     │ StateFlow
┌────────────────────▼──────────────────────────┐
│              ViewModels (Hilt)                  │
└──────┬─────────────────────────────┬──────────┘
       │                             │
┌──────▼──────────┐     ┌───────────▼───────────┐
│  Repositories   │────▶│    Engine Layer        │
│  (data access)  │     │  (pure Kotlin, no      │
└──────┬──────────┘     │   Android deps)        │
       │                │  DailyTarget · Streak   │
┌──────▼──────────┐     │  Badge · Milestone      │
│   Room (SQLite) │     └───────────────────────┘
│   8 entities    │
│   7 DAOs        │
└─────────────────┘
```

The engine layer contains all core business logic as stateless pure functions,
making it trivially unit-testable on the JVM without Android emulators.

See [ARCHITECTURE.md](ARCHITECTURE.md) for full details.

## Tech Stack

| Layer | Technology |
|-------|-----------|
| UI | Jetpack Compose + Material 3 |
| Navigation | Compose Navigation + HorizontalPager |
| State | ViewModel + StateFlow + Coroutines |
| Database | Room (SQLite) |
| DI | Hilt |
| Background | WorkManager |
| Widget | Glance |
| Icons | Feather Icons |
| Cloud | Google Drive API + Google Sign-In |
| Serialization | kotlinx-serialization + Gson |
| Build | Gradle (KTS) |

## Project Structure

```
app/src/main/java/com/momentum/app/
├── data/
│   ├── dao/            # Room DAOs (Project, Task, Log, Milestone, Tag, Timer, Settings)
│   ├── db/             # Database class and migrations
│   ├── model/          # Room entities and domain models
│   └── repository/     # Repository layer (6 repositories)
├── di/                 # Hilt modules (Database, Backup)
├── engine/             # Pure business logic (DailyTarget, Streak, Badge, Milestone)
├── service/            # Foreground timer service
├── ui/
│   ├── components/     # 16 reusable composables
│   ├── screens/
│   │   ├── goals/      # Goal CRUD, detail, milestones, timer, progress ring
│   │   ├── tasks/      # Task list, quick-create, detail
│   │   ├── calendar/   # Monthly grid, day detail
│   │   ├── logs/       # Log history, edit modal
│   │   └── settings/   # Settings, backup, restore, cloud sync
│   └── theme/          # Colors, typography, spacing tokens, icon mapping
├── util/               # Date, notification, export, haptic, quote utilities
└── widget/             # Glance home screen widget
```

## Building

Requires JDK 17 and Android SDK 35.

```bash
# Debug build
./gradlew assembleDebug

# Release build (requires signing config)
./gradlew assembleRelease

# Run unit tests
./gradlew testDebugUnitTest

# Install on connected device/emulator
./gradlew installDebug
```

## Testing

The engine layer is heavily unit-tested with pure JVM tests (no Android emulator needed):

```bash
./gradlew testDebugUnitTest
```

Tests cover:
- Adaptive daily target computation with lag/lead scenarios
- Streak calculation with rest day support
- Badge earning conditions and progress tracking
- Milestone achievement detection
- Task recurrence scheduling
- Icon name resolution

## Requirements

- Android Studio Hedgehog or later
- JDK 17
- Android SDK 35 (compile), min SDK 26 (Android 8.0+)

## Download

| Version | Date | Download |
|---------|------|----------|
| v1.0.1 | 2025-03-15 | [momentum-v1.0.1-signed.apk](https://github.com/akhil-saxena/momentum-android/releases/download/v1.0.1/momentum-v1.0.1-signed.apk) |

## License

Private project. All rights reserved.
