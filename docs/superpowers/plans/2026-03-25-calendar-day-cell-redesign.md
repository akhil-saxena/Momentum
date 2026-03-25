# Calendar Day Cell Redesign Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Redesign calendar day cells with 3-tier intensity backgrounds for logged progress and status-aware task dots.

**Architecture:** Update `DayInfo` data model with `GoalStripe` and `TaskDot` types. Rewrite `CalendarViewModel.loadMonthData()` to compute per-goal intensity tiers and task dot data. Rewrite `DayCell` composable to render vertical stripe backgrounds via `drawBehind` and task dots via a bottom-aligned `Row`.

**Tech Stack:** Kotlin, Jetpack Compose, Room DAO, Hilt

**Spec:** `docs/superpowers/specs/2026-03-25-calendar-day-cell-redesign.md`

---

## Task 1: Update Data Models

**Files:**
- Modify: `app/src/main/java/com/momentum/app/data/model/DomainModels.kt:124-133`

- [ ] **Step 1: Add GoalStripe and TaskDot data classes**

Add above `DayInfo`:

```kotlin
/** A single vertical stripe in the calendar day cell background. */
data class GoalStripe(
    val color: String,    // goal color hex e.g. "#E88D9B"
    val intensity: Int,   // 0=none, 1=partial, 2=full
)

/** A task indicator dot rendered at the bottom of a calendar day cell. */
data class TaskDot(
    val color: String?,   // goal color hex, or null for unlinked/overflow
    val completed: Boolean,
    val isOverflow: Boolean = false,
)
```

- [ ] **Step 2: Replace goalColors in DayInfo with new fields**

Replace the existing `DayInfo` with:

```kotlin
data class DayInfo(
    val date: String,
    val logged: Double = 0.0,
    val required: Double = 0.0,
    val taskCount: Int = 0,
    val completedTaskCount: Int = 0,
    val hasLog: Boolean = false,
    val goalActivityCount: Int = 0,
    val goalStripes: List<GoalStripe> = emptyList(),
    val taskDots: List<TaskDot> = emptyList(),
)
```

- [ ] **Step 3: Fix compilation — update all DayInfo construction sites**

The `goalColors` field is removed. Update all call sites:

In `CalendarViewModel.kt` (`loadMonthData`), the `DayInfo(...)` constructor currently passes `goalColors = dayColors`. This will be fully rewritten in Task 2, but to keep the build green, temporarily pass `goalStripes = emptyList(), taskDots = emptyList()`.

Search for any other files referencing `goalColors` on `DayInfo` and update them (CalendarGrid.kt reads `info?.goalColors` — this will be rewritten in Task 3).

In `CalendarGrid.kt`, temporarily replace `info?.goalColors` references with `info?.goalStripes?.map { it.color }` to keep compilation working until the full rewrite in Task 3.

- [ ] **Step 4: Verify build compiles**

Run: `./gradlew compileReleaseKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```
feat: add GoalStripe and TaskDot models, update DayInfo
```

---

## Task 2: Rewrite CalendarViewModel.loadMonthData()

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarViewModel.kt:150-212`

- [ ] **Step 1: Rewrite the "All" mode data pipeline**

Replace the entire `loadMonthData()` function body with the new logic. The key changes:

```kotlin
private fun loadMonthData() {
    viewModelScope.launch {
        val days = DateUtils.getDaysInMonth(_year.value, _month.value)
        val startDate = days.first()
        val endDate = days.last()
        val map = mutableMapOf<String, DayInfo>()

        val project = _selectedProject.value
        val allProjects = _projects.value
        val tasks = taskDao.getTasksForRange(startDate, endDate)
        val tasksByDate = tasks.groupBy { it.dueDate }
        val goalColorMap = allProjects.associate { it.id to it.color }

        // Pre-fetch per-goal totals and milestones once (not per-day)
        val totalLoggedByGoal = allProjects.associate { it.id to logDao.getTotalLogged(it.id) }
        val milestonesByGoal = allProjects.associate { it.id to milestoneDao.getForProject(it.id) }

        // Pre-fetch daily log totals per goal for the month range
        data class GoalDayLog(val projectId: String, val color: String, val logged: Double)
        val logsByDate: Map<String, List<GoalDayLog>> = if (project == null) {
            val result = mutableMapOf<String, MutableList<GoalDayLog>>()
            allProjects.forEach { p ->
                val goalLogs = logDao.getDailyTotalsForRange(p.id, startDate, endDate)
                goalLogs.filter { it.total > 0 }.forEach { dt ->
                    result.getOrPut(dt.date) { mutableListOf() }
                        .add(GoalDayLog(p.id, p.color, dt.total))
                }
            }
            result
        } else emptyMap()

        days.forEach { date ->
            val dayTasks = tasksByDate[date] ?: emptyList()

            if (project != null) {
                // ── Single goal selected ──
                val logged = logDao.getLoggedForDate(project.id, date)
                val totalLogged = totalLoggedByGoal[project.id] ?: 0.0
                val ms = milestonesByGoal[project.id] ?: emptyList()
                val required = DailyTargetEngine.compute(
                    project, totalLogged, logged, ms, todayStr = date
                ).finalRequired

                val intensity = when {
                    logged <= 0 -> 0
                    required > 0 && logged >= required -> 2
                    required > 0 -> 1
                    else -> 2 // no target set, any log = full
                }
                val stripes = if (logged > 0) listOf(GoalStripe(project.color, intensity)) else emptyList()

                // Task dots filtered to this goal
                val filteredTasks = dayTasks.filter { it.goalId == project.id }
                val dots = buildTaskDots(filteredTasks, goalColorMap)

                map[date] = DayInfo(
                    date = date,
                    logged = logged,
                    required = required,
                    hasLog = logged > 0,
                    goalActivityCount = if (logged > 0) 1 else 0,
                    taskCount = filteredTasks.size,
                    completedTaskCount = filteredTasks.count { it.completedAt != null },
                    goalStripes = stripes,
                    taskDots = dots,
                )
            } else {
                // ── "All" mode ──
                val dayLogs = logsByDate[date] ?: emptyList()

                val stripes = dayLogs.map { gl ->
                    val p = allProjects.find { it.id == gl.projectId } ?: return@map
                    val totalLogged = totalLoggedByGoal[gl.projectId] ?: 0.0
                    val ms = milestonesByGoal[gl.projectId] ?: emptyList()
                    val required = DailyTargetEngine.compute(
                        p, totalLogged, gl.logged, ms, todayStr = date
                    ).finalRequired
                    val intensity = when {
                        gl.logged <= 0 -> 0
                        required > 0 && gl.logged >= required -> 2
                        required > 0 -> 1
                        else -> 2
                    }
                    GoalStripe(gl.color, intensity)
                }.take(5) // cap at 5 stripes

                val dots = buildTaskDots(dayTasks, goalColorMap)

                map[date] = DayInfo(
                    date = date,
                    logged = dayLogs.sumOf { it.logged },
                    required = 0.0,
                    hasLog = dayLogs.isNotEmpty(),
                    goalActivityCount = dayLogs.size,
                    taskCount = dayTasks.size,
                    completedTaskCount = dayTasks.count { it.completedAt != null },
                    goalStripes = stripes,
                    taskDots = dots,
                )
            }
        }

        _dayData.value = map
    }
}
```

- [ ] **Step 2: Add the buildTaskDots helper**

Add this private function to `CalendarViewModel`:

```kotlin
private fun buildTaskDots(tasks: List<TaskEntity>, goalColorMap: Map<String, String>): List<TaskDot> {
    if (tasks.isEmpty()) return emptyList()

    val sorted = tasks.sortedBy { if (it.completedAt != null) 1 else 0 } // pending first
    if (sorted.size <= 3) {
        return sorted.map { t ->
            TaskDot(
                color = t.goalId?.let { goalColorMap[it] },
                completed = t.completedAt != null,
            )
        }
    }
    // Overflow: show first 2 + overflow dot
    val first2 = sorted.take(2).map { t ->
        TaskDot(
            color = t.goalId?.let { goalColorMap[it] },
            completed = t.completedAt != null,
        )
    }
    return first2 + TaskDot(color = null, completed = false, isOverflow = true)
}
```

- [ ] **Step 3: Verify build compiles**

Run: `./gradlew compileReleaseKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```
feat: compute intensity tiers and task dots in CalendarViewModel
```

---

## Task 3: Rewrite DayCell Composable

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarGrid.kt:108-185`

- [ ] **Step 1: Update imports**

Add to the import block:

```kotlin
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.momentum.app.data.model.GoalStripe
import com.momentum.app.data.model.TaskDot
```

Remove the now-unused `Brush` import if present.

- [ ] **Step 2: Rewrite DayCell with stripe background and task dots**

Replace the entire `DayCell` composable:

```kotlin
@Composable
private fun DayCell(
    dayNum: Int,
    info: DayInfo?,
    isToday: Boolean,
    isSelected: Boolean,
    isFuture: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stripes = info?.goalStripes ?: emptyList()
    val dots = info?.taskDots ?: emptyList()
    val hasStripes = stripes.any { it.intensity > 0 }

    // Parse stripe colors
    val parsedStripes = stripes.filter { it.intensity > 0 }.mapNotNull { stripe ->
        try {
            Color(android.graphics.Color.parseColor(stripe.color)) to stripe.intensity
        } catch (_: Exception) { null }
    }

    // Primary color for text: first stripe color or accent
    val dayColor = parsedStripes.firstOrNull()?.first ?: accentColor

    val shape = RoundedCornerShape(Radius.sm)
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    // Accessibility label
    val dayLabel = buildString {
        append("Day $dayNum")
        if (isToday) append(", today")
        if (hasStripes) {
            val anyFull = stripes.any { it.intensity == 2 }
            append(if (anyFull) ", progress met target" else ", partial progress")
        }
        if (dots.isNotEmpty()) {
            val completed = dots.count { it.completed && !it.isOverflow }
            val total = info?.taskCount ?: dots.size
            append(", $completed of $total tasks completed")
        }
        if (isSelected) append(", selected")
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .then(if (isToday) Modifier.pulseOnChange(info?.logged) else Modifier)
            .clip(shape)
            .drawBehind {
                if (parsedStripes.isEmpty()) return@drawBehind
                val stripeWidth = size.width / parsedStripes.size
                parsedStripes.forEachIndexed { i, (color, intensity) ->
                    val alpha = when {
                        isSelected && intensity == 2 -> 0.30f
                        isSelected && intensity == 1 -> 0.16f
                        intensity == 2 -> 0.22f
                        intensity == 1 -> 0.10f
                        else -> 0f
                    }
                    drawRect(
                        color = color.copy(alpha = alpha),
                        topLeft = Offset(stripeWidth * i, 0f),
                        size = Size(stripeWidth, size.height),
                    )
                }
            }
            .then(
                if (isToday && !isSelected) Modifier.border(1.5.dp, dayColor, shape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = dayLabel },
    ) {
        // Day number
        Text(
            text = dayNum.toString(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isSelected -> dayColor
                isToday -> dayColor
                else -> MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.align(Alignment.Center),
        )

        // Task dots row at bottom
        if (dots.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dots.forEach { dot ->
                    val dotColor = dot.color?.let { hex ->
                        try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { null }
                    } ?: onSurfaceVariant
                    val dotSize = if (dot.isOverflow) 2.dp else 4.dp

                    if (dot.isOverflow) {
                        Box(
                            modifier = Modifier
                                .size(dotSize)
                                .background(onSurfaceVariant, CircleShape),
                        )
                    } else if (dot.completed) {
                        Box(
                            modifier = Modifier
                                .size(dotSize)
                                .background(dotColor, CircleShape),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(dotSize)
                                .border(1.dp, dotColor, CircleShape),
                        )
                    }
                }
            }
        }
    }
}
```

- [ ] **Step 3: Clean up unused code in CalendarGrid.kt**

Remove the `Brush` import if no longer used. Remove any references to `goalColors` or the old `hasActivity` / `bgModifier` logic that was replaced.

- [ ] **Step 4: Verify build compiles**

Run: `./gradlew compileReleaseKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```
feat: calendar day cells with intensity stripes and task dots
```

---

## Task 4: Final Verification and Cleanup

**Files:**
- All modified files

- [ ] **Step 1: Full build verification**

Run: `./gradlew compileReleaseKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Search for any remaining references to removed fields**

Grep for `goalColors` across the codebase to ensure no references remain:

```bash
grep -r "goalColors" app/src/main/java/
```

Expected: No matches (or only in unrelated files).

- [ ] **Step 3: Verify CalendarScreen still passes accentColor correctly**

Read `CalendarScreen.kt` and confirm the `accentColor` parameter on `CalendarGrid` is still wired to the selected project's color (or theme primary for "All"). No changes needed if it already works this way.

- [ ] **Step 4: Commit any cleanup**

```
chore: remove stale goalColors references
```
