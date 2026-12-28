# Momentum

A native Android app for tracking long-term goals with adaptive daily targets, streaks, milestones, and badges.

**[Download Latest APK](https://github.com/akhil-saxena/momentum-android/releases/latest)** | [All Releases](https://github.com/akhil-saxena/momentum-android/releases)

## What it does

Momentum helps you break down big goals into daily action. Set a target like "Read 50 books by December," and the app calculates how much you need to do each day. If you fall behind, it adapts. If you're ahead, it eases off.

## Features

- **Goal Tracking** — Create goals with targets, deadlines, and custom units (hours, pages, km, anything)
- **Smart Daily Targets** — Adaptive algorithm that recalculates daily effort based on progress, lag compensation, and upcoming milestones
- **Progress Logging** — Log progress manually or via a built-in stopwatch timer
- **Streaks** — Track consecutive days of activity with rest day support
- **Milestones** — Set intermediate checkpoints with percentage or unit-based targets
- **Badges** — Earn 12 achievements for consistency, volume, and streaks
- **Tasks** — Manage tasks linked to goals with due dates, times, recurrence, and long-press context menu
- **Calendar View** — Visualize daily progress across goals and tasks with goal-color heatmap
- **Insights** — Goal Strength, smart insight cards, 7-day bar charts, activity heatmap, per-goal analytics
- **Weekly Digest** — Week-in-review card with stats and encouragement
- **Onboarding** — Guided first-launch experience with goal templates
- **Home Screen Widgets** — 4 widgets: Goals, Tasks, Quote, Quick Log (with dark mode support)
- **Sound Packs** — 3 curated audio packs (Soft, Playful, Mechanical) with volume control
- **Micro-animations** — Staggered card entry, bounce-on-click, spring progress bars, smooth transitions
- **Celebrations** — Confetti on achievements, personal best callouts
- **Time-of-Day UI** — Greeting changes with time, contextual motivational hints
- **Cloud Sync** — Google Drive backup and restore
- **Local Backup** — Export/import data as JSON
- **Share** — Share goal progress card
- **Midnight Theme** — Secret AMOLED theme (triple-tap version to unlock)
- **300 Local Quotes** — Curated motivational quotes, no API dependency

## Architecture

Momentum uses **MVVM** with a clean layered architecture and a pure Kotlin engine layer:

```
UI (Jetpack Compose)
  ↓ StateFlow
ViewModels (Hilt)
  ↓
Repositories
  ↓          ↘
Room (SQLite)  Engine Layer (pure Kotlin, no Android deps)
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
| Widgets | RemoteViews (Goals, Tasks, Log) + Glance (Quote) |
| Icons | Material Icons (Rounded) |
| Cloud | Google Drive API + Google Sign-In |
| Serialization | kotlinx-serialization + Gson |
| Build | Gradle (KTS) |

## Getting Started

1. Clone the repo
2. Open in Android Studio
3. Build and run on a device/emulator (API 26+)
4. Import `sample_data.json` via Settings → Import for demo data

## License

MIT
