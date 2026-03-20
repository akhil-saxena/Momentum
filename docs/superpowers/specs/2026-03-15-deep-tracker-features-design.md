# Momentum "Deep Tracker" Feature Expansion

**Date**: 2026-03-15
**Status**: Draft
**Scope**: 10 new features across 3 tiers to deepen goal tracking, add platform polish, and integrate Firebase Analytics

---

## 1. Context

Momentum v1.0.1 is a production-ready Android goal tracking app with adaptive daily targets, streaks, badges, milestones, tasks, calendar, timer, Google Drive backup, and a home screen widget. The app uses MVVM + Hilt + Room + Jetpack Compose (Material 3).

### Goals
- Deepen the goal tracking experience with analytics and forecasting
- Add platform polish that makes the app feel premium (future paid app)
- Integrate Firebase Analytics for product decision-making
- Stay offline-first, no new backend, no new permissions beyond Firebase
- Keep the app's identity focused on goal tracking

### Constraints
- Offline-first: all computation is local except Firebase Analytics event reporting
- No database schema changes: new features compute from existing Room data
- New settings stored as SettingsEntity key-value pairs
- Broad audience: self-improvers, professionals/students, habit builders
- All features free for now; designed to support a future paid tier

---

## 2. Feature List (Priority Order)

### Tier 1 — Foundation
1. **Firebase Analytics** — event tracking across the app
2. **Insights Screen (Analytics Dashboard)** — new bottom nav tab with charts, heatmap, forecasts
3. **Goal Forecasting** — projected completion date based on current pace

### Tier 2 — Engagement & Retention
4. **Weekly Review** — auto-generated summary card shown on Goals screen
5. **Smart Notifications** — context-aware reminders computed from local data
6. **Streak-at-Risk Alerts** — evening notifications when active streaks are in danger

### Tier 3 — Polish & Premium Feel
7. **Rich Onboarding** — 4-screen first-launch walkthrough
8. **AMOLED Dark Mode + Accent Color Picker** — true black + personalized colors
9. **Additional Widgets** — single-goal widget, streak counter widget
10. **Dynamic Shortcuts** — long-press app icon for quick-logging top goals

---

## 3. Architecture

### 3.1 Layer Mapping

```
UI Layer (Compose)
├── InsightsScreen (new)
├── OnboardingFlow (new)
├── WeeklyReviewCard (new component)
├── AccentColorPicker (new component in Settings)
├── New Glance widgets
└── Existing screens gain forecast components

ViewModel Layer
├── InsightsViewModel (new)
├── OnboardingViewModel (new)
└── Existing VMs gain forecast + notification data

Engine Layer (pure Kotlin, no Android deps)
├── ForecastEngine (new)
├── AnalyticsEngine (new)
├── WeeklyReviewEngine (new)
├── SmartNotificationEngine (new)
└── Existing: DailyTargetEngine, StreakEngine, BadgeEngine, MilestoneEngine

Data Layer
├── Existing DAOs — no schema changes
├── SettingsDao — new keys only
├── FirebaseAnalytics (new dependency)
└── AnalyticsTracker (new Hilt-injectable wrapper)
```

### 3.2 No Schema Changes

All new features compute from existing Room entities:
- `LogEntity` — daily totals, trends, heatmap data
- `ProjectEntity` — targets, deadlines, rest days for forecasting
- `MilestoneEntity` — milestone proximity alerts
- `TaskEntity` — not directly used by new features

New SettingsEntity keys:
- `accent_color` — hex string, default `#E88D9B`
- `amoled_mode` — boolean, default false
- `has_seen_onboarding` — boolean, default false
- `weekly_review_last_shown` — timestamp
- `smart_reminders_enabled` — boolean, default true
- `streak_alerts_enabled` — boolean, default true
- `daily_nudge_enabled` — boolean, default true
- `milestone_alerts_enabled` — boolean, default true

### 3.3 New Engine Classes

All engines are pure Kotlin with no Android dependencies. They receive data as parameters and return computed results — easily unit testable.

**ForecastEngine**
- Input: total target, current progress, deadline, list of daily log amounts, rest days
- Output: `ForecastResult(projectedDate: LocalDate, paceStatus: PaceStatus, daysAheadOrBehind: Int)`
- Calculates average daily rate from recent logs (weighted toward recent days), projects remaining work

**AnalyticsEngine**
- Input: list of logs over a date range, list of projects
- Output: `AnalyticsData(dailyTotals: Map<LocalDate, Double>, weeklyTotals: List<WeekTotal>, heatmapGrid: List<HeatmapDay>, trendPoints: List<TrendPoint>)`
- Aggregates raw logs into chart-ready data structures

**WeeklyReviewEngine**
- Input: logs for this week + last week, active projects, streak data
- Output: `WeeklyReview(totalLogged: Double, bestDay: LocalDate, bestDayAmount: Double, goalsProgressed: Int, weekOverWeekDelta: Double, activeStreaks: Int)`

**SmartNotificationEngine**
- Input: today's logs, project states, streak data, milestone data, current time
- Output: `List<SmartNotification>` where each has type (STREAK_RISK, DAILY_NUDGE, MILESTONE_APPROACHING, GOAL_NEAR_COMPLETE), title, body, and projectId

### 3.4 Firebase Analytics

**New dependency**: `com.google.firebase:firebase-analytics-ktx` via Firebase BOM

**AnalyticsTracker class** (Hilt @Singleton):
- Wraps `FirebaseAnalytics` instance
- Methods: `trackScreenView(screenName)`, `trackGoalCreated(unit, targetAmount)`, `trackLogAdded(goalId, amount)`, `trackTimerUsed(durationMinutes)`, `trackBackup(success)`, `trackOnboarding(completed)`, `trackWidgetUsed()`, `trackQuickLog()`
- Injected into ViewModels and key components
- Events: `goal_created`, `goal_completed`, `goal_archived`, `log_added`, `timer_started`, `timer_stopped`, `backup_performed`, `restore_performed`, `screen_view`, `widget_used`, `quick_log_used`, `onboarding_completed`, `onboarding_skipped`, `weekly_review_viewed`, `weekly_review_dismissed`

### 3.5 Smart Notifications

**SmartReminderWorker** (extends CoroutineWorker):
- Scheduled via WorkManager to run once daily in the evening (e.g., 8 PM, configurable)
- Queries Room for today's logs, active projects, streaks, milestones
- Passes data to SmartNotificationEngine
- Fires Android notifications for each returned SmartNotification
- Respects per-type toggles from Settings

New notification channels:
- `smart_streak_alerts` — streak-at-risk notifications
- `smart_daily_nudge` — daily target reminders
- `smart_milestone_alerts` — milestone proximity alerts

---

## 4. UI Design

### 4.1 Navigation

Bottom navigation expands from 3 to 4 tabs:
- **Goals** | **Tasks** | **Calendar** | **Insights**
- Insights icon: trending-up or bar-chart from Material Icons

### 4.2 Insights Screen

Scrollable screen with three sections:

**Overview Cards (top)**
- "This Week" card: total logged across all goals, comparison to last week ("+12% vs last week"), active streak count
- Forecast cards: one per active goal showing projected completion date and pace label (Ahead / On Track / Behind)

**Heatmap (middle)**
- GitHub-style contribution grid, 12 weeks visible, horizontally scrollable
- Color intensity maps to daily log count across all goals
- Tap a day to see breakdown in a bottom sheet

**Trend Charts (bottom)**
- Goal selector chip row (filter by goal or "All Goals")
- Line chart: daily progress over time (30/60/90 day toggle)
- Bar chart: weekly totals comparison
- Charting library: Vico (Compose-native, no WebView or native views)

### 4.3 Weekly Review Card

- Appears as a dismissible card at top of Goals screen on first open of the week (Monday or first open after Sunday)
- Content: total logged, best day, streak status, goals progressed, week-over-week delta
- "View Details" navigates to Insights tab
- Dismissal stored via `weekly_review_last_shown` setting
- Does not reappear until the following week

### 4.4 Smart Notification Examples

- **Streak at risk** (evening): "You haven't logged for Run 100km today — don't break your 7-day streak!"
- **Daily nudge** (evening): "2 more pages of reading to stay on track today"
- **Milestone approaching**: "You're 3 km away from your 50km milestone!"
- **Goal near complete**: "Only 8 hours left to reach your meditation goal!"

Settings > Smart Reminders section:
- Master toggle: Smart Reminders (on/off)
- Sub-toggles: Streak Alerts, Daily Nudges, Milestone Alerts
- Reminder time picker (default 8:00 PM)

### 4.5 Onboarding Flow

4 screens shown on first launch:
1. **Welcome** — app name, tagline, brief description
2. **Adaptive Targets** — explains how daily targets adjust to your pace
3. **Streaks & Badges** — shows gamification elements
4. **Quick Log & Widget** — teaches quick-log and widget setup

- "Skip" button on every screen
- "Get Started" on final screen
- Completion/skip stored as `has_seen_onboarding = true`
- Consistent with existing app style, minimal animation

### 4.6 AMOLED Dark Mode + Accent Colors

**AMOLED Mode:**
- New toggle in Settings (visible only when theme is Dark or System)
- Replaces dark background `#0D0D0F` with pure `#000000`
- Surface colors adjusted accordingly for true OLED black

**Accent Color Picker:**
- Row of 8-10 curated color circles in Settings
- Default: Rose `#E88D9B` (current primary)
- Options: Rose, Blue, Green, Purple, Orange, Teal, Red, Gold, Indigo, Pink
- Selection updates Material 3 color scheme via custom `ColorScheme` generation
- Stored as `accent_color` hex in Settings

### 4.7 New Widgets

**Single-Goal Widget:**
- Configuration screen: user picks a goal
- Displays: goal name, progress ring, today's target, quick-log button
- Extends existing Glance widget framework
- Updates via existing widget refresh broadcast

**Streak Widget:**
- Compact widget showing longest active streak
- Fire icon + day count + goal name
- No configuration needed — auto-selects longest streak
- Updates daily

### 4.8 Dynamic Shortcuts

- On app launch or goal create/archive/delete, register top 3 active goals as dynamic shortcuts via `ShortcutManager`
- Long-press app icon shows goal names with their icons
- Tap opens `QuickLogActivity` pre-filled for that goal
- Maximum 3 shortcuts (Android best practice)

---

## 5. New Dependencies

| Dependency | Purpose | Size Impact |
|---|---|---|
| `com.google.firebase:firebase-bom` | Firebase platform | ~1MB |
| `com.google.firebase:firebase-analytics-ktx` | Event tracking | included in BOM |
| `com.google.gms:google-services` plugin | Firebase config | build-time only |
| `com.patrykandpatrick.vico:compose-m3` | Compose charts | ~500KB |

### New Permissions
- None beyond existing. Firebase Analytics uses the existing `INTERNET` permission.

### New Files (estimated)

```
analytics/
└── AnalyticsTracker.kt

engine/
├── ForecastEngine.kt
├── AnalyticsEngine.kt
├── WeeklyReviewEngine.kt
└── SmartNotificationEngine.kt

ui/screens/insights/
├── InsightsScreen.kt
└── InsightsViewModel.kt

ui/screens/onboarding/
├── OnboardingScreen.kt
└── OnboardingViewModel.kt

ui/components/
├── WeeklyReviewCard.kt
├── HeatmapGrid.kt
├── ForecastCard.kt
└── AccentColorPicker.kt

util/
└── SmartReminderWorker.kt

widget/
├── SingleGoalWidget.kt
└── StreakWidget.kt

google-services.json (Firebase config, root of app module)
```

---

## 6. Testing Strategy

**Engine tests (unit, pure Kotlin):**
- ForecastEngine: various pace scenarios (ahead, behind, on track, edge cases with rest days)
- AnalyticsEngine: aggregation correctness, empty data, single-day data, multi-goal
- WeeklyReviewEngine: week-over-week calculations, first week (no prior data)
- SmartNotificationEngine: each notification type fires correctly, respects toggles, edge cases (no active goals, all goals completed)

**ViewModel tests:**
- InsightsViewModel: correct state emission from engine outputs
- OnboardingViewModel: state transitions, completion tracking

**Integration tests:**
- SmartReminderWorker: correct notification firing with real Room data
- AnalyticsTracker: events logged correctly (Firebase test lab or debug mode)

**Manual testing:**
- Widget rendering on various screen sizes
- Dynamic shortcuts appear/update correctly
- AMOLED mode renders true black
- Accent color applies across all screens
- Onboarding flow skip/complete paths
- Weekly review card appears on correct day and dismisses

---

## 7. Out of Scope

- PDF export / shareable reports
- Social features / leaderboards
- Backend / user accounts
- Cross-device sync beyond Google Drive backup
- Health Connect / Google Fit integration
- Wear OS companion
- Habit tracking (separate from goal tracking)
