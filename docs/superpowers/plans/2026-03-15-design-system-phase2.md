# Design System Phase 2: Screen Migration Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Apply the design system composables (created in Phase 1) to every screen in the app, replacing all raw Material3 components and hardcoded design values with Momentum design tokens and shared composables.

**Architecture:** Phase 1 created: `Tokens.kt` (Radius, Elevation, IconSize, ComponentSize, Anim), MomentumTextField, MomentumButton, MomentumOutlinedButton, MomentumTextButton, MomentumIconButton, MomentumCard (updated), MomentumMiniCard, MomentumBottomSheet (updated), MomentumChip, MomentumDialog, MomentumSectionHeader, MomentumDivider, CollapsibleSection, EmptyState (updated). Phase 2 now migrates every screen file to use those components exclusively.

**Tech Stack:** Kotlin, Jetpack Compose, Material3, Hilt

**Spec:** `docs/superpowers/specs/2026-03-15-design-system.md` — Sections 3-5 (Application Rules + Migration Strategy)

**Depends on:** Phase 1 (Tokens + Composables) — all shared composables and tokens must exist before this plan runs.

---

## File Structure

| Action | File | Responsibility |
|--------|------|---------------|
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/GoalsScreen.kt` | Replace Button, AlertDialog, IconButton, hardcoded shapes/sizes, add animateItem |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/ProjectCard.kt` | Replace IconButton, hardcoded sizes, use tokens |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailScreen.kt` | Replace 9x OutlinedTextField, 2x AlertDialog, 5x Button, Card → MomentumMiniCard, HorizontalDivider → MomentumDivider, hardcoded shapes/sizes, add animateItem |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/NewGoalScreen.kt` | Replace 3x OutlinedTextField, 10x FilterChip, Button, AlertDialog, IconButton, OutlinedButton, hardcoded shapes, add keyboard handling |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/EditGoalScreen.kt` | Replace 2x OutlinedTextField, 10x FilterChip, Button, AlertDialog, 2x OutlinedButton, IconButton, HorizontalDivider, hardcoded shapes, add keyboard handling |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/SmartLogModal.kt` | Replace 2x OutlinedTextField, Button, hardcoded shapes, add keyboard handling |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/ProgressRing.kt` | Replace hardcoded sizes with ComponentSize tokens |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/TimerWidget.kt` | Replace OutlinedButton, Button, IconButton, hardcoded shapes/sizes |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/IconColorPicker.kt` | Replace hardcoded sizes/spacing with tokens |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/AddMilestoneScreen.kt` | Replace 3x OutlinedTextField, 2x FilterChip, Button, IconButton, OutlinedButton, hardcoded shapes, add keyboard handling |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/tasks/TasksScreen.kt` | Replace AlertDialog, IconButton, hardcoded shapes/sizes, use CollapsibleSection, add animateItem |
| Modify | `app/src/main/java/com/momentum/app/ui/components/TaskCard.kt` | Replace Card shape/elevation, IconButton, hardcoded sizes with tokens |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/tasks/QuickTaskSheet.kt` | Replace 2x OutlinedTextField, 9x FilterChip, Button, hardcoded shapes, add keyboard handling |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/tasks/TaskDetailSheet.kt` | Replace 2x OutlinedTextField, 10x FilterChip, Button, OutlinedButton, 3x AlertDialog, hardcoded shapes, add keyboard handling |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarScreen.kt` | Replace 2x IconButton, hardcoded spacing with tokens |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarGrid.kt` | Replace hardcoded sizes with tokens |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/calendar/DayDetailSheet.kt` | Replace Button, TextButton, hardcoded shapes |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/logs/LogHistoryScreen.kt` | Replace Card → MomentumMiniCard, IconButton, hardcoded shapes/sizes, add animateItem |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/logs/EditLogModal.kt` | Replace 2x OutlinedTextField, Button, hardcoded shapes, add keyboard handling |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/settings/SettingsScreen.kt` | Replace SettingsCard → use tokens, 3x AlertDialog, IconButton, 7x HorizontalDivider, hardcoded shapes/sizes |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/settings/BackupSheet.kt` | Replace 2x OutlinedButton, hardcoded shapes |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/settings/DriveBackupSheet.kt` | Replace Button, OutlinedButton, TextButton, hardcoded shapes |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/settings/RestorePickerSheet.kt` | Replace AlertDialog, Card, hardcoded sizes |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/settings/TermsScreen.kt` | Replace IconButton, hardcoded spacing with tokens |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/settings/PrivacyScreen.kt` | Replace IconButton, hardcoded spacing with tokens |
| Modify | `app/src/main/java/com/momentum/app/ui/QuickLogActivity.kt` | Replace OutlinedTextField, Button, TextButton, Card, hardcoded shapes |
| Modify | `app/src/main/java/com/momentum/app/ui/MomentumApp.kt` | Replace hardcoded elevation with token |
| Modify | `app/src/main/java/com/momentum/app/ui/components/ChipRow.kt` | Replace FilterChip → MomentumChip internally |

---

## Global Replacement Patterns

These are the universal find-replace patterns used across all tasks. Each task lists which patterns apply.

### Pattern A: OutlinedTextField → MomentumTextField
**Remove:**
```kotlin
OutlinedTextField(
    value = ...,
    onValueChange = ...,
    label = { Text("...") },
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = Color.Transparent,
    ),
    singleLine = true,
    ...
)
```
**Replace with:**
```kotlin
MomentumTextField(
    value = ...,
    onValueChange = ...,
    label = "...",
    modifier = Modifier.fillMaxWidth(),
    singleLine = true,
    ...
)
```
**Import add:** `com.momentum.app.ui.components.MomentumTextField`
**Import remove:** `OutlinedTextFieldDefaults` (if no other usages), `RoundedCornerShape` (if no other usages)

### Pattern B: Button → MomentumButton
**Remove:**
```kotlin
Button(
    onClick = { ... },
    modifier = Modifier.fillMaxWidth().height(48.dp),
    shape = RoundedCornerShape(24.dp),
    colors = ButtonDefaults.buttonColors(containerColor = ...),
) {
    Text("...", fontWeight = FontWeight.SemiBold)
}
```
**Replace with:**
```kotlin
MomentumButton(
    text = "...",
    onClick = { ... },
    modifier = Modifier.fillMaxWidth(),
)
```
Note: When the button has a custom `containerColor` (like `projectColor` or `accentColor`), keep the color by wrapping — but Phase 1's MomentumButton should accept an optional `containerColor` parameter. If it does not, use `colors` parameter. For this plan, assume MomentumButton accepts an optional `containerColor` parameter.
**Import add:** `com.momentum.app.ui.components.MomentumButton`

### Pattern C: FilterChip → MomentumChip
**Remove:**
```kotlin
FilterChip(
    selected = ...,
    onClick = { ... },
    label = { Text("...", fontSize = 13.sp, fontWeight = FontWeight.Medium) },
    colors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.primary,
        containerColor = MaterialTheme.colorScheme.outlineVariant,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ),
    shape = RoundedCornerShape(20.dp),
)
```
**Replace with:**
```kotlin
MomentumChip(
    selected = ...,
    onClick = { ... },
    label = "...",
)
```
**Import add:** `com.momentum.app.ui.components.MomentumChip`
**Import remove:** `FilterChipDefaults` (if no other usages)

### Pattern D: AlertDialog → MomentumDialog
**Remove:**
```kotlin
AlertDialog(
    onDismissRequest = { ... },
    title = { Text("...") },
    text = { Text("...") },
    confirmButton = {
        TextButton(onClick = { ... }) { Text("...") }
    },
    dismissButton = {
        TextButton(onClick = { ... }) { Text("...") }
    },
)
```
**Replace with:**
```kotlin
MomentumDialog(
    title = "...",
    text = "...",
    confirmText = "...",
    dismissText = "...",
    onConfirm = { ... },
    onDismiss = { ... },
)
```
For danger dialogs (error-colored confirm): add `isDanger = true`.
**Import add:** `com.momentum.app.ui.components.MomentumDialog`

### Pattern E: IconButton → MomentumIconButton
**Remove:**
```kotlin
IconButton(onClick = { ... }) {
    Icon(FeatherIcon.resolve("..."), contentDescription = "...")
}
```
**Replace with:**
```kotlin
MomentumIconButton(
    icon = FeatherIcon.resolve("..."),
    onClick = { ... },
    contentDescription = "...",
)
```
**Import add:** `com.momentum.app.ui.components.MomentumIconButton`

### Pattern F: OutlinedButton → MomentumOutlinedButton
**Remove:**
```kotlin
OutlinedButton(
    onClick = { ... },
    modifier = Modifier.fillMaxWidth().height(48.dp),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
) {
    Text("...", fontWeight = FontWeight.SemiBold)
}
```
**Replace with:**
```kotlin
MomentumOutlinedButton(
    text = "...",
    onClick = { ... },
    modifier = Modifier.fillMaxWidth(),
)
```
**Import add:** `com.momentum.app.ui.components.MomentumOutlinedButton`

### Pattern G: TextButton → MomentumTextButton
**Remove:**
```kotlin
TextButton(onClick = { ... }) { Text("...") }
```
**Replace with:**
```kotlin
MomentumTextButton(text = "...", onClick = { ... })
```
**Import add:** `com.momentum.app.ui.components.MomentumTextButton`

### Pattern H: HorizontalDivider → MomentumDivider
**Remove:**
```kotlin
HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
```
**Replace with:**
```kotlin
MomentumDivider()
```
For thin dividers inside cards (0.5dp, no vertical padding):
```kotlin
MomentumDivider(withPadding = false)
```
**Import add:** `com.momentum.app.ui.components.MomentumDivider`

### Pattern I: Card (mini card pattern) → MomentumMiniCard
**Remove:**
```kotlin
Card(
    modifier = Modifier.fillMaxWidth().clickable { ... },
    shape = RoundedCornerShape(12.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
) { ... }
```
**Replace with:**
```kotlin
MomentumMiniCard(
    modifier = Modifier.fillMaxWidth(),
    onClick = { ... },
) { ... }
```
**Import add:** `com.momentum.app.ui.components.MomentumMiniCard`

### Pattern J: Hardcoded values → Tokens
```
RoundedCornerShape(8.dp)  → RoundedCornerShape(Radius.sm)
RoundedCornerShape(12.dp) → RoundedCornerShape(Radius.md)
RoundedCornerShape(16.dp) → RoundedCornerShape(Radius.lg)
RoundedCornerShape(20.dp) → RoundedCornerShape(Radius.xl)
RoundedCornerShape(24.dp) → RoundedCornerShape(Radius.xxl)
elevation = 1.dp          → elevation = Elevation.miniCard
elevation = 4.dp          → elevation = Elevation.card
elevation = 8.dp          → elevation = Elevation.sheet
Modifier.size(12.dp)      → Modifier.size(IconSize.xs)    (on icons)
Modifier.size(16.dp)      → Modifier.size(IconSize.sm)    (on icons)
Modifier.size(20.dp)      → Modifier.size(IconSize.md)    (on icons)
Modifier.size(24.dp)      → Modifier.size(IconSize.lg)    (on icons)
Modifier.size(28.dp)      → Modifier.size(IconSize.xl)    (on icons)
Modifier.size(32.dp)      → Modifier.size(IconSize.xxl)   (on icons)
.height(48.dp) (buttons)  → (handled by MomentumButton)
tween(300)                → tween(Anim.normal)
tween(150)                → tween(Anim.fast)
tween(500)                → tween(Anim.slow)
padding(16.dp)            → padding(Spacing.lg)
padding(12.dp)            → padding(Spacing.md)
padding(8.dp)             → padding(Spacing.sm)
padding(4.dp)             → padding(Spacing.xs)
padding(24.dp)            → padding(Spacing.xxl)
padding(32.dp)            → padding(Spacing.xxxl)
spacedBy(8.dp)            → spacedBy(Spacing.sm)
spacedBy(12.dp)           → spacedBy(Spacing.md)
spacedBy(16.dp)           → spacedBy(Spacing.lg)
.size(40.dp) (goal icon)  → .size(ComponentSize.goalIconSize)
.size(20.dp) (inner icon) → .size(ComponentSize.goalIconInnerSize)
```
**Import add:** `com.momentum.app.ui.theme.Radius`, `com.momentum.app.ui.theme.Elevation`, `com.momentum.app.ui.theme.IconSize`, `com.momentum.app.ui.theme.ComponentSize`, `com.momentum.app.ui.theme.Anim` (as needed)

---

## Task 1: GoalsScreen + ProjectCard

### Files
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/GoalsScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/ProjectCard.kt`

### GoalsScreen.kt Changes

- [ ] **Step 1: Replace IconButton in TopAppBar actions (line 71) with MomentumIconButton — Pattern E**

```kotlin
// OLD (line 71-73)
IconButton(onClick = onNavigateToSettings) {
    Icon(FeatherIcon.resolve("settings"), contentDescription = "Settings")
}

// NEW
MomentumIconButton(
    icon = FeatherIcon.resolve("settings"),
    onClick = onNavigateToSettings,
    contentDescription = "Settings",
)
```

- [ ] **Step 2: Replace hardcoded spacing values with Spacing tokens — Pattern J**

```kotlin
// OLD (line 98)
contentPadding = PaddingValues(vertical = 16.dp),
verticalArrangement = Arrangement.spacedBy(12.dp),
// NEW
contentPadding = PaddingValues(vertical = Spacing.lg),
verticalArrangement = Arrangement.spacedBy(Spacing.md),
```

```kotlin
// OLD (line 109)
modifier = Modifier.padding(horizontal = 16.dp),
// NEW
modifier = Modifier.padding(horizontal = Spacing.lg),
```

- [ ] **Step 3: Replace empty state icon size with IconSize token (line 139)**

```kotlin
// OLD
modifier = Modifier.size(32.dp),
// NEW
modifier = Modifier.size(IconSize.xxl),
```

- [ ] **Step 4: Replace empty state hardcoded spacing (lines 130-132, 154, 157-158, 172)**

```kotlin
// OLD (line 131-132)
.fillMaxWidth()
.padding(16.dp),
// NEW
.fillMaxWidth()
.padding(Spacing.lg),

// OLD (line 133-134)
horizontalAlignment = Alignment.CenterHorizontally,
verticalArrangement = Arrangement.spacedBy(8.dp),
// NEW
horizontalAlignment = Alignment.CenterHorizontally,
verticalArrangement = Arrangement.spacedBy(Spacing.sm),

// OLD (line 154)
Spacer(modifier = Modifier.height(12.dp))
// NEW
Spacer(modifier = Modifier.height(Spacing.md))

// OLD (line 157-158)
horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
verticalArrangement = Arrangement.spacedBy(8.dp),
// NEW
horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
verticalArrangement = Arrangement.spacedBy(Spacing.sm),

// OLD (line 172)
Spacer(modifier = Modifier.height(8.dp))
// NEW
Spacer(modifier = Modifier.height(Spacing.sm))
```

- [ ] **Step 5: Replace Button → MomentumButton — Pattern B (lines 174-180)**

```kotlin
// OLD
Button(
    onClick = { onNavigateToNewGoal("goal/new") },
    modifier = Modifier.height(48.dp),
    shape = RoundedCornerShape(24.dp),
) {
    Text("Create Your First Goal", fontWeight = FontWeight.SemiBold)
}

// NEW
MomentumButton(
    text = "Create Your First Goal",
    onClick = { onNavigateToNewGoal("goal/new") },
)
```

- [ ] **Step 6: Add animateItem() to LazyColumn items (lines 184, 102-123)**

On the `items(projects, ...)` block, add `Modifier.animateItem()` to the ProjectCard modifier:
```kotlin
// OLD (line 209)
modifier = Modifier.padding(horizontal = 16.dp),
// NEW
modifier = Modifier.animateItem().padding(horizontal = Spacing.lg),
```

- [ ] **Step 7: Replace AlertDialog → MomentumDialog — Pattern D (lines 219-243)**

```kotlin
// OLD
if (showDeleteDialog && projectToDelete != null) {
    AlertDialog(
        onDismissRequest = { ... },
        title = { Text("Delete Goal") },
        text = { Text("Delete '${projectToDelete!!.project.name}' and all its logs? This can't be undone.") },
        confirmButton = {
            TextButton(
                onClick = { ... },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Delete") }
        },
        dismissButton = {
            TextButton(onClick = { ... }) { Text("Cancel") }
        },
    )
}

// NEW
if (showDeleteDialog && projectToDelete != null) {
    MomentumDialog(
        title = "Delete Goal",
        text = "Delete '${projectToDelete!!.project.name}' and all its logs? This can't be undone.",
        confirmText = "Delete",
        dismissText = "Cancel",
        onConfirm = {
            viewModel.deleteProject(projectToDelete!!.project.id)
            showDeleteDialog = false
            projectToDelete = null
        },
        onDismiss = {
            showDeleteDialog = false
            projectToDelete = null
        },
        isDanger = true,
    )
}
```

- [ ] **Step 8: Update imports**

Add:
```kotlin
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
```
Remove (if no longer used):
```kotlin
import androidx.compose.foundation.shape.RoundedCornerShape
```

### ProjectCard.kt Changes

- [ ] **Step 9: Replace IconButton in ProjectMenu (line 130-134) with MomentumIconButton — Pattern E**

```kotlin
// OLD
IconButton(onClick = { expanded = true }) {
    Icon(
        Icons.Default.MoreVert,
        contentDescription = "Menu",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

// NEW
MomentumIconButton(
    icon = Icons.Default.MoreVert,
    onClick = { expanded = true },
    contentDescription = "Menu",
    tint = MaterialTheme.colorScheme.onSurfaceVariant,
)
```

- [ ] **Step 10: Replace hardcoded icon sizes in ProjectCard with tokens — Pattern J**

```kotlin
// OLD (line 62) — icon circle size
.size(32.dp)
// NEW
.size(IconSize.xxl)

// OLD (line 70) — inner icon
Modifier.size(18.dp),
// NEW
Modifier.size(IconSize.sm),
```

- [ ] **Step 11: Replace hardcoded spacing with Spacing tokens**

```kotlin
// OLD (line 73)
Spacer(Modifier.width(8.dp))
// NEW
Spacer(Modifier.width(Spacing.sm))

// OLD (line 83)
Spacer(Modifier.height(12.dp))
// NEW
Spacer(Modifier.height(Spacing.md))

// OLD (line 90)
Spacer(Modifier.height(8.dp))
// NEW
Spacer(Modifier.height(Spacing.sm))

// OLD (line 115)
Spacer(Modifier.height(4.dp))
// NEW
Spacer(Modifier.height(Spacing.xs))
```

- [ ] **Step 12: Update ProjectCard imports**

Add:
```kotlin
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
```

### Build + Commit

- [ ] **Step 13: Build**
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 14: Commit**
```bash
git add -A && git commit -m "design-system: migrate GoalsScreen + ProjectCard to shared composables and tokens"
```

---

## Task 2: GoalDetailScreen (biggest single file)

### Files
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailScreen.kt`

- [ ] **Step 1: Replace 3x IconButton in TopAppBar with MomentumIconButton — Pattern E (lines 112-119)**

Back button (line 112-114):
```kotlin
// NEW
MomentumIconButton(
    icon = Icons.AutoMirrored.Filled.ArrowBack,
    onClick = onNavigateBack,
    contentDescription = "Back",
)
```

Edit button (line 117-119):
```kotlin
// NEW
MomentumIconButton(
    icon = Icons.Outlined.Edit,
    onClick = { onNavigateToEdit(p.id) },
    contentDescription = "Edit",
)
```

Add task button (line 353-358):
```kotlin
// OLD
IconButton(onClick = { showCreateTaskDialog = true }) {
    Icon(Icons.Default.Add, contentDescription = "Add Task", tint = projectColor)
}
// NEW
MomentumIconButton(
    icon = Icons.Default.Add,
    onClick = { showCreateTaskDialog = true },
    contentDescription = "Add Task",
    tint = projectColor,
)
```

- [ ] **Step 2: Replace header icon size with tokens (line 106)**

```kotlin
// OLD
modifier = Modifier.size(22.dp),
// NEW
modifier = Modifier.size(IconSize.lg),
```

- [ ] **Step 3: Replace spacing values throughout with Spacing tokens — Pattern J**

Key replacements:
```
Spacer(Modifier.width(8.dp))   → Spacer(Modifier.width(Spacing.sm))
Spacer(Modifier.height(8.dp))  → Spacer(Modifier.height(Spacing.sm))
Spacer(Modifier.height(12.dp)) → Spacer(Modifier.height(Spacing.md))
Spacer(Modifier.width(10.dp))  → Spacer(Modifier.width(Spacing.sm))   // close enough
PaddingValues(16.dp)            → PaddingValues(Spacing.lg)
Arrangement.spacedBy(8.dp)     → Arrangement.spacedBy(Spacing.sm)
Arrangement.spacedBy(12.dp)    → Arrangement.spacedBy(Spacing.md)
padding(horizontal = 12.dp, vertical = 10.dp) → padding(horizontal = ComponentSize.miniCardPaddingH, vertical = ComponentSize.miniCardPaddingV)
padding(12.dp)                  → padding(Spacing.md)
```

- [ ] **Step 4: Replace "Log Progress" Button → MomentumButton — Pattern B (lines 160-168)**

```kotlin
// OLD
Button(
    onClick = { showLogModal = true },
    modifier = Modifier.fillMaxWidth().height(48.dp),
    shape = RoundedCornerShape(24.dp),
    colors = ButtonDefaults.buttonColors(containerColor = projectColor),
) {
    Text("Log Progress", fontWeight = FontWeight.SemiBold)
}

// NEW
MomentumButton(
    text = "Log Progress",
    onClick = { showLogModal = true },
    modifier = Modifier.fillMaxWidth(),
    containerColor = projectColor,
)
```

- [ ] **Step 5: Replace 5x HorizontalDivider → MomentumDivider — Pattern H (lines 173, 188, 228, 265, 341)**

```kotlin
// OLD
HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
// NEW
MomentumDivider()
```

- [ ] **Step 6: Replace section headers with MomentumSectionHeader (lines 193, 233, 276, 352)**

```kotlin
// OLD (line 193)
Text("Milestones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
// NEW
MomentumSectionHeader(title = "Milestones")
```

```kotlin
// OLD (line 233)
Text("Badges", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
// NEW
MomentumSectionHeader(title = "Badges")
```

Recent Logs header with action (lines 271-283):
```kotlin
// OLD
Row(...) {
    Text("Recent Logs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    if (recentLogs.isNotEmpty()) {
        TextButton(onClick = { onNavigateToLogs(p.id) }) {
            Text("View All", style = MaterialTheme.typography.labelSmall)
        }
    }
}
// NEW
MomentumSectionHeader(
    title = "Recent Logs",
    action = if (recentLogs.isNotEmpty()) {
        { MomentumTextButton(text = "View All", onClick = { onNavigateToLogs(p.id) }) }
    } else null,
)
```

Tasks header with add button (lines 347-361):
```kotlin
// OLD
Row(...) {
    Text("Tasks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    IconButton(onClick = { showCreateTaskDialog = true }) {
        Icon(Icons.Default.Add, contentDescription = "Add Task", tint = projectColor)
    }
}
// NEW
MomentumSectionHeader(
    title = "Tasks",
    action = {
        MomentumIconButton(
            icon = Icons.Default.Add,
            onClick = { showCreateTaskDialog = true },
            contentDescription = "Add Task",
            tint = projectColor,
        )
    },
)
```

- [ ] **Step 7: Replace recent log Card → MomentumMiniCard — Pattern I (lines 286-322)**

```kotlin
// OLD
Card(
    modifier = Modifier.fillMaxWidth().clickable { editingLog = log },
    shape = RoundedCornerShape(12.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), ...) { ... }
}

// NEW
MomentumMiniCard(
    modifier = Modifier.fillMaxWidth(),
    onClick = { editingLog = log },
) {
    Row(modifier = Modifier.fillMaxWidth(), ...) { ... }
}
```

- [ ] **Step 8: Replace task Card → MomentumMiniCard — Pattern I (lines 364-405)**

Same pattern as Step 7 — replace Card with MomentumMiniCard for each task item.

- [ ] **Step 9: Replace icon sizes in empty states and badges with IconSize tokens**

```kotlin
// Empty states (lines 216, 254, 330, 415) — all use Modifier.size(20.dp)
// NEW
Modifier.size(IconSize.md)

// Badge circle (line 532) — Modifier.size(48.dp) is correct for touch target
// Inner badge icon (line 543) — Modifier.size(20.dp)
// NEW
Modifier.size(IconSize.md)
```

- [ ] **Step 10: Replace 9x OutlinedTextField → MomentumTextField in EditMilestoneDialog and CreateTaskDialog — Pattern A**

EditMilestoneDialog (lines 575-617) — 3 text fields (Name, Date, Target %):
```kotlin
// Each OutlinedTextField with full styling block becomes:
MomentumTextField(
    value = name,
    onValueChange = { name = it },
    label = "Name",
    modifier = Modifier.fillMaxWidth(),
    singleLine = true,
)
```

For Target % field, preserve keyboardOptions:
```kotlin
MomentumTextField(
    value = targetPercent,
    onValueChange = { targetPercent = it },
    label = "Target %",
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    modifier = Modifier.fillMaxWidth(),
    singleLine = true,
)
```

CreateTaskDialog (lines 669-710) — 3 text fields (Title, Due date, Notes):
```kotlin
MomentumTextField(
    value = title,
    onValueChange = { title = it },
    label = "Title",
    modifier = Modifier.fillMaxWidth(),
    singleLine = true,
)
// (similar for due date and notes — notes uses maxLines = 3 instead of singleLine)
```

- [ ] **Step 11: Replace TextButton in dialogs → MomentumTextButton where used as dialog buttons — Pattern G**

Delete milestone button (line 618-628):
```kotlin
// OLD
TextButton(
    onClick = { onDelete(milestone.id); onDismiss() },
    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
) { Text("Delete Milestone") }

// NEW
MomentumTextButton(
    text = "Delete Milestone",
    onClick = { onDelete(milestone.id); onDismiss() },
    color = MaterialTheme.colorScheme.error,
)
```

- [ ] **Step 12: Replace both AlertDialog wrappers → MomentumDialog — Pattern D**

EditMilestoneDialog: Keep the dialog as-is since it has custom text content (form fields) — MomentumDialog only handles simple text. Instead, just replace the inner TextFields and buttons per above.

CreateTaskDialog: Same — keep AlertDialog wrapper but replace inner components.

- [ ] **Step 13: Add animateItem() to all LazyColumn items**

For the `items(recentLogs)` and `items(tasks)` blocks, add `.animateItem()` to the card modifier:
```kotlin
items(recentLogs) { log ->
    MomentumMiniCard(
        modifier = Modifier.fillMaxWidth().animateItem(),
        ...
```

- [ ] **Step 14: Update imports**

Add:
```kotlin
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumDivider
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumMiniCard
import com.momentum.app.ui.components.MomentumSectionHeader
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.ComponentSize
```
Remove (if no longer used):
```kotlin
import androidx.compose.foundation.shape.RoundedCornerShape
```

### Build + Commit

- [ ] **Step 15: Build**
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 16: Commit**
```bash
git add -A && git commit -m "design-system: migrate GoalDetailScreen to shared composables and tokens"
```

---

## Task 3: NewGoalScreen + EditGoalScreen (share form logic)

### Files
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/NewGoalScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/EditGoalScreen.kt`

### NewGoalScreen.kt Changes

- [ ] **Step 1: Replace IconButton in TopAppBar (line 99-103) with MomentumIconButton — Pattern E**

- [ ] **Step 2: Replace icon circle hardcoded sizes with ComponentSize tokens (lines 125-138)**

```kotlin
// OLD
.size(40.dp) → .size(ComponentSize.goalIconSize)
.size(20.dp) → .size(ComponentSize.goalIconInnerSize)
```

- [ ] **Step 3: Replace OutlinedTextField for "Goal name" (lines 140-155) → MomentumTextField — Pattern A**

```kotlin
MomentumTextField(
    value = name,
    onValueChange = { name = it; nameTouched = true; hasChanges = true },
    label = "Goal name",
    modifier = Modifier.weight(1f),
    singleLine = true,
    isError = nameError,
    supportingText = if (nameError) "Goal name is required" else null,
)
```

- [ ] **Step 4: Replace 5x unit FilterChip → MomentumChip — Pattern C (lines 165-177)**

```kotlin
// OLD
unitOptions.forEach { opt ->
    FilterChip(
        selected = unit == opt,
        onClick = { unit = opt },
        label = { Text(opt.replaceFirstChar { it.uppercase() }, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
        colors = FilterChipDefaults.filterChipColors(...),
        shape = RoundedCornerShape(20.dp),
    )
}
// NEW
unitOptions.forEach { opt ->
    MomentumChip(
        selected = unit == opt,
        onClick = { unit = opt },
        label = opt.replaceFirstChar { it.uppercase() },
    )
}
```

- [ ] **Step 5: Replace OutlinedTextField for "Custom unit name" (lines 180-193) → MomentumTextField — Pattern A**

- [ ] **Step 6: Replace OutlinedTextField for "Total target" (lines 197-215) → MomentumTextField — Pattern A**

Preserve keyboardOptions and isError:
```kotlin
MomentumTextField(
    value = targetAmount,
    onValueChange = { targetAmount = it; targetTouched = true },
    label = "Total target (optional)",
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    modifier = Modifier.fillMaxWidth(),
    singleLine = true,
    isError = targetError,
    supportingText = if (targetError) "Target must be a positive number" else null,
)
```

- [ ] **Step 7: Replace OutlinedButton for date range (lines 220-230) → MomentumOutlinedButton — Pattern F**

```kotlin
MomentumOutlinedButton(
    text = if (startDate.isNotBlank() || deadline.isNotBlank())
        "${DateUtils.formatDisplay(startDate)} — ${if (deadline.isNotBlank()) DateUtils.formatDisplay(deadline) else "No end"}"
    else "Set date range",
    onClick = { showDateRangePicker = true },
)
```

- [ ] **Step 8: Replace 3x rest day preset FilterChip → MomentumChip (lines 291-332)**

- [ ] **Step 9: Replace 7x custom day FilterChip → MomentumChip (lines 338-354)**

- [ ] **Step 10: Replace Create Goal Button → MomentumButton — Pattern B (lines 360-387)**

```kotlin
MomentumButton(
    text = "Create Goal",
    onClick = { ... },
    modifier = Modifier.fillMaxWidth(),
    enabled = createEnabled,
    containerColor = selectedColor,
)
```

- [ ] **Step 11: Replace date picker dialog TextButtons → MomentumTextButton — Pattern G (lines 407-421)**

- [ ] **Step 12: Replace unsaved changes AlertDialog → MomentumDialog — Pattern D (lines 428-440)**

```kotlin
if (showDiscardDialog) {
    MomentumDialog(
        title = "Discard changes?",
        text = "You have unsaved changes that will be lost.",
        confirmText = "Discard",
        dismissText = "Keep Editing",
        onConfirm = { onNavigateBack() },
        onDismiss = { showDiscardDialog = false },
    )
}
```

- [ ] **Step 13: Replace hardcoded spacing with Spacing tokens throughout**

```kotlin
Spacer(Modifier.height(8.dp))  → Spacer(Modifier.height(Spacing.sm))
Spacer(Modifier.height(12.dp)) → Spacer(Modifier.height(Spacing.md))
Arrangement.spacedBy(12.dp)    → Arrangement.spacedBy(Spacing.md)
```

- [ ] **Step 14: Add keyboard handling — FocusRequester chain**

Add to the "Goal name" field: auto-focus via FocusRequester + LaunchedEffect(Unit). Add imeAction = ImeAction.Next to chain to the target field. Add imeAction = ImeAction.Done on the last field.

```kotlin
val focusRequester = remember { FocusRequester() }
LaunchedEffect(Unit) { focusRequester.requestFocus() }

// On name field:
MomentumTextField(
    ...
    modifier = Modifier.weight(1f).focusRequester(focusRequester),
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
)
```

- [ ] **Step 15: Update imports for NewGoalScreen**

Add:
```kotlin
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumOutlinedButton
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.ComponentSize
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
```
Remove (if no longer used):
```kotlin
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp
```

### EditGoalScreen.kt Changes

- [ ] **Step 16: Apply the exact same patterns as NewGoalScreen — the two files share identical form structure**

Specifically replace:
- IconButton in TopAppBar → MomentumIconButton (line 99-103)
- Icon circle sizes → ComponentSize tokens (lines 125-138)
- OutlinedTextField for "Goal name" → MomentumTextField (lines 140-155)
- OutlinedTextField for "Total target" → MomentumTextField (lines 159-177)
- OutlinedButton for date range → MomentumOutlinedButton (lines 182-192)
- 3x rest day preset FilterChip → MomentumChip (lines 252-293)
- 7x custom day FilterChip → MomentumChip (lines 299-316)
- Save Changes Button → MomentumButton (lines 322-346)
- HorizontalDivider → MomentumDivider (line 349)
- OutlinedButton "Archive" → MomentumOutlinedButton (lines 352-357)
- OutlinedButton "Delete Goal" → MomentumOutlinedButton with error styling (lines 358-364)
- AlertDialog for discard → MomentumDialog (lines 405-417)
- TextButtons in date picker → MomentumTextButton
- Hardcoded spacing → Spacing tokens
- Add keyboard handling (FocusRequester chain)

- [ ] **Step 17: Update imports for EditGoalScreen (same as NewGoalScreen)**

### Build + Commit

- [ ] **Step 18: Build**
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 19: Commit**
```bash
git add -A && git commit -m "design-system: migrate NewGoalScreen + EditGoalScreen to shared composables and tokens"
```

---

## Task 4: TasksScreen + TaskCard

### Files
- Modify: `app/src/main/java/com/momentum/app/ui/screens/tasks/TasksScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/components/TaskCard.kt`

### TasksScreen.kt Changes

- [ ] **Step 1: Replace IconButton in TopAppBar (line 58-60) → MomentumIconButton — Pattern E**

- [ ] **Step 2: Replace hardcoded spacing throughout with Spacing tokens**

```kotlin
// OLD (line 90)
contentPadding = PaddingValues(vertical = 16.dp),
// NEW
contentPadding = PaddingValues(vertical = Spacing.lg),

// OLD (line 296)
.padding(horizontal = 16.dp, vertical = 8.dp),
// NEW
.padding(horizontal = Spacing.lg, vertical = Spacing.sm),

// OLD (line 260)
.padding(horizontal = 20.dp),
// NEW
.padding(horizontal = Spacing.xl),
```

- [ ] **Step 3: Replace CollapsibleHeader with CollapsibleSection composable (lines 287-313)**

Replace the private `CollapsibleHeader` composable usages and the conditional `if (showCompleted)` blocks with `CollapsibleSection`:

```kotlin
// OLD (lines 118-139)
item {
    CollapsibleHeader(
        title = "Completed (${completedTasks.size})",
        expanded = showCompleted,
        onToggle = { showCompleted = !showCompleted },
    )
}
if (showCompleted) {
    items(completedTasks, key = { it.task.id }) { ... }
}

// NEW
item {
    CollapsibleSection(
        title = "Completed",
        count = completedTasks.size,
        expanded = showCompleted,
    ) {
        completedTasks.forEach { twg ->
            SwipeToDismissTaskCard(...)
        }
    }
}
```

Note: If CollapsibleSection works within LazyColumn, use it. Otherwise, keep the current pattern but replace CollapsibleHeader internals with MomentumSectionHeader + animated chevron.

- [ ] **Step 4: Replace AlertDialog → MomentumDialog — Pattern D (lines 171-192)**

```kotlin
if (showDeleteDialog && taskToDelete != null) {
    MomentumDialog(
        title = "Delete task?",
        text = "\"${taskToDelete!!.title}\" will be permanently deleted.",
        confirmText = "Delete",
        dismissText = "Cancel",
        onConfirm = {
            viewModel.deleteTask(taskToDelete!!.id)
            showDeleteDialog = false
            taskToDelete = null
        },
        onDismiss = { showDeleteDialog = false },
        isDanger = true,
    )
}
```

- [ ] **Step 5: Replace swipe background RoundedCornerShape with Radius token (line 260)**

```kotlin
// OLD
.background(color, RoundedCornerShape(12.dp))
// NEW
.background(color, RoundedCornerShape(Radius.md))
```

- [ ] **Step 6: Add animateItem() to all items in LazyColumn**

```kotlin
// On each items() block, add .animateItem() to the modifier of SwipeToDismissTaskCard
modifier = Modifier.animateItem().padding(horizontal = Spacing.lg),
```

- [ ] **Step 7: Remove private CollapsibleHeader composable (no longer needed if using CollapsibleSection)**

### TaskCard.kt Changes

- [ ] **Step 8: Replace Card shape/elevation with tokens — Pattern J**

```kotlin
// OLD (lines 62-66)
shape = RoundedCornerShape(16.dp),
elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
// NEW
shape = RoundedCornerShape(Radius.lg),
elevation = CardDefaults.cardElevation(defaultElevation = Elevation.card),
```

- [ ] **Step 9: Replace IconButton for toggle with MomentumIconButton — Pattern E (lines 74-93)**

Note: TaskCard's IconButton has custom size (28.dp) and haptic logic. Either use MomentumIconButton with `haptic = true` or keep the current implementation with just the icon size tokenized.

Given the custom haptic logic, keep IconButton but tokenize sizes:
```kotlin
// OLD
modifier = Modifier.size(28.dp),
// NEW
modifier = Modifier.size(IconSize.xl),

// OLD (line 92)
modifier = Modifier.size(20.dp),
// NEW
modifier = Modifier.size(IconSize.md),
```

- [ ] **Step 10: Replace tween(300) → tween(Anim.normal) — Pattern J (line 53)**

```kotlin
// OLD
animationSpec = tween(durationMillis = 300),
// NEW
animationSpec = tween(durationMillis = Anim.normal),
```

- [ ] **Step 11: Replace hardcoded icon sizes throughout TaskCard**

```kotlin
// OLD (line 132) — goal dot
Modifier.size(6.dp) // leave as is, too small for a token
// OLD (line 137) — recurring icon
Modifier.size(12.dp)
// NEW
Modifier.size(IconSize.xs)
```

- [ ] **Step 12: Update imports**

TasksScreen add:
```kotlin
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.CollapsibleSection
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
```

TaskCard add:
```kotlin
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Elevation
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Anim
```

### Build + Commit

- [ ] **Step 13: Build**
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 14: Commit**
```bash
git add -A && git commit -m "design-system: migrate TasksScreen + TaskCard to shared composables and tokens"
```

---

## Task 5: QuickTaskSheet + TaskDetailSheet

### Files
- Modify: `app/src/main/java/com/momentum/app/ui/screens/tasks/QuickTaskSheet.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/tasks/TaskDetailSheet.kt`

### QuickTaskSheet.kt Changes

- [ ] **Step 1: Replace OutlinedTextField for "Task title" (lines 44-57) → MomentumTextField — Pattern A**

- [ ] **Step 2: Replace all FilterChip instances → MomentumChip — Pattern C**

Goal picker chips (lines 67-81): ~N chips (one per goal)
Date/time chips (lines 87-131): 3 chips (due date, clear, time)
Recurrence chips (lines 144-156): 4 chips (none, daily, weekly, monthly)

For chips with leadingIcon, use MomentumChip's leadingIcon parameter:
```kotlin
MomentumChip(
    selected = dueDate != null,
    onClick = { showDatePicker = true },
    label = dueDate ?: "Set due date",
    leadingIcon = FeatherIcon.resolve("calendar"),
)
```

- [ ] **Step 3: Replace OutlinedTextField for "Notes" (lines 160-173) → MomentumTextField — Pattern A**

- [ ] **Step 4: Replace Button → MomentumButton — Pattern B (lines 175-193)**

```kotlin
MomentumButton(
    text = "Add Task",
    onClick = {
        if (title.isNotBlank()) {
            onSubmit(title, dueDate, dueTime.ifBlank { null }, selectedGoalId, notes.ifBlank { null }, if (recurring == "none") null else recurring)
            onDismiss()
        }
    },
    modifier = Modifier.fillMaxWidth(),
)
```

- [ ] **Step 5: Replace TextButtons in date/time picker dialogs → MomentumTextButton — Pattern G**

- [ ] **Step 6: Replace hardcoded spacing with Spacing tokens**

```kotlin
padding(horizontal = 24.dp, vertical = 16.dp) → padding(horizontal = Spacing.xxl, vertical = Spacing.lg)
Arrangement.spacedBy(12.dp) → Arrangement.spacedBy(Spacing.md)
Arrangement.spacedBy(8.dp) → Arrangement.spacedBy(Spacing.sm)
Spacer(Modifier.height(16.dp)) → Spacer(Modifier.height(Spacing.lg))
```

- [ ] **Step 7: Replace icon sizes in chips with IconSize tokens**

```kotlin
// OLD
Modifier.size(16.dp)
// NEW
Modifier.size(IconSize.sm)
```

- [ ] **Step 8: Add keyboard handling — auto-focus on title field**

```kotlin
val focusRequester = remember { FocusRequester() }
LaunchedEffect(Unit) { focusRequester.requestFocus() }

MomentumTextField(
    ...
    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
)
```

### TaskDetailSheet.kt Changes

- [ ] **Step 9: Replace OutlinedTextField for "Title" (lines 51-64) → MomentumTextField — Pattern A**

- [ ] **Step 10: Replace all FilterChip instances → MomentumChip — Pattern C**

Goal chips (lines 72-97): ~N+1 chips (None + goals)
Date/time chips (lines 103-166): 2 chips with trailingIcon (clear X buttons)
Recurrence chips (lines 181-193): 4 chips

For chips with trailingIcon (the clear X button), note that MomentumChip may not support trailingIcon. In that case, keep the FilterChip for those specific chips but tokenize shape/colors. If MomentumChip supports trailingIcon, use it.

For the clear IconButton inside trailingIcon (lines 118-125, 149-156):
```kotlin
// OLD
IconButton(
    onClick = { dueDate = "" },
    modifier = Modifier.size(16.dp),
) {
    Icon(FeatherIcon.resolve("x"), "Clear")
}
// NEW — keep as-is since it's inside a chip trailing icon slot, but tokenize the size
MomentumIconButton(
    icon = FeatherIcon.resolve("x"),
    onClick = { dueDate = "" },
    contentDescription = "Clear",
    iconSize = IconSize.sm,
)
```

- [ ] **Step 11: Replace OutlinedTextField for "Notes" (lines 196-209) → MomentumTextField — Pattern A**

- [ ] **Step 12: Replace OutlinedButton "Delete" → MomentumOutlinedButton — Pattern F (lines 215-225)**

For the error-styled delete button, pass error color:
```kotlin
MomentumOutlinedButton(
    text = "Delete",
    onClick = { showDeleteDialog = true },
    modifier = Modifier.weight(1f),
)
```
Note: May need to keep custom border color for error. Check if MomentumOutlinedButton supports a `borderColor` parameter.

- [ ] **Step 13: Replace Button "Save" → MomentumButton — Pattern B (lines 226-243)**

- [ ] **Step 14: Replace 3x AlertDialog → MomentumDialog — Pattern D**

Time picker dialog (lines 275-291) — Keep as AlertDialog since it has custom content (TimePicker).

Delete confirmation dialog (lines 294-314):
```kotlin
if (showDeleteDialog) {
    MomentumDialog(
        title = "Delete task?",
        text = "This action cannot be undone.",
        confirmText = "Delete",
        dismissText = "Cancel",
        onConfirm = {
            onDelete(t.id)
            showDeleteDialog = false
            onDismiss()
        },
        onDismiss = { showDeleteDialog = false },
        isDanger = true,
    )
}
```

- [ ] **Step 15: Replace hardcoded spacing and sizes with tokens throughout**

- [ ] **Step 16: Add keyboard handling — auto-focus on title field**

- [ ] **Step 17: Update imports for both files**

### Build + Commit

- [ ] **Step 18: Build**
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 19: Commit**
```bash
git add -A && git commit -m "design-system: migrate QuickTaskSheet + TaskDetailSheet to shared composables and tokens"
```

---

## Task 6: CalendarScreen + CalendarGrid + DayDetailSheet

### Files
- Modify: `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarGrid.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/calendar/DayDetailSheet.kt`

### CalendarScreen.kt Changes

- [ ] **Step 1: Replace IconButton in TopAppBar (line 61-63) → MomentumIconButton — Pattern E**

- [ ] **Step 2: Replace prev/next month IconButtons (lines 104, 108) → MomentumIconButton — Pattern E**

```kotlin
// OLD
IconButton(onClick = { viewModel.prevMonth() }) {
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month")
}
// NEW
MomentumIconButton(
    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
    onClick = { viewModel.prevMonth() },
    contentDescription = "Previous month",
)
```

- [ ] **Step 3: Replace hardcoded spacing with Spacing tokens**

```kotlin
// OLD
padding(vertical = 8.dp) → padding(vertical = Spacing.sm)
Spacer(Modifier.height(16.dp)) → Spacer(Modifier.height(Spacing.lg))
Spacer(Modifier.height(8.dp)) → Spacer(Modifier.height(Spacing.sm))
padding(horizontal = 16.dp) → padding(horizontal = Spacing.lg)
padding(horizontal = 8.dp) → padding(horizontal = Spacing.sm)
Arrangement.spacedBy(16.dp) → Arrangement.spacedBy(Spacing.lg)
```

- [ ] **Step 4: Replace legend dot size with token**

```kotlin
// OLD (line 180)
Canvas(Modifier.size(8.dp))
// NEW
Canvas(Modifier.size(Spacing.sm))
```

```kotlin
// OLD (line 181)
Spacer(Modifier.width(4.dp))
// NEW
Spacer(Modifier.width(Spacing.xs))
```

### CalendarGrid.kt Changes

- [ ] **Step 5: Replace hardcoded sizes with tokens**

```kotlin
// OLD (line 52)
Spacer(Modifier.height(4.dp))
// NEW
Spacer(Modifier.height(Spacing.xs))

// OLD (lines 130, 144) — indicator dot
Modifier.size(6.dp)
// Leave as-is — 6.dp is smaller than any IconSize token and is a specific calendar indicator
```

### DayDetailSheet.kt Changes

- [ ] **Step 6: Replace Button "Log Progress" → MomentumButton — Pattern B (lines 91-98)**

```kotlin
MomentumButton(
    text = "Log Progress",
    onClick = onLogProgress,
    modifier = Modifier.fillMaxWidth(),
    containerColor = projectColor,
)
```

- [ ] **Step 7: Replace TextButton "Edit in Log History" → MomentumTextButton — Pattern G (lines 67-75)**

```kotlin
MomentumTextButton(
    text = "Edit in Log History \u2192",
    onClick = {
        onDismiss()
        onNavigateToLogHistory()
    },
)
```

- [ ] **Step 8: Replace hardcoded spacing with Spacing tokens**

```kotlin
padding(horizontal = 24.dp, vertical = 16.dp) → padding(horizontal = Spacing.xxl, vertical = Spacing.lg)
Arrangement.spacedBy(12.dp) → Arrangement.spacedBy(Spacing.md)
Spacer(Modifier.height(16.dp)) → Spacer(Modifier.height(Spacing.lg))
```

- [ ] **Step 9: Update imports for all three files**

### Build + Commit

- [ ] **Step 10: Build**
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 11: Commit**
```bash
git add -A && git commit -m "design-system: migrate CalendarScreen + CalendarGrid + DayDetailSheet to shared composables and tokens"
```

---

## Task 7: LogHistoryScreen + EditLogModal

### Files
- Modify: `app/src/main/java/com/momentum/app/ui/screens/logs/LogHistoryScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/logs/EditLogModal.kt`

### LogHistoryScreen.kt Changes

- [ ] **Step 1: Replace IconButton in TopAppBar (line 74-76) → MomentumIconButton — Pattern E**

- [ ] **Step 2: Replace LogRow Card → MomentumMiniCard — Pattern I (lines 142-183)**

```kotlin
// OLD
Card(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable(onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
) { ... }

// NEW
MomentumMiniCard(
    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg),
    onClick = onClick,
) { ... }
```

- [ ] **Step 3: Replace IconButton for delete in LogRow (lines 174-180) → MomentumIconButton — Pattern E**

```kotlin
MomentumIconButton(
    icon = FeatherIcon.resolve("trash-2"),
    onClick = onDelete,
    contentDescription = "Delete",
    iconSize = IconSize.sm,
    tint = MaterialTheme.colorScheme.onSurfaceVariant,
)
```

- [ ] **Step 4: Replace hardcoded spacing with Spacing tokens**

```kotlin
PaddingValues(16.dp)        → PaddingValues(Spacing.lg)
Arrangement.spacedBy(8.dp) → Arrangement.spacedBy(Spacing.sm)
padding(horizontal = 16.dp, vertical = 12.dp) → padding(horizontal = Spacing.lg, vertical = Spacing.md)
padding(horizontal = 12.dp, vertical = 10.dp) → padding(horizontal = ComponentSize.miniCardPaddingH, vertical = ComponentSize.miniCardPaddingV)
```

- [ ] **Step 5: Replace icon size in delete button**

```kotlin
// OLD
modifier = Modifier.size(16.dp),
// NEW
modifier = Modifier.size(IconSize.sm),
```

- [ ] **Step 6: Add animateItem() to log items**

```kotlin
items(dateLogs, key = { it.id }) { log ->
    LogRow(
        ...,
        modifier = Modifier.animateItem(),
    )
}
```
Note: LogRow currently doesn't take a modifier parameter — add one, or apply animateItem via a wrapper.

- [ ] **Step 7: Replace loading indicator size with token**

```kotlin
// OLD (line 118)
Modifier.size(24.dp)
// NEW
Modifier.size(IconSize.lg)
```

### EditLogModal.kt Changes

- [ ] **Step 8: Replace 2x OutlinedTextField → MomentumTextField — Pattern A**

Amount field (lines 45-61):
```kotlin
MomentumTextField(
    value = amountText,
    onValueChange = { amountText = it },
    label = "Amount ($unit)",
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    modifier = Modifier.fillMaxWidth(),
    singleLine = true,
    isError = amountError != null,
    supportingText = amountError,
)
```

Note field (lines 63-76):
```kotlin
MomentumTextField(
    value = note,
    onValueChange = { note = it },
    label = "Note",
    modifier = Modifier.fillMaxWidth(),
    singleLine = false,
)
```

- [ ] **Step 9: Replace Button → MomentumButton — Pattern B (lines 78-89)**

```kotlin
MomentumButton(
    text = "Save",
    onClick = {
        val amount = parsedAmount ?: return@MomentumButton
        onSave(l.id, amount, note)
        onDismiss()
    },
    modifier = Modifier.fillMaxWidth(),
    enabled = isValid,
)
```

- [ ] **Step 10: Replace hardcoded spacing with Spacing tokens**

```kotlin
padding(horizontal = 24.dp, vertical = 16.dp) → padding(horizontal = Spacing.xxl, vertical = Spacing.lg)
Arrangement.spacedBy(12.dp) → Arrangement.spacedBy(Spacing.md)
Spacer(Modifier.height(16.dp)) → Spacer(Modifier.height(Spacing.lg))
```

- [ ] **Step 11: Add keyboard handling — auto-focus on amount field**

```kotlin
val focusRequester = remember { FocusRequester() }
LaunchedEffect(Unit) { focusRequester.requestFocus() }
```

- [ ] **Step 12: Update imports for both files**

### Build + Commit

- [ ] **Step 13: Build**
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 14: Commit**
```bash
git add -A && git commit -m "design-system: migrate LogHistoryScreen + EditLogModal to shared composables and tokens"
```

---

## Task 8: SmartLogModal + ProgressRing + TimerWidget + IconColorPicker + AddMilestoneScreen

### Files
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/SmartLogModal.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/ProgressRing.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/TimerWidget.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/IconColorPicker.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/AddMilestoneScreen.kt`

### SmartLogModal.kt Changes

- [ ] **Step 1: Replace 2x OutlinedTextField → MomentumTextField — Pattern A (lines 65-97)**

Amount field:
```kotlin
MomentumTextField(
    value = amountText,
    onValueChange = { amountText = it },
    label = "Amount ($unit)",
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    modifier = Modifier.fillMaxWidth(),
    singleLine = true,
    isError = amountError != null,
    supportingText = amountError,
)
```

Note field:
```kotlin
MomentumTextField(
    value = note,
    onValueChange = { note = it },
    label = "Note (optional)",
    modifier = Modifier.fillMaxWidth(),
    singleLine = false,
)
```

- [ ] **Step 2: Replace Button → MomentumButton — Pattern B (lines 100-112)**

```kotlin
MomentumButton(
    text = "Log Progress",
    onClick = {
        val amount = parsedAmount ?: return@MomentumButton
        onSubmit(amount, note)
        onDismiss()
    },
    modifier = Modifier.fillMaxWidth(),
    enabled = isValid,
    containerColor = accentColor,
)
```

- [ ] **Step 3: Replace hardcoded spacing with Spacing tokens**

- [ ] **Step 4: Add keyboard handling — auto-focus on amount field**

### ProgressRing.kt Changes

- [ ] **Step 5: Replace default size/stroke with ComponentSize tokens (line 23-24)**

```kotlin
// OLD
size: Dp = 160.dp,
strokeWidth: Dp = 12.dp,
// NEW
size: Dp = ComponentSize.progressRingSize,
strokeWidth: Dp = ComponentSize.progressRingStroke,
```

Note: ComponentSize.progressRingSize is 140.dp per spec, which is smaller than the current 160.dp. This is an intentional design system alignment — verify the visual is acceptable.

### TimerWidget.kt Changes

- [ ] **Step 6: Replace OutlinedButton "Start Timer" → MomentumOutlinedButton — Pattern F (lines 37-45)**

```kotlin
MomentumOutlinedButton(
    text = "Start Timer",
    onClick = { onStart(TimerMode.STOPWATCH) },
    modifier = Modifier.fillMaxWidth(),
    leadingIcon = Icons.Default.PlayArrow,
)
```

- [ ] **Step 7: Replace Button "Stop & Log" → MomentumButton — Pattern B (lines 72-80)**

```kotlin
MomentumButton(
    text = "Stop & Log",
    onClick = onStop,
    containerColor = MaterialTheme.colorScheme.error,
)
```

- [ ] **Step 8: Replace hardcoded spacing with Spacing tokens**

```kotlin
Spacer(Modifier.height(12.dp)) → Spacer(Modifier.height(Spacing.md))
Spacer(Modifier.height(4.dp)) → Spacer(Modifier.height(Spacing.xs))
```

- [ ] **Step 9: Replace icon sizes with IconSize tokens**

```kotlin
// OLD (lines 42, 77)
Modifier.size(18.dp)
// NEW
Modifier.size(IconSize.sm)
```

- [ ] **Step 10: Add haptic feedback on timer start/stop per spec 3.5**

```kotlin
val context = LocalContext.current
// On start:
HapticUtils.medium(context)
onStart(TimerMode.STOPWATCH)
// On stop:
HapticUtils.medium(context)
onStop()
```

### IconColorPicker.kt Changes

- [ ] **Step 11: Replace hardcoded spacing with Spacing tokens**

```kotlin
padding(horizontal = 24.dp, vertical = 16.dp) → padding(horizontal = Spacing.xxl, vertical = Spacing.lg)
Arrangement.spacedBy(16.dp) → Arrangement.spacedBy(Spacing.lg)
Arrangement.spacedBy(12.dp) → Arrangement.spacedBy(Spacing.md)
Spacer(Modifier.height(16.dp)) → Spacer(Modifier.height(Spacing.lg))
```

- [ ] **Step 12: Replace icon sizes with tokens**

```kotlin
// OLD (lines 54, 81)
Modifier.size(36.dp) // Color/icon circles — not a standard token, keep as 36.dp
// OLD (line 92)
Modifier.size(20.dp)
// NEW
Modifier.size(IconSize.md)
```

### AddMilestoneScreen.kt Changes

- [ ] **Step 13: Replace IconButton in TopAppBar (line 37-39) → MomentumIconButton — Pattern E**

- [ ] **Step 14: Replace 2x OutlinedTextField → MomentumTextField — Pattern A**

Milestone name (lines 51-64):
```kotlin
MomentumTextField(
    value = name,
    onValueChange = { name = it },
    label = "Milestone name",
    modifier = Modifier.fillMaxWidth(),
    singleLine = true,
)
```

Target value (lines 89-103):
```kotlin
MomentumTextField(
    value = targetValue,
    onValueChange = { targetValue = it },
    label = if (targetType == "percent") "Target %" else "Target units",
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    modifier = Modifier.fillMaxWidth(),
    singleLine = true,
)
```

- [ ] **Step 15: Replace OutlinedButton for date picker → MomentumOutlinedButton — Pattern F (lines 66-73)**

- [ ] **Step 16: Replace 2x FilterChip → MomentumChip — Pattern C (lines 77-87)**

- [ ] **Step 17: Replace Button → MomentumButton — Pattern B (lines 107-127)**

- [ ] **Step 18: Replace TextButtons in date picker → MomentumTextButton — Pattern G**

- [ ] **Step 19: Replace hardcoded spacing with Spacing tokens**

```kotlin
padding(16.dp) → padding(Spacing.lg)
Arrangement.spacedBy(16.dp) → Arrangement.spacedBy(Spacing.lg)
Arrangement.spacedBy(8.dp) → Arrangement.spacedBy(Spacing.sm)
```

- [ ] **Step 20: Add keyboard handling — auto-focus on name field, chain to target**

- [ ] **Step 21: Update imports for all five files**

### Build + Commit

- [ ] **Step 22: Build**
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 23: Commit**
```bash
git add -A && git commit -m "design-system: migrate SmartLogModal, ProgressRing, TimerWidget, IconColorPicker, AddMilestoneScreen"
```

---

## Task 9: SettingsScreen + BackupSheet + DriveBackupSheet + RestorePickerSheet

### Files
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/SettingsScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/BackupSheet.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/DriveBackupSheet.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/RestorePickerSheet.kt`

### SettingsScreen.kt Changes

- [ ] **Step 1: Replace IconButton in TopAppBar (line 52-54) → MomentumIconButton — Pattern E**

- [ ] **Step 2: Replace SettingsCard with Radius/Elevation tokens — Pattern J (lines 310-324)**

```kotlin
// OLD
Card(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    shape = RoundedCornerShape(16.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
) { ... }

// NEW
Card(
    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg),
    shape = RoundedCornerShape(Radius.lg),
    elevation = CardDefaults.cardElevation(defaultElevation = Elevation.miniCard),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
) { ... }
```

- [ ] **Step 3: Replace SectionHeader with MomentumSectionHeader or tokenize spacing (lines 300-308)**

The current SectionHeader is a simple local composable. Either replace with MomentumSectionHeader or tokenize spacing:
```kotlin
// OLD
modifier = Modifier.padding(start = 32.dp, end = 16.dp, bottom = 4.dp),
// NEW
modifier = Modifier.padding(start = Spacing.xxxl, end = Spacing.lg, bottom = Spacing.xs),
```

- [ ] **Step 4: Replace 7x HorizontalDivider → MomentumDivider(withPadding = false) — Pattern H**

These are thin dividers inside cards:
```kotlin
// OLD (multiple occurrences)
HorizontalDivider(
    color = MaterialTheme.colorScheme.outlineVariant,
    thickness = 0.5.dp,
    modifier = Modifier.padding(horizontal = 16.dp),
)
// NEW
MomentumDivider(withPadding = false)
```

- [ ] **Step 5: Replace 3x AlertDialog → MomentumDialog — Pattern D**

Time picker (line 226-238) — Keep as AlertDialog since it has custom content (TimePicker).

Delete step 1 (lines 242-253):
```kotlin
if (deleteStep == 1) {
    MomentumDialog(
        title = "Delete all data",
        text = "This will permanently delete all goals, tasks, logs, milestones, and settings.",
        confirmText = "Continue",
        dismissText = "Cancel",
        onConfirm = { viewModel.confirmDeleteStep1() },
        onDismiss = { viewModel.cancelDelete() },
    )
}
```

Delete step 2 (lines 255-269):
```kotlin
if (deleteStep == 2) {
    MomentumDialog(
        title = "Are you really sure?",
        text = "This cannot be undone.",
        confirmText = "Delete Everything",
        dismissText = "Cancel",
        onConfirm = { viewModel.executeDeleteAll() },
        onDismiss = { viewModel.cancelDelete() },
        isDanger = true,
    )
}
```

- [ ] **Step 6: Replace hardcoded spacing throughout**

```kotlin
Arrangement.spacedBy(16.dp) → Arrangement.spacedBy(Spacing.lg)
padding(vertical = 8.dp) → padding(vertical = Spacing.sm)
Spacer(Modifier.height(16.dp)) → Spacer(Modifier.height(Spacing.lg))
Spacer(Modifier.height(8.dp)) → Spacer(Modifier.height(Spacing.sm))
padding(16.dp) → padding(Spacing.lg)
padding(horizontal = 16.dp, vertical = 14.dp) → padding(horizontal = Spacing.lg, vertical = Spacing.md)
```

- [ ] **Step 7: Replace SettingsRow icon size with token (line 356)**

```kotlin
// OLD
modifier = Modifier.size(20.dp),
// NEW
modifier = Modifier.size(IconSize.md),
```

### BackupSheet.kt Changes

- [ ] **Step 8: Replace 2x OutlinedButton → MomentumOutlinedButton — Pattern F (lines 35-75)**

```kotlin
MomentumOutlinedButton(
    text = "Export JSON",
    onClick = { ... },
    modifier = Modifier.fillMaxWidth(),
)

MomentumOutlinedButton(
    text = "Export CSV",
    onClick = { ... },
    modifier = Modifier.fillMaxWidth(),
)
```

- [ ] **Step 9: Replace hardcoded spacing with Spacing tokens**

### DriveBackupSheet.kt Changes

- [ ] **Step 10: Replace Button "Connect Google Drive" / "Backup Now" → MomentumButton — Pattern B (lines 72-77, 94-111)**

For the "Backup Now" button with loading state:
```kotlin
MomentumButton(
    text = "Backup Now",
    onClick = onBackupNow,
    modifier = Modifier.fillMaxWidth(),
    enabled = !isBackingUp,
    loading = isBackingUp,
)
```

- [ ] **Step 11: Replace OutlinedButton "Restore from Backup" → MomentumOutlinedButton — Pattern F (lines 113-120)**

- [ ] **Step 12: Replace TextButton "Sign Out" → MomentumTextButton — Pattern G (lines 122-130)**

- [ ] **Step 13: Replace hardcoded spacing with Spacing tokens**

### RestorePickerSheet.kt Changes

- [ ] **Step 14: Replace AlertDialog → MomentumDialog — Pattern D (lines 112-167)**

Note: The restore dialog has custom content when isRestoring (spinner + text). Keep as AlertDialog for that case, but replace the standard case if possible. If MomentumDialog doesn't support custom text content, keep as AlertDialog but tokenize it.

- [ ] **Step 15: Replace hardcoded spacing with Spacing tokens**

```kotlin
padding(horizontal = 24.dp, vertical = 16.dp) → padding(horizontal = Spacing.xxl, vertical = Spacing.lg)
Spacer(Modifier.height(12.dp)) → Spacer(Modifier.height(Spacing.md))
Spacer(Modifier.height(8.dp)) → Spacer(Modifier.height(Spacing.sm))
Spacer(Modifier.height(16.dp)) → Spacer(Modifier.height(Spacing.lg))
Arrangement.spacedBy(4.dp) → Arrangement.spacedBy(Spacing.xs)
Arrangement.spacedBy(12.dp) → Arrangement.spacedBy(Spacing.md)
```

- [ ] **Step 16: Replace BackupItem Card with surfaceVariant → tokenize (line 175-196)**

```kotlin
// OLD
Card(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
)
// NEW — keep as Card but tokenize padding
```

- [ ] **Step 17: Replace BackupItem padding with tokens**

```kotlin
// OLD
modifier = Modifier.padding(12.dp)
// NEW
modifier = Modifier.padding(Spacing.md)
```

- [ ] **Step 18: Replace loading indicator sizes**

```kotlin
// OLD (line 64, 127)
Modifier.size(24.dp)
// NEW
Modifier.size(IconSize.lg)
```

- [ ] **Step 19: Update imports for all four files**

### Build + Commit

- [ ] **Step 20: Build**
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 21: Commit**
```bash
git add -A && git commit -m "design-system: migrate SettingsScreen, BackupSheet, DriveBackupSheet, RestorePickerSheet"
```

---

## Task 10: TermsScreen + PrivacyScreen + QuickLogActivity + MomentumApp + ChipRow

### Files
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/TermsScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/PrivacyScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/QuickLogActivity.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/MomentumApp.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/components/ChipRow.kt`

### TermsScreen.kt Changes

- [ ] **Step 1: Replace IconButton in TopAppBar (line 21-23) → MomentumIconButton — Pattern E**

- [ ] **Step 2: Replace hardcoded spacing with Spacing tokens**

```kotlin
padding(horizontal = 16.dp) → padding(horizontal = Spacing.lg)
Arrangement.spacedBy(12.dp) → Arrangement.spacedBy(Spacing.md)
Spacer(Modifier.height(8.dp)) → Spacer(Modifier.height(Spacing.sm))
Spacer(Modifier.height(24.dp)) → Spacer(Modifier.height(Spacing.xxl))
```

### PrivacyScreen.kt Changes

- [ ] **Step 3: Replace IconButton in TopAppBar (line 21-23) → MomentumIconButton — Pattern E**

- [ ] **Step 4: Replace hardcoded spacing with Spacing tokens (same as TermsScreen)**

### QuickLogActivity.kt Changes

- [ ] **Step 5: Replace OutlinedTextField → MomentumTextField — Pattern A (lines 86-100)**

```kotlin
MomentumTextField(
    value = amount,
    onValueChange = { amount = it },
    label = "Amount ($unit)",
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
)
```

- [ ] **Step 6: Replace Card shape with Radius token (line 61)**

```kotlin
// OLD
shape = RoundedCornerShape(16.dp),
// NEW
shape = RoundedCornerShape(Radius.lg),
```

- [ ] **Step 7: Replace TextButton "Cancel" → MomentumTextButton — Pattern G (lines 108-110)**

- [ ] **Step 8: Replace Button "Log" → MomentumButton — Pattern B (lines 112-123)**

```kotlin
MomentumButton(
    text = "Log",
    onClick = {
        val value = amount.toDoubleOrNull()
        if (value != null && value > 0) {
            viewModel.log(value)
            onLogged()
        }
    },
)
```

- [ ] **Step 9: Replace hardcoded spacing with Spacing tokens**

```kotlin
Spacer(Modifier.height(4.dp)) → Spacer(Modifier.height(Spacing.xs))
Spacer(Modifier.height(16.dp)) → Spacer(Modifier.height(Spacing.lg))
Spacer(Modifier.width(8.dp)) → Spacer(Modifier.width(Spacing.sm))
modifier = Modifier.padding(24.dp) → modifier = Modifier.padding(Spacing.xxl)
```

- [ ] **Step 10: Add keyboard handling — auto-focus on amount field**

### MomentumApp.kt Changes

- [ ] **Step 11: Replace hardcoded elevation with Elevation token (line 58)**

```kotlin
// OLD
Surface(shadowElevation = 8.dp, tonalElevation = 0.dp) {
// NEW
Surface(shadowElevation = Elevation.sheet, tonalElevation = 0.dp) {
```

### ChipRow.kt Changes

- [ ] **Step 12: Replace all FilterChip → MomentumChip — Pattern C**

```kotlin
// OLD (lines 32-43) — "All" chip
FilterChip(
    selected = selectedId == null,
    onClick = { onSelect(null) },
    label = { Text("All", fontSize = 13.sp, fontWeight = FontWeight.Medium) },
    colors = FilterChipDefaults.filterChipColors(...),
    shape = RoundedCornerShape(20.dp),
)
// NEW
MomentumChip(
    selected = selectedId == null,
    onClick = { onSelect(null) },
    label = "All",
)

// OLD (lines 44-57) — per-chip
FilterChip(
    selected = selectedId == chip.id,
    onClick = { onSelect(if (selectedId == chip.id) null else chip.id) },
    label = { Text(chip.label, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
    colors = FilterChipDefaults.filterChipColors(...),
    shape = RoundedCornerShape(20.dp),
)
// NEW
MomentumChip(
    selected = selectedId == chip.id,
    onClick = { onSelect(if (selectedId == chip.id) null else chip.id) },
    label = chip.label,
)
```

- [ ] **Step 13: Replace hardcoded spacing in ChipRow**

```kotlin
// OLD
.padding(horizontal = 16.dp),
Arrangement.spacedBy(8.dp),
// NEW
.padding(horizontal = Spacing.lg),
Arrangement.spacedBy(Spacing.sm),
```

- [ ] **Step 14: Update imports for all five files**

ChipRow remove:
```kotlin
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
```
ChipRow add:
```kotlin
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.theme.Spacing
```

### Build + Commit

- [ ] **Step 15: Build**
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 16: Commit**
```bash
git add -A && git commit -m "design-system: migrate TermsScreen, PrivacyScreen, QuickLogActivity, MomentumApp, ChipRow"
```

---

## Task 11: Final Build Verification + Cleanup

### Files
- All files modified in Tasks 1-10

- [ ] **Step 1: Full clean build**
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew clean assembleDebug 2>&1 | tail -10
```

- [ ] **Step 2: Grep for remaining raw components that should have been replaced**

Search for any remaining instances that were missed:

```bash
cd /Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/ui && \
grep -rn "OutlinedTextField\|RoundedCornerShape(12.dp)\|RoundedCornerShape(24.dp)\|RoundedCornerShape(20.dp)\|FilterChipDefaults\|OutlinedTextFieldDefaults" \
  --include="*.kt" \
  | grep -v "components/" \
  | grep -v "theme/"
```

The above should return zero hits from screen files. Component files may still use these internally (which is fine — the design system composables encapsulate them).

- [ ] **Step 3: Grep for remaining hardcoded sizes in screen files**

```bash
grep -rn "\.height(48\.dp)\|\.size(32\.dp)\|\.size(20\.dp)\|\.size(16\.dp)" \
  --include="*.kt" \
  app/src/main/java/com/momentum/app/ui/screens/ \
  | head -20
```

Review any hits — some may be legitimate (e.g., non-icon sizes), but icon sizes should use IconSize tokens.

- [ ] **Step 4: Grep for remaining AlertDialog in screen files**

```bash
grep -rn "AlertDialog" --include="*.kt" \
  app/src/main/java/com/momentum/app/ui/screens/ \
  | head -20
```

Remaining AlertDialogs should only be those with custom content (TimePicker, forms) that can't use MomentumDialog.

- [ ] **Step 5: Verify all LazyColumn items have animateItem()**

```bash
grep -rn "items(" --include="*.kt" \
  app/src/main/java/com/momentum/app/ui/screens/ \
  | head -20
```

Cross-reference with `animateItem` usage to ensure all list items are animated.

- [ ] **Step 6: If any issues found in steps 2-5, fix and rebuild**

- [ ] **Step 7: Final commit if any cleanup was needed**
```bash
git add -A && git commit -m "design-system: phase 2 cleanup — fix remaining raw components and missing tokens"
```

---

## Summary of Replacements by Count

| Pattern | Component | Approximate Count |
|---------|-----------|------------------|
| A | OutlinedTextField → MomentumTextField | ~20 |
| B | Button → MomentumButton | ~12 |
| C | FilterChip → MomentumChip | ~30+ |
| D | AlertDialog → MomentumDialog | ~10 (3 kept as AlertDialog for custom content) |
| E | IconButton → MomentumIconButton | ~15 |
| F | OutlinedButton → MomentumOutlinedButton | ~8 |
| G | TextButton → MomentumTextButton | ~10 |
| H | HorizontalDivider → MomentumDivider | ~12 |
| I | Card (mini) → MomentumMiniCard | ~5 |
| J | Hardcoded values → Tokens | ~100+ |
| - | Missing animateItem() added | ~8 list blocks |
| - | Keyboard handling added | ~8 form screens |
| - | Haptic feedback added | ~3 interactions |
