# v1.3.0 Analytics — Design Spec

**Date:** 2026-03-20
**Approach:** Segmented toggle on GoalsScreen (Goals | Insights) for dashboard-level analytics, plus collapsible per-goal analytics section in GoalDetailScreen.
**Scope:** Productivity score, weekly/daily trend charts, day-of-week distribution, goal breakdown, calendar heatmap, per-goal trend line + stats.

---

## 1. Navigation & Layout

### 1.1 GoalsScreen — Insights Toggle

A `SegmentedButton` row below the top app bar toggles between two views:

| Mode | Content |
|------|---------|
| **Goals** (default) | Existing goal cards, quote, tag filter — unchanged |
| **Insights** | Analytics dashboard with charts and scores |

The toggle state is local (not persisted). Switching is instant — both views share the same Scaffold/TopAppBar.

### 1.2 Insights Dashboard Content (LazyColumn)

When "Insights" is selected, the LazyColumn shows these items in order:

| # | Component | Data Source |
|---|-----------|------------|
| 1 | **Productivity Score card** | AnalyticsEngine.computeProductivityScore() |
| 2 | **Weekly bar chart** (last 8 weeks) | AnalyticsEngine.computeWeeklyTrend() |
| 3 | **Goal breakdown** (horizontal stacked bar) | AnalyticsEngine.computeGoalDistribution() |
| 4 | **Day-of-week chart** (best/worst days) | AnalyticsEngine.computeDayOfWeekDistribution() |
| 5 | **Active streaks** (top 3 by streak) | Existing ProjectDashboardItem.streak |

### 1.3 GoalDetailScreen — Analytics Section

A collapsible section inserted between the "Today Card" and "Milestones" sections:

| # | Component | Data Source |
|---|-----------|------------|
| 1 | **Trend line** (30 days, logged vs pace) | AnalyticsEngine.computeDailyTrend() |
| 2 | **Calendar heatmap** (GitHub-style grid) | LogDao.getDailyTotals() |
| 3 | **Stats row** (consistency %, best day, avg/day, days active) | AnalyticsEngine.computeGoalStats() |

The section is expanded by default with a collapse toggle.

---

## 2. Data Layer — AnalyticsEngine

A pure-Kotlin object at `engine/AnalyticsEngine.kt` — no Android dependencies, fully unit testable. Follows the existing pattern of `DailyTargetEngine`, `StreakEngine`, `BadgeEngine`.

### 2.1 Productivity Score

```
fun computeProductivityScore(
    dailyTotals: List<DailyTotal>,   // from LogDao.getDailyTotals()
    projects: List<ProjectDashboardItem>,
    todayStr: String,
): ProductivityScore
```

**Scoring formula (0–100):**
- **Consistency (40%):** % of days with at least one log in the last 30 days. 30/30 = 40 pts.
- **Pace (30%):** Average (logged/required) across all active goals with targets. 100%+ pace = 30 pts. Capped at 30.
- **Streak (30%):** Best active streak across all goals via `max(projects.map { it.streak })` (reuses existing `ProjectDashboardItem.streak`). Mapped: 0=0pts, 7=10pts, 14=20pts, 30+=30pts (linear interpolation).

**Output model:**
```kotlin
data class ProductivityScore(
    val score: Int,           // 0-100
    val trend: ScoreTrend,    // UP, DOWN, STABLE (vs last week)
    val consistency: Float,   // 0-1
    val pace: Float,          // 0-1+
    val bestStreak: Int,
)

enum class ScoreTrend { UP, DOWN, STABLE }
```

### 2.2 Weekly Trend

```
fun computeWeeklyTrend(
    dailyTotals: List<DailyTotal>,
    weeksBack: Int = 8,
    todayStr: String,
): List<WeeklyTrendPoint>
```

Groups daily totals into ISO weeks, sums per week. Returns most recent `weeksBack` weeks.

```kotlin
data class WeeklyTrendPoint(
    val weekLabel: String,    // "Mar 10" (Monday of that week)
    val totalLogged: Double,
)
```

### 2.3 Goal Distribution

```
fun computeGoalDistribution(
    projects: List<ProjectDashboardItem>,
): List<GoalDistributionItem>
```

Returns each active goal's totalLogged as a proportion of overall total. Sorted by totalLogged descending.

```kotlin
data class GoalDistributionItem(
    val name: String,
    val color: String,        // hex color from ProjectEntity
    val totalLogged: Double,
    val percentage: Float,    // 0-1
)
```

### 2.4 Day-of-Week Distribution

```
fun computeDayOfWeekDistribution(
    dailyTotals: List<DailyTotal>,
): List<DayOfWeekPoint>
```

Averages logged amount per day-of-week over available data. Returns 7 items (Mon–Sun).

```kotlin
data class DayOfWeekPoint(
    val dayName: String,      // "Mon", "Tue", ...
    val dayIndex: Int,        // 1=Mon, 7=Sun
    val avgLogged: Double,
)
```

### 2.5 Daily Trend (Per-Goal)

```
fun computeDailyTrend(
    dailyTotals: List<DailyTotal>,
    dailyTarget: Double?,
    daysBack: Int = 30,
    todayStr: String,
): List<DailyTrendPoint>
```

Returns daily logged amounts for the last `daysBack` days. Fills in 0 for days with no log. Includes target pace line.

```kotlin
data class DailyTrendPoint(
    val date: String,
    val logged: Double,
    val targetPace: Double?,  // null if no target set
)
```

### 2.6 Goal Stats (Per-Goal)

```
fun computeGoalStats(
    dailyTotals: List<DailyTotal>,
    todayStr: String,
    startDate: String?,  // from ProjectEntity.startDate; null → use first log date
): GoalStats
```

```kotlin
data class GoalStats(
    val consistencyPercent: Int,  // % of days with a log since startDate
    val bestDay: String?,         // day name with highest average
    val avgPerDay: Double,        // average logged per active day
    val totalDaysActive: Int,     // days with at least one log
)
```

---

## 3. New DAO Queries

### 3.1 LogDao Additions

```kotlin
/** All daily totals across ALL projects for a date range. */
@Query("SELECT date, SUM(amount) as total FROM logs WHERE date >= :startDate AND date <= :endDate GROUP BY date ORDER BY date")
suspend fun getAllDailyTotals(startDate: String, endDate: String): List<DailyTotal>

/** Daily totals for a specific project for a date range. */
@Query("SELECT date, SUM(amount) as total FROM logs WHERE projectId = :projectId AND date >= :startDate AND date <= :endDate GROUP BY date ORDER BY date")
suspend fun getDailyTotalsForRange(projectId: String, startDate: String, endDate: String): List<DailyTotal>
```

The existing `getDailyTotals(projectId, limit)` is still used for streaks. The new range-based queries support analytics date windows. Both reuse the existing `DailyTotal(date: String, total: Double)` projection class defined in `LogDao.kt`.

**Model location:** All new analytics data models (`ProductivityScore`, `ScoreTrend`, `WeeklyTrendPoint`, `GoalDistributionItem`, `DayOfWeekPoint`, `DailyTrendPoint`, `GoalStats`) are defined in `data/model/DomainModels.kt` alongside existing models (`WeeklySummary`, `BadgeStats`, etc.). The engine file contains only computation logic.

---

## 4. Charting — Vico Library

### 4.1 Dependency

Add to `app/build.gradle.kts`:
```kotlin
implementation("com.patrykandpatrick.vico:compose-m3:2.0.1")
```

Vico is Compose-native, Material 3 themed, and supports cartesian charts (bar, line, candlestick) out of the box.

### 4.2 Chart Components

| Component | Vico 2.0 API | Data |
|-----------|-------------|------|
| `WeeklyBarChart` | `CartesianChart` + `CartesianLayer.Column` | WeeklyTrendPoint list |
| `TrendLineChart` | `CartesianChart` + `CartesianLayer.Line` (2 series: logged + target pace) | DailyTrendPoint list |
| `DayOfWeekChart` | `CartesianChart` + `CartesianLayer.Column` | DayOfWeekPoint list |
| `GoalBreakdownChart` | Custom `Canvas` (horizontal stacked bar — Vico has no native stacked horizontal bar) | GoalDistributionItem list |
| `HeatmapGrid` | Custom `Canvas` (7-row × N-col grid, intensity coloring — Vico has no native heatmap) | DailyTotal list |
| `ProductivityScoreCard` | No chart — styled card with large number + trend arrow | ProductivityScore |

Data is fed to Vico charts via `CartesianChartModelProducer` with `CartesianLayerModel.ColumnSeries` or `CartesianLayerModel.LineSeries`.

### 4.3 Theming

All charts use the existing `MomentumColors`:
- Primary rose (`#E88D9B`) for single-series bars/lines
- Goal-specific colors from `ProjectDashboardItem.project.color` for goal breakdown
- Surface variants for grid lines, axes, labels
- Light/dark mode via `MaterialTheme.colorScheme`

Vico 2.0 integrates with M3 via the `compose-m3` artifact — pass `rememberVicoTheme()` to chart composables for automatic theme adaptation.

**Note:** `SegmentedButton` / `SingleChoiceSegmentedButtonRow` used for the Goals/Insights toggle is `@ExperimentalMaterial3Api`. GoalsScreen already opts in to this annotation (for `PullToRefreshBox`).

---

## 5. File Structure

### 5.1 New Files

```
engine/
└── AnalyticsEngine.kt              # Pure computation: scores, trends, distributions

ui/screens/goals/
├── InsightsView.kt                  # Dashboard analytics LazyColumn content
└── GoalAnalyticsSection.kt          # Per-goal collapsible analytics section

ui/components/charts/
├── WeeklyBarChart.kt                # Vico bar chart — 8-week trend
├── TrendLineChart.kt                # Vico line chart — 30-day logged vs pace
├── DayOfWeekChart.kt                # Vico bar chart — Mon-Sun distribution
├── GoalBreakdownChart.kt            # Canvas horizontal stacked bar
├── HeatmapGrid.kt                   # Canvas contribution grid
└── ProductivityScoreCard.kt         # Score card with trend arrow

test/
└── engine/AnalyticsEngineTest.kt    # Unit tests for all computations
```

### 5.2 Modified Files

| File | Changes |
|------|---------|
| `data/dao/LogDao.kt` | Add `getAllDailyTotals()` and `getDailyTotalsForRange()` queries |
| `ui/screens/goals/GoalsScreen.kt` | Add SegmentedButton toggle, swap content for Goals/Insights |
| `ui/screens/goals/GoalsViewModel.kt` | Add insights state (score, trends, distributions), load on toggle. New LogDao queries routed through `ProjectRepository` (already holds `LogDao`) — no new DAO injection needed. |
| `data/repository/ProjectRepository.kt` | Add `getAnalyticsDailyTotals(startDate, endDate)` and `getGoalDailyTotals(projectId, startDate, endDate)` methods wrapping the new LogDao queries |
| `ui/screens/goals/GoalDetailScreen.kt` | Add collapsible GoalAnalyticsSection |
| `ui/screens/goals/GoalDetailViewModel.kt` | Load per-goal analytics (trend, heatmap, stats) |
| `app/build.gradle.kts` | Add Vico dependency |

---

## 6. Constraints & Edge Cases

- **Empty state:** If no logs exist, Insights shows "Start logging to see your analytics" with the same empty-state pattern used elsewhere. Charts are hidden.
- **Single goal:** Goal breakdown chart is hidden when only 1 active goal exists (a single bar is meaningless).
- **No target set:** Goals without `totalTarget`/`deadline` don't contribute to pace scoring. Trend line omits the target pace overlay.
- **Date gaps:** `computeDailyTrend` fills missing dates with `logged=0` to keep the line chart continuous.
- **Performance:** AnalyticsEngine computations run on `Dispatchers.Default` in the ViewModel. Data is loaded lazily — Insights data only loads when the user taps the Insights toggle (not on GoalsScreen init).
- **Heatmap grid:** Shows the last 12 weeks in a 7-row (Mon–Sun) × 12-col (weeks) grid. Aligned to Monday of the earliest week; partial weeks are padded with empty cells. Each cell's intensity maps logged/required ratio to opacity (0% = transparent, 100%+ = full color).
- **Vico minimum data:** Vico handles empty datasets gracefully (shows empty axes). Charts require at least 2 data points to render a meaningful line/bar.

---

## 7. Release Plan

**Version:** 1.3.0
**Release order:**

1. Add Vico dependency + new LogDao queries
2. AnalyticsEngine (pure computation + tests)
3. Chart components (WeeklyBarChart, TrendLineChart, DayOfWeekChart, GoalBreakdownChart, HeatmapGrid, ProductivityScoreCard)
4. InsightsView + GoalsScreen toggle
5. GoalAnalyticsSection + GoalDetailScreen integration
6. Integration testing + version bump
