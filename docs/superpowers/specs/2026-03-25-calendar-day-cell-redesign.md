# Calendar Day Cell Redesign

**Date:** 2026-03-25
**Status:** Draft

## Problem

The calendar currently uses a single highlight type (solid color or gradient) that only represents whether activity happened on a day. There is no distinction between logged progress and tasks, no intensity feedback, and no way to see task status at a glance.

## Design

### Day Cell Layout

```
┌─────────┐
│         │
│   17    │  ← day number, vertically centered
│  ● ○ ·· │  ← task dots, anchored to bottom edge
└─────────┘
     ↑
  background = intensity color or stacked vertical stripes
```

The day number remains centered. Task dots sit in a small row at the bottom edge of the cell, horizontally centered.

### Intensity Background (3-Tier Progress)

Each day's background color reflects how much progress was logged relative to the daily target.

| Tier | Condition | Alpha |
|------|-----------|-------|
| None | No logs for that day | Transparent |
| Partial | Logged > 0 but < daily target | 10% |
| Full | Logged >= daily target | 22% |

**Single goal selected:** Background is the goal's color at the tier's alpha.

**"All" selected (multi-goal):** Background is divided into vertical stripes, one per goal that has logs on that day. Each stripe uses that goal's color, and each stripe independently gets its own tier alpha based on whether that specific goal met its daily target. This means one stripe can be 22% (goal met) while another is 10% (partial) on the same day.

**Stripe ordering:** Stripes are rendered left-to-right in the same order goals appear in the chip list (i.e., the project list order). This ensures visual consistency — the same goal always occupies the same relative position across days.

**Stripe rendering:** Equal-width vertical segments drawn via `Modifier.drawBehind` on the cell modifier. The `drawBehind` must be placed **after** `.clip(shape)` in the modifier chain so stripes are clipped to the rounded rectangle. For a single goal with logs, this degrades to a full-width single color (identical to the single-goal view). Cap at 5 stripes — if 6+ goals have logs on the same day, only the first 5 are shown.

**Selected day treatment:** When a day is selected, intensity alphas are boosted: Partial becomes 16%, Full becomes 30%. The existing selected-day border is retained.

### Task Dots

Small indicator dots rendered in a `Row` at the bottom edge of the day cell.

**Sizing and spacing:**
- Dot diameter: 4dp
- Spacing between dots: 3dp
- Row is horizontally centered

**Status encoding:**
- Pending task: hollow circle (1dp stroke, no fill)
- Completed task: filled circle

**Color:**
- If the task is linked to a goal: that goal's color
- If unlinked: `MaterialTheme.colorScheme.onSurfaceVariant`

**Overflow cap:**
- Maximum 3 dot positions visible
- If 4+ tasks exist: show 2 normal dots + 1 half-size (2dp) overflow dot in `onSurfaceVariant` (neutral color)
- The 2 normal dots prioritize pending tasks over completed ones (show what still needs doing)

**Accessibility:** The day cell's `contentDescription` should include task count info, e.g., "Day 17, 2 of 3 tasks completed, progress met target."

### Chip Filtering Behavior

| Selection | Intensity source | Dots source |
|-----------|-----------------|-------------|
| Specific goal | That goal's logs only | That goal's tasks only |
| "All" | All goals' logs (vertical stripes) | All tasks |

When a specific goal is selected and it has no logs and no tasks for a day, the cell is fully transparent with no dots.

**Task filtering:** When a specific goal is selected, tasks are filtered in Kotlin: `dayTasks.filter { it.goalId == project.id }`. No new DAO query needed.

### Data Model Changes

`DayInfo` gets restructured fields to support the new rendering:

```kotlin
data class GoalStripe(
    val color: String,    // goal color hex
    val intensity: Int,   // 0=none, 1=partial, 2=full
)

data class TaskDot(
    val color: String?,   // goal color hex, or null for unlinked
    val completed: Boolean,
)

data class DayInfo(
    val date: String,
    val logged: Double,
    val required: Double,
    val hasLog: Boolean,
    val goalActivityCount: Int,
    val taskCount: Int,
    val completedTaskCount: Int,
    val goalStripes: List<GoalStripe>,  // REPLACES goalColors + new intensity
    val taskDots: List<TaskDot>,        // NEW — ordered dot data for rendering
)
```

`GoalStripe` bundles color and intensity together (not parallel lists) to prevent index misalignment.

### ViewModel Changes (`CalendarViewModel.loadMonthData`)

#### "All" mode data pipeline

The current `logsByDateAndGoal` map stores `Map<String, List<String>>` (date -> colors). This must be expanded to store per-goal logged amounts so intensity tiers can be computed.

New data structure:

```kotlin
data class GoalDayLog(val color: String, val logged: Double)

// Pre-fetch: for each goal, get daily totals + total logged (one query each)
val allProjects = _projects.value
val totalLoggedByGoal = allProjects.associate { it.id to logDao.getTotalLogged(it.id) }
val milestonesByGoal = allProjects.associate { it.id to milestoneDao.getForProject(it.id) }

val logsByDate: Map<String, List<GoalDayLog>> = buildMap {
    allProjects.forEach { p ->
        val goalLogs = logDao.getDailyTotalsForRange(p.id, startDate, endDate)
        goalLogs.filter { it.total > 0 }.forEach { dt ->
            getOrPut(dt.date) { mutableListOf() }
                .let { it as MutableList }.add(GoalDayLog(p.color, dt.total))
        }
    }
}
```

**Performance note:** `totalLoggedByGoal` and `milestonesByGoal` are pre-fetched once before the day loop (N queries for N goals, not N*31). `DailyTargetEngine.compute()` is then called per-goal-per-day using the pre-fetched data. For 5 goals x 31 days = 155 engine calls, but these are pure computation (no DB), so this is acceptable.

#### Per-date computation

For each date:

1. **Compute stripes:** For each goal with logs on the day, compute `dailyTarget` via `DailyTargetEngine.compute(project, totalLoggedByGoal[project.id], dayLogged, milestonesByGoal[project.id], todayStr = date).finalRequired`. Compare: if `dayLogged >= dailyTarget` -> intensity 2 (full), else -> intensity 1 (partial). Bundle into `GoalStripe(color, intensity)`.

2. **Build task dots:** Get tasks for the day. If a goal is selected, filter: `dayTasks.filter { it.goalId == project.id }`. For each task, create `TaskDot(goalColorMap[task.goalId], task.completedAt != null)`. Sort: pending first, then completed. If count > 3: take first 2, add overflow dot `TaskDot(null, false)`.

3. **Single goal mode:** Same as before but uses the new `GoalStripe` model — a single-element list with the selected goal's color and computed intensity.

### CalendarGrid / DayCell Changes

The `DayCell` composable changes:

1. **Background:** Replace current `Modifier.background(...)` logic with `Modifier.drawBehind`. Iterate `goalStripes`, compute each stripe's x-offset and width (`cellWidth / stripeCount`), call `drawRect(color.copy(alpha), topLeft, size)` for each. Modifier ordering: `.clip(shape).drawBehind { ... }`.

2. **Dots row:** Add a `Row` positioned at `Alignment.BottomCenter` inside the `Box`, with `padding(bottom = 2.dp)`. Render each `TaskDot` as a 4dp `Box` — filled via `.background(color, CircleShape)` for completed, or `.border(1.dp, color, CircleShape)` for pending. Overflow dot is 2dp with `.background(onSurfaceVariant, CircleShape)`.

3. **Remove `hasActivity` gate:** The `hasActivity` boolean is no longer needed for rendering — tier 0 stripes are transparent, and empty `taskDots` means no dots row. Remove the `if (!hasActivity)` early-return from the background modifier. Keep `hasLog` in `DayInfo` for the accessibility label.

4. **Accessibility label update:** Build label as: `"Day $dayNum${if (isToday) ", today" else ""}${intensityLabel}${taskLabel}"` where `intensityLabel` is ", progress met target" / ", partial progress" / "" and `taskLabel` is ", $completed of $total tasks completed" / "".

### Edge Cases

- **Goal with no daily target set:** Treat any logs > 0 as "full" (tier 2), since there's nothing to measure partial against.
- **Day with only tasks, no logs:** No background color (no stripes). Only dots shown.
- **Future dates:** No intensity background. Task dots still shown for scheduled tasks.
- **Today:** Retains the existing border highlight + pulse animation. Intensity and dots render normally inside.
- **Recurring tasks:** Out of scope. `getTasksForRange` returns task entities as-is; recurring expansion is not handled here.

## Files to Modify

| File | Change |
|------|--------|
| `DomainModels.kt` | Add `GoalStripe`, `TaskDot` data classes; replace `goalColors` with `goalStripes` and add `taskDots` to `DayInfo` |
| `CalendarViewModel.kt` | Expand "All" mode to fetch per-goal logged amounts; compute intensity tiers and task dots in `loadMonthData()` |
| `CalendarGrid.kt` | Rewrite `DayCell` background with `drawBehind` stripes + add dots `Row` at bottom + update accessibility label |

## Out of Scope

- Day detail drawer changes (unchanged)
- Calendar mode toggle removal (the "progress"/"tasks" mode is already unused in practice after the highlight fix)
- Animation on dots (keep static for now)
- Recurring task expansion
