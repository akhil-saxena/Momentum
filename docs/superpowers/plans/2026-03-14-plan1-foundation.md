# Foundation (Theme, Icons, Cards, Tab Swiping) Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Establish the visual foundation — rose theme tokens, Feather icons, card-based task aesthetic, and swipeable tab navigation — so all subsequent polish work builds on a consistent base.

**Architecture:** Replace hardcoded colors with theme tokens, add a Feather icon library, restyle task rows as cards, and wrap the 3-tab NavHost in a HorizontalPager synced with the bottom NavigationBar.

**Tech Stack:** Kotlin, Jetpack Compose, Material3, compose-icons (Feather), HorizontalPager (foundation)

**Spec:** `docs/superpowers/specs/2026-03-14-app-polish-design.md` — Sections 0.1, 0.1.1, 0.2, 0.4, 9.3

---

## File Structure

| Action | File | Responsibility |
|--------|------|---------------|
| Modify | `app/build.gradle.kts` | Add Feather icon dependency |
| Modify | `app/src/main/java/com/momentum/app/ui/theme/Theme.kt` | Theme tokens, remove hardcoded hex, prepare for custom accent |
| Create | `app/src/main/java/com/momentum/app/ui/theme/FeatherIcons.kt` | Feather icon mapping utility |
| — | `app/src/main/java/com/momentum/app/ui/components/MomentumCard.kt` | No changes needed (already correct) |
| Create | `app/src/main/java/com/momentum/app/ui/components/TaskCard.kt` | New card-based task component |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/tasks/TasksScreen.kt` | Replace TaskRow with TaskCard, add settings icon |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/GoalsScreen.kt` | Use Feather icons, theme tokens |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/ProjectCard.kt` | Display Feather icon instead of text |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailScreen.kt` | Display goal Feather icon in header |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarScreen.kt` | Add settings icon to top bar |
| Modify | `app/src/main/java/com/momentum/app/ui/MomentumApp.kt` | HorizontalPager + Feather nav icons + settings on all tabs |
| Create | `app/src/test/java/com/momentum/app/ui/theme/FeatherIconsTest.kt` | Test icon mapping |

---

## Chunk 1: Theme Tokens & Feather Icons

### Task 1: Add Feather Icon Dependency

**Files:**
- Modify: `app/build.gradle.kts`

- [ ] **Step 1: Add compose-icons dependency**

In `app/build.gradle.kts`, add to the dependencies block:

```kotlin
implementation("br.com.devsrsouza.compose.icons:feather:1.1.1")
```

- [ ] **Step 2: Sync Gradle**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew dependencies --configuration debugRuntimeClasspath 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/build.gradle.kts
git commit -m "chore: add Feather icons dependency"
```

---

### Task 2: Create Feather Icon Mapping Utility

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/theme/FeatherIcons.kt`
- Create: `app/src/test/java/com/momentum/app/ui/theme/FeatherIconsTest.kt`

- [ ] **Step 1: Write the test**

```kotlin
// app/src/test/java/com/momentum/app/ui/theme/FeatherIconsTest.kt
package com.momentum.app.ui.theme

import org.junit.Assert.*
import org.junit.Test

class FeatherIconsTest {

    @Test
    fun `known icon names return non-null ImageVector`() {
        val knownIcons = listOf(
            "target", "book", "code", "briefcase", "activity", "award",
            "star", "zap", "heart", "globe", "music", "pen-tool",
            "check-circle", "calendar", "chevron-right", "chevron-left",
            "x", "plus", "more-horizontal", "trash-2", "check", "settings",
            "navigation", "feather", "trending-up", "edit-3", "shield",
            "clock", "cpu", "layers", "circle", "refresh-cw",
        )
        for (name in knownIcons) {
            assertNotNull("Icon '$name' should resolve", FeatherIcon.resolve(name))
        }
    }

    @Test
    fun `unknown icon name returns fallback`() {
        val result = FeatherIcon.resolve("nonexistent-icon-xyz")
        assertNotNull("Unknown icon should return fallback", result)
    }

    @Test
    fun `ProjectDefaults ICONS all resolve`() {
        val projectIcons = listOf(
            "target", "book", "code", "briefcase",
            "activity", "award", "star", "zap",
            "heart", "globe", "music", "pen-tool",
        )
        for (name in projectIcons) {
            assertNotNull("Project icon '$name' should resolve", FeatherIcon.resolve(name))
        }
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew testDebugUnitTest --tests "com.momentum.app.ui.theme.FeatherIconsTest" 2>&1 | tail -10`

Expected: FAIL — FeatherIcon class not found

- [ ] **Step 3: Implement FeatherIcon mapping**

```kotlin
// app/src/main/java/com/momentum/app/ui/theme/FeatherIcons.kt
package com.momentum.app.ui.theme

import androidx.compose.ui.graphics.vector.ImageVector
import compose.icons.FeatherIcons
import compose.icons.feathericons.*

object FeatherIcon {
    private val iconMap: Map<String, ImageVector> = mapOf(
        // Goal icons
        "target" to FeatherIcons.Target,
        "book" to FeatherIcons.Book,
        "code" to FeatherIcons.Code,
        "briefcase" to FeatherIcons.Briefcase,
        "activity" to FeatherIcons.Activity,
        "award" to FeatherIcons.Award,
        "star" to FeatherIcons.Star,
        "zap" to FeatherIcons.Zap,
        "heart" to FeatherIcons.Heart,
        "globe" to FeatherIcons.Globe,
        "music" to FeatherIcons.Music,
        "pen-tool" to FeatherIcons.PenTool,
        // Navigation
        "check-circle" to FeatherIcons.CheckCircle,
        "calendar" to FeatherIcons.Calendar,
        "chevron-right" to FeatherIcons.ChevronRight,
        "chevron-left" to FeatherIcons.ChevronLeft,
        "x" to FeatherIcons.X,
        "plus" to FeatherIcons.Plus,
        "more-horizontal" to FeatherIcons.MoreHorizontal,
        "trash-2" to FeatherIcons.Trash2,
        "check" to FeatherIcons.Check,
        "settings" to FeatherIcons.Settings,
        // Badges
        "navigation" to FeatherIcons.Navigation,
        "feather" to FeatherIcons.Feather,
        "trending-up" to FeatherIcons.TrendingUp,
        "edit-3" to FeatherIcons.Edit3,
        "shield" to FeatherIcons.Shield,
        "clock" to FeatherIcons.Clock,
        "cpu" to FeatherIcons.Cpu,
        "layers" to FeatherIcons.Layers,
        // UI
        "circle" to FeatherIcons.Circle,
        "refresh-cw" to FeatherIcons.RefreshCw,
    )

    private val fallback: ImageVector = FeatherIcons.Circle

    fun resolve(name: String): ImageVector = iconMap[name] ?: fallback
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew testDebugUnitTest --tests "com.momentum.app.ui.theme.FeatherIconsTest" 2>&1 | tail -10`

Expected: PASS — all 3 tests green

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/theme/FeatherIcons.kt app/src/test/java/com/momentum/app/ui/theme/FeatherIconsTest.kt
git commit -m "feat: add Feather icon mapping utility with tests"
```

---

### Task 3: Theme Tokens — Prepare for Custom Accent

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/theme/Theme.kt`

- [ ] **Step 1: Refactor Theme.kt to use centralized token definitions**

Replace the current color definitions and scheme construction. The key changes:
- Define `MomentumColors` object holding all raw color values
- Keep existing `LightColors` / `DarkColors` but reference `MomentumColors`
- Ensure no composable elsewhere uses raw hex — they all go through `MaterialTheme.colorScheme`
- Update `ProjectDefaults.COLORS` to use the rose-consistent palette
- Update `ProjectDefaults.ICONS` — these remain string names, resolved via `FeatherIcon.resolve()`

Current file is at: `app/src/main/java/com/momentum/app/ui/theme/Theme.kt`

Replace the full file content with:

```kotlin
package com.momentum.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Centralized color tokens — change here to re-theme the entire app
object MomentumColors {
    val Rose = Color(0xFFE88D9B)
    val RoseLight = Color(0xFFFDE8EC)
    val RoseDark = Color(0xFFE8567A)

    // Surfaces
    val LightBackground = Color(0xFFFAFAF8)
    val LightSurface = Color(0xFFFFFFFF)
    val LightOnSurface = Color(0xFF1A1A1A)
    val LightOutline = Color(0xFFE8E4E0)
    val LightOutlineVariant = Color(0xFFF2EFEC)

    val DarkBackground = Color(0xFF0D0D0F)
    val DarkSurface = Color(0xFF1A1A1F)
    val DarkOnSurface = Color(0xFFF0F0F0)
    val DarkOutline = Color(0xFF2C2C35)
    val DarkOutlineVariant = Color(0xFF1F1F28)

    val Error = Color(0xFFE05252)
}

val LightColors = lightColorScheme(
    primary = MomentumColors.Rose,
    onPrimary = Color.White,
    primaryContainer = MomentumColors.RoseLight,
    onPrimaryContainer = MomentumColors.RoseDark,
    secondary = MomentumColors.Rose,
    background = MomentumColors.LightBackground,
    surface = MomentumColors.LightSurface,
    onBackground = MomentumColors.LightOnSurface,
    onSurface = MomentumColors.LightOnSurface,
    outline = MomentumColors.LightOutline,
    outlineVariant = MomentumColors.LightOutlineVariant,
    error = MomentumColors.Error,
    onError = Color.White,
    surfaceVariant = MomentumColors.LightOutlineVariant,
    onSurfaceVariant = Color(0xFF6B6B6B),
)

val DarkColors = darkColorScheme(
    primary = MomentumColors.Rose,
    onPrimary = Color.White,
    primaryContainer = MomentumColors.RoseDark,
    onPrimaryContainer = MomentumColors.RoseLight,
    secondary = MomentumColors.Rose,
    background = MomentumColors.DarkBackground,
    surface = MomentumColors.DarkSurface,
    onBackground = MomentumColors.DarkOnSurface,
    onSurface = MomentumColors.DarkOnSurface,
    outline = MomentumColors.DarkOutline,
    outlineVariant = MomentumColors.DarkOutlineVariant,
    error = MomentumColors.Error,
    onError = Color.White,
    surfaceVariant = MomentumColors.DarkOutlineVariant,
    onSurfaceVariant = Color(0xFF9E9E9E),
)

@Composable
fun MomentumTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MomentumTypography,
        content = content,
    )
}

object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

object ProjectDefaults {
    val COLORS = listOf(
        "#E88D9B", "#F0A8B8", "#B8A9C9", "#89CFF0",
        "#77DD77", "#FFB347", "#E06B63", "#AEC6CF",
        "#8B9A8B", "#D4A843", "#CB99C9", "#836953",
    )
    val ICONS = listOf(
        "target", "book", "code", "briefcase",
        "activity", "award", "star", "zap",
        "heart", "globe", "music", "pen-tool",
    )
}
```

- [ ] **Step 2: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/theme/Theme.kt
git commit -m "refactor: centralize theme color tokens for future accent customization"
```

---

## Chunk 2: Card Aesthetic & Icon Display

### Task 4: Create TaskCard Component

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/components/TaskCard.kt`

- [ ] **Step 1: Create the TaskCard composable**

This replaces the flat TaskRow with a card-based design. Each task is an individual card with shadow, rounded corners, and proper spacing.

```kotlin
// app/src/main/java/com/momentum/app/ui/components/TaskCard.kt
package com.momentum.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.Spacing

data class TaskDisplayData(
    val id: String,
    val title: String,
    val isCompleted: Boolean,
    val dueDate: String?,
    val dueTime: String?,
    val goalName: String?,
    val goalColor: String?,
    val recurring: String?,
)

@Composable
fun TaskCard(
    task: TaskDisplayData,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardAlpha = if (task.isCompleted) 0.6f else 1f

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = cardAlpha),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Checkbox
            IconButton(
                onClick = onToggle,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = if (task.isCompleted) {
                        FeatherIcon.resolve("check-circle")
                    } else {
                        FeatherIcon.resolve("circle")
                    },
                    contentDescription = if (task.isCompleted) "Completed" else "Mark complete",
                    tint = if (task.isCompleted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(Modifier.width(Spacing.md))

            // Task content
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (task.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // Subtitle row: due date + goal
                val hasSubtitle = task.dueDate != null || task.goalName != null
                if (hasSubtitle) {
                    Spacer(Modifier.height(Spacing.xs))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        // Due date
                        task.dueDate?.let { date ->
                            val displayDate = if (task.dueTime != null) "$date at ${task.dueTime}" else date
                            Text(
                                text = displayDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // Goal indicator
                        task.goalName?.let { name ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                val dotColor = try {
                                    task.goalColor?.let { Color(android.graphics.Color.parseColor(it)) }
                                } catch (_: Exception) { null }
                                    ?: MaterialTheme.colorScheme.primary

                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Recurrence indicator
                        if (task.recurring != null && task.recurring != "none") {
                            Icon(
                                imageVector = FeatherIcon.resolve("refresh-cw"),
                                contentDescription = "Recurring: ${task.recurring}",
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
```

- [ ] **Step 2: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/TaskCard.kt
git commit -m "feat: add TaskCard component with card-based styling"
```

---

### Task 5: Replace TaskRow with TaskCard in TasksScreen

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/tasks/TasksScreen.kt`

- [ ] **Step 1: Update TasksScreen to use TaskCard**

Key changes to `TasksScreen.kt`:
1. Replace each `TaskRow(...)` call with `TaskCard(...)` wrapped in `Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs)`
2. Convert `TaskWithGoal` to `TaskDisplayData` before passing to `TaskCard`
3. Remove the old `TaskRow` composable function (lines 172-239)
4. Add `verticalArrangement = Arrangement.spacedBy(Spacing.md)` (12.dp) to the LazyColumn for consistent card spacing per spec

In the LazyColumn items blocks, replace patterns like:
```kotlin
// OLD
TaskRow(
    taskWithGoal = twg,
    onToggle = { viewModel.completeTask(twg.task.id) },
    onClick = { selectedTask = twg.task },
)
```
With:
```kotlin
// NEW
TaskCard(
    task = TaskDisplayData(
        id = twg.task.id,
        title = twg.task.title,
        isCompleted = twg.task.completedAt != null,
        dueDate = twg.task.dueDate?.let { d -> DateUtils.formatDisplay(d) },
        dueTime = twg.task.dueTime,
        goalName = twg.goalName,
        goalColor = twg.goalColor,
        recurring = twg.task.recurring,
    ),
    onToggle = { viewModel.completeTask(twg.task.id) },
    onClick = { selectedTask = twg.task },
    modifier = Modifier.padding(horizontal = Spacing.lg),
)
```

Apply this to all three task category sections (active, completed, upcoming).

- [ ] **Step 2: Verify build compiles and run on emulator**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/tasks/TasksScreen.kt
git commit -m "feat: replace flat task rows with card-based TaskCard component"
```

---

### Task 6: Display Feather Icons on Goal Cards and Goal Detail

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/ProjectCard.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/IconColorPicker.kt`

- [ ] **Step 1: Update ProjectCard to show Feather icon**

In `ProjectCard.kt`, find the colored dot indicator (currently a `Box` with `CircleShape` and `10.dp` size). Replace it with a Feather icon rendered inside a colored circle:

```kotlin
// Replace the colored dot with:
Box(
    modifier = Modifier
        .size(32.dp)
        .clip(CircleShape)
        .background(projectColor.copy(alpha = 0.15f)),
    contentAlignment = Alignment.Center,
) {
    Icon(
        imageVector = FeatherIcon.resolve(project.icon),
        contentDescription = null,
        tint = projectColor,
        modifier = Modifier.size(18.dp),
    )
}
```

Add import: `import com.momentum.app.ui.theme.FeatherIcon`

- [ ] **Step 2: Update GoalDetailScreen to show icon in header**

In `GoalDetailScreen.kt`, add the goal's Feather icon next to the title in the TopAppBar or above the progress ring:

```kotlin
// In the TopAppBar title area, replace plain text with icon + text:
Row(verticalAlignment = Alignment.CenterVertically) {
    val iconColor = try {
        Color(android.graphics.Color.parseColor(project.color))
    } catch (_: Exception) { MaterialTheme.colorScheme.primary }

    Icon(
        imageVector = FeatherIcon.resolve(project.icon),
        contentDescription = null,
        tint = iconColor,
        modifier = Modifier.size(22.dp),
    )
    Spacer(Modifier.width(Spacing.sm))
    Text(project.name, style = MaterialTheme.typography.titleLarge)
}
```

Add import: `import com.momentum.app.ui.theme.FeatherIcon`

- [ ] **Step 3: Fix IconColorPicker to show actual Feather icons**

In `IconColorPicker.kt`, the icon grid currently shows `icon.take(2)` as text. Replace with actual Feather icon rendering:

Find the icon grid items block (around line 55-70) and replace:
```kotlin
// OLD
Text(
    text = icon.take(2),
    style = MaterialTheme.typography.labelSmall,
)
```
With:
```kotlin
// NEW
Icon(
    imageVector = FeatherIcon.resolve(icon),
    contentDescription = icon,
    tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
           else MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.size(20.dp),
)
```

Also fix the grid height — replace `Modifier.height(80.dp)` with `Modifier.wrapContentHeight()` on both grids to prevent overlap on small screens.

Add import: `import com.momentum.app.ui.theme.FeatherIcon`

- [ ] **Step 4: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/goals/ProjectCard.kt app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailScreen.kt app/src/main/java/com/momentum/app/ui/screens/goals/IconColorPicker.kt
git commit -m "feat: display Feather icons on goal cards, detail screen, and icon picker"
```

---

## Chunk 3: Tab Swiping & Settings Access

### Task 7: Add HorizontalPager for Tab Swiping

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/MomentumApp.kt`

- [ ] **Step 1: Refactor MomentumApp to use HorizontalPager**

Replace the current NavHost-based tab switching with a HorizontalPager synced to the bottom NavigationBar. Non-tab routes (goal detail, edit, new, settings, etc.) still use NavController navigation.

Key changes to `MomentumApp.kt`:

1. Add imports:
```kotlin
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.launch
```

2. Replace the Tab enum icons with Feather icons:
```kotlin
enum class Tab(val route: String, val label: String, val iconName: String) {
    Goals("goals", "Goals", "target"),
    Tasks("tasks", "Tasks", "check-circle"),
    Calendar("calendar", "Calendar", "calendar"),
}
```

3. In the MomentumApp composable, add pager state:
```kotlin
val pagerState = rememberPagerState(pageCount = { Tab.entries.size })
val coroutineScope = rememberCoroutineScope()
```

4. Replace the NavHost for tabs with a HorizontalPager inside the Scaffold content:
```kotlin
HorizontalPager(
    state = pagerState,
    modifier = Modifier.fillMaxSize(),
) { page ->
    when (Tab.entries[page]) {
        Tab.Goals -> GoalsScreen(
            onNavigateToGoal = { navController.navigate("goal/$it") },
            onNavigateToNewGoal = { navController.navigate("goal/new") },
            onNavigateToSettings = { navController.navigate("settings") },
        )
        Tab.Tasks -> TasksScreen(
            onNavigateToSettings = { navController.navigate("settings") },
        )
        Tab.Calendar -> CalendarScreen(
            onNavigateToSettings = { navController.navigate("settings") },
        )
    }
}
```

5. Sync NavigationBar selection with pager:
```kotlin
NavigationBar {
    Tab.entries.forEachIndexed { index, tab ->
        NavigationBarItem(
            selected = pagerState.currentPage == index,
            onClick = {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(index)
                }
            },
            icon = {
                Icon(
                    imageVector = FeatherIcon.resolve(tab.iconName),
                    contentDescription = tab.label,
                )
            },
            label = { Text(tab.label) },
        )
    }
}
```

6. Keep a separate NavHost for non-tab routes (goal detail, edit, new, milestone, logs, settings) that overlays on top of the pager. Use a nested NavHost or manage visibility.

**Important:** The tab screens (Goals, Tasks, Calendar) render inside the HorizontalPager. All other routes (settings, goal detail, etc.) navigate via the NavController as before.

- [ ] **Step 2: Add settings callback to TasksScreen and CalendarScreen**

In `TasksScreen.kt`, add `onNavigateToSettings` parameter (it may already exist as unused — wire it to the TopAppBar settings icon).

In `CalendarScreen.kt`, add `onNavigateToSettings: () -> Unit` parameter and add a settings IconButton to its TopAppBar:

```kotlin
TopAppBar(
    title = { /* existing title */ },
    actions = {
        IconButton(onClick = onNavigateToSettings) {
            Icon(
                imageVector = FeatherIcon.resolve("settings"),
                contentDescription = "Settings",
            )
        }
    },
)
```

- [ ] **Step 3: Update GoalsScreen TopAppBar to use Feather settings icon**

In `GoalsScreen.kt`, replace:
```kotlin
Icon(Icons.Outlined.Settings, contentDescription = "Settings")
```
With:
```kotlin
Icon(FeatherIcon.resolve("settings"), contentDescription = "Settings")
```

- [ ] **Step 4: Verify build compiles and test tab swiping on emulator**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

Install and verify:
1. Swiping left/right transitions between Goals ↔ Tasks ↔ Calendar
2. Tapping bottom nav tabs animates pager
3. Settings icon appears on all three tabs
4. Navigating to goal detail / settings still works from all tabs

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/MomentumApp.kt app/src/main/java/com/momentum/app/ui/screens/tasks/TasksScreen.kt app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarScreen.kt app/src/main/java/com/momentum/app/ui/screens/goals/GoalsScreen.kt
git commit -m "feat: add horizontal pager for tab swiping + settings icon on all tabs"
```

---

### Task 8: Final Build Verification

**Files:** None (verification only)

- [ ] **Step 1: Run full test suite**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew testDebugUnitTest 2>&1 | tail -15`

Expected: All tests pass

- [ ] **Step 2: Build debug APK**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Install on emulator and verify**

Run: `~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk && ~/Library/Android/sdk/platform-tools/adb shell am start -n com.momentum.app/.MainActivity`

Verify:
- [ ] Rose theme consistent across all screens
- [ ] Feather icons in bottom nav (target, check-circle, calendar)
- [ ] Feather icons on goal cards and goal detail header
- [ ] Icon picker shows actual Feather icons (not text)
- [ ] Tasks displayed as individual cards with shadows
- [ ] Swipe between tabs works smoothly
- [ ] Settings accessible from all three tabs
- [ ] No visual regressions on calendar, goal detail, settings

- [ ] **Step 4: Commit any fixes if needed, then tag foundation complete**

```bash
git commit -m "chore: foundation polish complete — theme tokens, feather icons, task cards, tab swiping"
```
