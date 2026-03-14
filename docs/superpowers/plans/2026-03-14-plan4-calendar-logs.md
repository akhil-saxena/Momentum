# Calendar & Log History Polish Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add today indicator to calendar grid, make DayDetailSheet read-only with "Edit in Log History" links, block negative log values everywhere, add undo-delete to Log History, and remove BatchLogModal entirely.

**Architecture:** Modify CalendarGrid's DayCell to render an accent dot for today, add navigation callback to DayDetailSheet for per-goal log editing links, add inline validation to SmartLogModal and EditLogModal, add undo-snackbar pattern to LogHistoryScreen (delete + re-insert), and remove BatchLogModal composable with its ViewModel code.

**Tech Stack:** Kotlin, Jetpack Compose, Material3, Hilt, Room

**Spec:** `docs/superpowers/specs/2026-03-14-app-polish-design.md` — Sections 5.1, 5.2, 5.3, 6.1, 6.2

---

## File Structure

| Action | File | Responsibility |
|--------|------|---------------|
| Modify | `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarGrid.kt` | Today indicator dot |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarScreen.kt` | Pass `onNavigateToLogHistory` to DayDetailSheet |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/calendar/DayDetailSheet.kt` | Read-only with "Edit in Log History" links |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarViewModel.kt` | Expose project ID for navigation |
| Modify | `app/src/main/java/com/momentum/app/ui/MomentumApp.kt` | Wire CalendarScreen navigation to LogHistory |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/SmartLogModal.kt` | Inline validation — block amount <= 0 |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/logs/EditLogModal.kt` | Inline validation — block amount <= 0 |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/logs/LogHistoryScreen.kt` | Delete with undo snackbar, remove BatchLogModal usage |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/logs/LogHistoryViewModel.kt` | Undo-delete support, remove batchAddLogs |
| Delete | `app/src/main/java/com/momentum/app/ui/screens/logs/BatchLogModal.kt` | Remove entirely |

---

## Chunk 1: Calendar Today Indicator + DayDetailSheet Links (~350 lines changed)

### Task 1: Add Today Indicator Dot to CalendarGrid

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarGrid.kt`

- [ ] **Step 1: Add `isCurrentMonth` parameter to CalendarGrid and DayCell**

In `CalendarGrid.kt`, add a parameter to the `CalendarGrid` composable (line 24) to know whether we are viewing the current month. Also pass it through to `DayCell`.

Replace the full `CalendarGrid` function signature (lines 24-33):

```kotlin
@Composable
fun CalendarGrid(
    year: Int,
    month: Int,
    dayData: Map<String, DayInfo>,
    selectedDay: String?,
    viewMode: CalendarViewMode,
    projectColor: Color,
    onDayClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
```

With:

```kotlin
@Composable
fun CalendarGrid(
    year: Int,
    month: Int,
    dayData: Map<String, DayInfo>,
    selectedDay: String?,
    viewMode: CalendarViewMode,
    projectColor: Color,
    onDayClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
```

No signature change needed — `isCurrentMonth` is derived inside. Add this local val after line 36 (`val today = DateUtils.today()`):

```kotlin
    val isCurrentMonth = run {
        val todayDate = LocalDate.parse(today)
        todayDate.year == year && todayDate.monthValue == month
    }
```

- [ ] **Step 2: Pass `isCurrentMonth` into DayCell and render accent dot**

In the `DayCell` call site (lines 69-78), add `showTodayDot = isToday && isCurrentMonth`:

Replace:
```kotlin
                        DayCell(
                            dayNum = dayNum,
                            info = info,
                            isToday = isToday,
                            isSelected = isSelected,
                            viewMode = viewMode,
                            projectColor = projectColor,
                            onClick = { onDayClick(date) },
                            modifier = Modifier.weight(1f),
                        )
```

With:
```kotlin
                        DayCell(
                            dayNum = dayNum,
                            info = info,
                            isToday = isToday,
                            isSelected = isSelected,
                            showTodayDot = isToday && isCurrentMonth,
                            viewMode = viewMode,
                            projectColor = projectColor,
                            onClick = { onDayClick(date) },
                            modifier = Modifier.weight(1f),
                        )
```

- [ ] **Step 3: Update DayCell to accept and render `showTodayDot`**

Replace the DayCell signature (lines 89-98):
```kotlin
@Composable
private fun DayCell(
    dayNum: Int,
    info: DayInfo?,
    isToday: Boolean,
    isSelected: Boolean,
    viewMode: CalendarViewMode,
    projectColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
```

With:
```kotlin
@Composable
private fun DayCell(
    dayNum: Int,
    info: DayInfo?,
    isToday: Boolean,
    isSelected: Boolean,
    showTodayDot: Boolean,
    viewMode: CalendarViewMode,
    projectColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
```

Then, after the existing indicator block (after line 151, the closing `}` of `if (info != null)`), add the today dot. The full `Column` body inside DayCell should end like this — insert the today dot **after** the existing indicator and **before** the closing `}` of the Column:

Replace the entire DayCell body (lines 105-153):
```kotlin
    Column(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = dayNum.toString(),
            style = MaterialTheme.typography.bodySmall,
            color = if (isToday) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
        )

        // Indicator
        if (info != null) {
            when (viewMode) {
                CalendarViewMode.PROJECT -> {
                    if (info.hasLog) {
                        val fillRatio = if (info.required > 0) {
                            (info.logged / info.required).toFloat().coerceIn(0f, 1f)
                        } else 1f
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(projectColor.copy(alpha = 0.3f + fillRatio * 0.7f)),
                        )
                    }
                }
                CalendarViewMode.TASKS -> {
                    if (info.taskCount > 0) {
                        val allDone = info.completedTaskCount == info.taskCount
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (allDone) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                ),
                        )
                    }
                }
            }
        }
    }
```

With:
```kotlin
    Column(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = dayNum.toString(),
            style = MaterialTheme.typography.bodySmall,
            color = if (isToday) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
        )

        // Activity indicator
        if (info != null) {
            when (viewMode) {
                CalendarViewMode.PROJECT -> {
                    if (info.hasLog) {
                        val fillRatio = if (info.required > 0) {
                            (info.logged / info.required).toFloat().coerceIn(0f, 1f)
                        } else 1f
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(projectColor.copy(alpha = 0.3f + fillRatio * 0.7f)),
                        )
                    } else if (showTodayDot) {
                        // Today dot when no activity indicator shown
                        Box(
                            Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
                CalendarViewMode.TASKS -> {
                    if (info.taskCount > 0) {
                        val allDone = info.completedTaskCount == info.taskCount
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (allDone) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                ),
                        )
                    } else if (showTodayDot) {
                        Box(
                            Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        } else if (showTodayDot) {
            // Today dot on days with no data at all
            Box(
                Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
```

- [ ] **Step 4: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarGrid.kt
git commit -m "feat: add today indicator dot to calendar grid (spec 5.1)"
```

---

### Task 2: DayDetailSheet — Read-only with "Edit in Log History" Links

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/calendar/DayDetailSheet.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarScreen.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/MomentumApp.kt`

- [ ] **Step 1: Update DayDetailSheet to accept a navigation callback and show links**

Replace the full `DayDetailSheet.kt` file content with:

```kotlin
package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.DayDetail
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.util.DateUtils

@Composable
fun DayDetailSheet(
    dayDetail: DayDetail?,
    unit: String,
    projectColor: Color,
    projectId: String?,
    onDismiss: () -> Unit,
    onNavigateToLogHistory: (projectId: String) -> Unit,
) {
    MomentumBottomSheet(visible = dayDetail != null, onDismiss = onDismiss) {
        val detail = dayDetail ?: return@MomentumBottomSheet

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = DateUtils.formatDisplay(detail.date),
                style = MaterialTheme.typography.titleMedium,
            )

            // Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                StatItem("Required", "%.1f".format(detail.required), unit)
                StatItem("Logged", "%.1f".format(detail.logged), unit)
                StatItem("Remaining", "%.1f".format(detail.remaining), unit)
            }

            // Log entries
            if (detail.logs.isNotEmpty()) {
                Text("Logs", style = MaterialTheme.typography.titleSmall)
                detail.logs.forEach { log ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("%.1f %s".format(log.amount, unit), style = MaterialTheme.typography.bodyMedium)
                        if (log.note.isNotBlank()) {
                            Text(
                                log.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // "Edit in Log History" link
                if (projectId != null) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onNavigateToLogHistory(projectId)
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text(
                            "Edit in Log History \u2192",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Tasks
            if (detail.tasks.isNotEmpty()) {
                Text("Tasks", style = MaterialTheme.typography.titleSmall)
                detail.tasks.forEach { task ->
                    Text(
                        text = "${if (task.completedAt != null) "\u2713 " else "\u25CB "}${task.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (task.completedAt != null) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatItem(label: String, value: String, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text("$label ($unit)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
```

Key changes from original:
- Removed `onLogProgress` callback and the "Log Progress" button (sheet is now read-only per spec 5.2).
- Added `projectId: String?` parameter.
- Added `onNavigateToLogHistory: (projectId: String) -> Unit` callback.
- Added "Edit in Log History →" link after log entries, visible only when `projectId` is non-null.

- [ ] **Step 2: Update CalendarScreen to pass navigation callback and remove log button**

In `CalendarScreen.kt`, replace the DayDetailSheet call site and remove the SmartLogModal (lines 127-147):

Replace:
```kotlin
    // Day detail sheet
    DayDetailSheet(
        dayDetail = dayDetail,
        unit = selectedProject?.unit ?: "units",
        projectColor = projectColor,
        onDismiss = { viewModel.dismissDayDetail() },
        onLogProgress = { showLogModal = true },
    )

    // Log modal
    if (showLogModal && selectedDay != null && selectedProject != null) {
        SmartLogModal(
            visible = true,
            onDismiss = { showLogModal = false },
            onSubmit = { amount, note -> viewModel.logProgress(selectedDay!!, amount, note) },
            unit = selectedProject!!.unit,
            projectName = selectedProject!!.name,
            required = dayDetail?.required ?: 0.0,
            logged = dayDetail?.logged ?: 0.0,
            accentColor = projectColor,
        )
    }
```

With:
```kotlin
    // Day detail sheet (read-only, with link to Log History)
    DayDetailSheet(
        dayDetail = dayDetail,
        unit = selectedProject?.unit ?: "units",
        projectColor = projectColor,
        projectId = selectedProject?.id,
        onDismiss = { viewModel.dismissDayDetail() },
        onNavigateToLogHistory = onNavigateToLogHistory,
    )
```

Also add the `onNavigateToLogHistory` parameter to CalendarScreen's signature. Replace (line 26-28):
```kotlin
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = hiltViewModel(),
) {
```

With:
```kotlin
@Composable
fun CalendarScreen(
    onNavigateToLogHistory: (projectId: String) -> Unit = {},
    viewModel: CalendarViewModel = hiltViewModel(),
) {
```

Remove the `var showLogModal` state and the `SmartLogModal` import since they are no longer needed:
- Delete line 38: `var showLogModal by remember { mutableStateOf(false) }`
- Delete import line 20: `import com.momentum.app.ui.screens.goals.SmartLogModal`

- [ ] **Step 3: Wire CalendarScreen navigation in MomentumApp**

In `MomentumApp.kt` (line 73), update the CalendarScreen composable call:

Replace:
```kotlin
            composable(Tab.Calendar.route) { CalendarScreen() }
```

With:
```kotlin
            composable(Tab.Calendar.route) {
                CalendarScreen(
                    onNavigateToLogHistory = { projectId ->
                        navController.navigate("logs/$projectId")
                    },
                )
            }
```

- [ ] **Step 4: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/calendar/DayDetailSheet.kt app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarScreen.kt app/src/main/java/com/momentum/app/ui/MomentumApp.kt
git commit -m "feat: DayDetailSheet read-only with Edit in Log History link (spec 5.2)"
```

---

## Chunk 2: Block Negative Log Values (~100 lines changed)

### Task 3: Add Inline Validation to SmartLogModal

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/SmartLogModal.kt`

- [ ] **Step 1: Add validation state and inline error to SmartLogModal**

In `SmartLogModal.kt`, add validation logic. Replace the amount OutlinedTextField and submit Button block (lines 55-87):

Replace:
```kotlin
            // Amount input
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount ($unit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            // Note input
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
            )

            // Submit button
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: return@Button
                    if (amount > 0) {
                        onSubmit(amount, note)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            ) {
                Text("Log Progress")
            }
```

With:
```kotlin
            // Amount input with validation
            val parsedAmount = amountText.toDoubleOrNull()
            val amountError = when {
                amountText.isBlank() -> null // no error when empty (just disable button)
                parsedAmount == null -> "Enter a valid number"
                parsedAmount <= 0 -> "Amount must be greater than 0"
                else -> null
            }
            val isValid = parsedAmount != null && parsedAmount > 0

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount ($unit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = amountError != null,
                supportingText = amountError?.let { { Text(it) } },
            )

            // Note input
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
            )

            // Submit button — disabled until valid
            Button(
                onClick = {
                    val amount = parsedAmount ?: return@Button
                    onSubmit(amount, note)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            ) {
                Text("Log Progress")
            }
```

- [ ] **Step 2: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/goals/SmartLogModal.kt
git commit -m "feat: block negative log values in SmartLogModal with inline error (spec 5.3)"
```

---

### Task 4: Add Inline Validation to EditLogModal

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/logs/EditLogModal.kt`

- [ ] **Step 1: Add validation state and inline error to EditLogModal**

Replace the full `EditLogModal.kt` file content with:

```kotlin
package com.momentum.app.ui.screens.logs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.LogEntity
import com.momentum.app.ui.components.MomentumBottomSheet

@Composable
fun EditLogModal(
    log: LogEntity?,
    unit: String,
    onDismiss: () -> Unit,
    onSave: (id: String, amount: Double, note: String) -> Unit,
) {
    MomentumBottomSheet(visible = log != null, onDismiss = onDismiss) {
        val l = log ?: return@MomentumBottomSheet

        var amountText by remember(l.id) { mutableStateOf(l.amount.toString()) }
        var note by remember(l.id) { mutableStateOf(l.note) }

        val parsedAmount = amountText.toDoubleOrNull()
        val amountError = when {
            amountText.isBlank() -> null
            parsedAmount == null -> "Enter a valid number"
            parsedAmount <= 0 -> "Amount must be greater than 0"
            else -> null
        }
        val isValid = parsedAmount != null && parsedAmount > 0

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Edit Log", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount ($unit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = amountError != null,
                supportingText = amountError?.let { { Text(it) } },
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
            )

            Button(
                onClick = {
                    val amount = parsedAmount ?: return@Button
                    onSave(l.id, amount, note)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = isValid,
            ) {
                Text("Save")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
```

Key changes from original:
- Added `parsedAmount`, `amountError`, `isValid` validation logic.
- Added `isError` and `supportingText` to the amount `OutlinedTextField`.
- Button is now `enabled = isValid` — disabled when amount is blank, non-numeric, or <= 0.

- [ ] **Step 2: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/logs/EditLogModal.kt
git commit -m "feat: block negative log values in EditLogModal with inline error (spec 5.3)"
```

---

## Chunk 3: Log History — Delete with Undo + Remove BatchLogModal (~200 lines changed)

### Task 5: Add Undo-Delete to LogHistoryViewModel

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/logs/LogHistoryViewModel.kt`

- [ ] **Step 1: Add undo support to LogHistoryViewModel**

Replace the full `LogHistoryViewModel.kt` file content with:

```kotlin
package com.momentum.app.ui.screens.logs

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.LogEntity
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.repository.LogRepository
import com.momentum.app.data.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SnackbarEvent(val message: String, val actionLabel: String? = null, val onAction: (() -> Unit)? = null)

@HiltViewModel
class LogHistoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val logRepo: LogRepository,
    private val projectRepo: ProjectRepository,
) : ViewModel() {

    private val projectId: String = savedStateHandle["projectId"] ?: ""

    private val _project = MutableStateFlow<ProjectEntity?>(null)
    val project: StateFlow<ProjectEntity?> = _project.asStateFlow()

    private val _logs = MutableStateFlow<List<LogEntity>>(emptyList())
    val logs: StateFlow<List<LogEntity>> = _logs.asStateFlow()

    private val _hasMore = MutableStateFlow(true)
    val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()

    private val _snackbarEvent = MutableSharedFlow<SnackbarEvent>()
    val snackbarEvent: SharedFlow<SnackbarEvent> = _snackbarEvent.asSharedFlow()

    private var currentPage = 0
    private val pageSize = 20

    init {
        viewModelScope.launch {
            _project.value = projectRepo.getById(projectId)
            loadMore()
        }
    }

    fun loadMore() {
        viewModelScope.launch {
            val page = logRepo.getLogsPaginated(projectId, currentPage, pageSize)
            if (page.size < pageSize) _hasMore.value = false
            _logs.value = _logs.value + page
            currentPage++
        }
    }

    fun editLog(id: String, amount: Double, note: String) {
        viewModelScope.launch {
            logRepo.updateLog(id, amount, note)
            refresh()
        }
    }

    fun deleteLog(logEntity: LogEntity) {
        viewModelScope.launch {
            logRepo.deleteLog(logEntity.id)
            refresh()
            _snackbarEvent.emit(
                SnackbarEvent(
                    message = "Log deleted",
                    actionLabel = "UNDO",
                    onAction = { undoDelete(logEntity) },
                )
            )
        }
    }

    private fun undoDelete(logEntity: LogEntity) {
        viewModelScope.launch {
            logRepo.reInsertLog(logEntity)
            refresh()
        }
    }

    private fun refresh() {
        currentPage = 0
        _hasMore.value = true
        _logs.value = emptyList()
        loadMore()
    }
}
```

Key changes from original:
- Removed `batchAddLogs` function entirely.
- Changed `deleteLog(id: String)` to `deleteLog(logEntity: LogEntity)` so the full entity is available for undo.
- Added `SnackbarEvent` data class and `_snackbarEvent: MutableSharedFlow`.
- Added `undoDelete(logEntity)` that re-inserts the log.

- [ ] **Step 2: Add `reInsertLog` to LogRepository**

In `LogRepository.kt` (line 43), after the `deleteLog` function, add:

```kotlin
    suspend fun reInsertLog(log: LogEntity) = logDao.upsert(log)
```

This uses the existing `upsert` method on `LogDao` which handles insert-or-update via `@Upsert`.

- [ ] **Step 3: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/logs/LogHistoryViewModel.kt app/src/main/java/com/momentum/app/data/repository/LogRepository.kt
git commit -m "feat: add undo-delete support to LogHistoryViewModel (spec 6.1)"
```

---

### Task 6: Update LogHistoryScreen — Undo Snackbar + Remove BatchLogModal

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/logs/LogHistoryScreen.kt`
- Delete: `app/src/main/java/com/momentum/app/ui/screens/logs/BatchLogModal.kt`

- [ ] **Step 1: Rewrite LogHistoryScreen with snackbar and without batch log**

Replace the full `LogHistoryScreen.kt` file content with:

```kotlin
package com.momentum.app.ui.screens.logs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.LogEntity
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogHistoryScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: LogHistoryViewModel = hiltViewModel(),
) {
    val project by viewModel.project.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val hasMore by viewModel.hasMore.collectAsState()

    var editingLog by remember { mutableStateOf<LogEntity?>(null) }

    val p = project
    val unit = p?.unit ?: "units"
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Collect snackbar events
    LaunchedEffect(Unit) {
        viewModel.snackbarEvent.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                event.onAction?.invoke()
            }
        }
    }

    // Load more when reaching end
    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= logs.size - 3 && hasMore
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    // Group logs by date
    val grouped = logs.groupBy { it.date }.toSortedMap(compareByDescending { it })

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Log History${p?.let { " — ${it.name}" } ?: ""}") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (logs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text("No logs yet", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                grouped.forEach { (date, dateLogs) ->
                    item(key = "header_$date") {
                        Text(
                            DateUtils.formatDisplay(date),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    items(dateLogs, key = { it.id }) { log ->
                        LogRow(
                            log = log,
                            unit = unit,
                            onClick = { editingLog = log },
                            onDelete = { viewModel.deleteLog(log) },
                        )
                    }
                }

                if (hasMore) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
        }
    }

    // Edit log modal
    EditLogModal(
        log = editingLog,
        unit = unit,
        onDismiss = { editingLog = null },
        onSave = { id, amount, note -> viewModel.editLog(id, amount, note) },
    )
}

@Composable
private fun LogRow(
    log: LogEntity,
    unit: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "%.1f %s".format(log.amount, unit),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (log.note.isNotBlank()) {
                Text(
                    log.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Outlined.Delete,
                contentDescription = "Delete",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
```

Key changes from original:
- Removed `var showBatchLog` state variable.
- Removed the batch add icon from the `TopAppBar` actions.
- Removed the `BatchLogModal` call and its `if (p != null)` block.
- Removed import for `Icons.Default.Add`.
- Added `SnackbarHost` to the `Scaffold`.
- Added `LaunchedEffect` collecting `viewModel.snackbarEvent` to show undo snackbar.
- Added `kotlinx.coroutines.launch` import.
- Changed `onDelete` to pass `viewModel.deleteLog(log)` (full entity, not just ID).

- [ ] **Step 2: Delete BatchLogModal.kt**

Run:
```bash
cd /Users/akhilsaxena/Documents/Repositories/momentum-android && git rm app/src/main/java/com/momentum/app/ui/screens/logs/BatchLogModal.kt
```

- [ ] **Step 3: Verify build compiles**

Run: `export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5`

Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/logs/LogHistoryScreen.kt app/src/main/java/com/momentum/app/ui/screens/logs/BatchLogModal.kt
git commit -m "feat: log delete with undo snackbar + remove BatchLogModal (spec 6.1, 6.2)"
```

---

### Task 7: Final Build Verification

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
- [ ] Calendar: Today's date shows a small accent dot below the number (current month only)
- [ ] Calendar: Navigating to previous/next month — no today dot visible
- [ ] Calendar: Tap a day with logs — DayDetailSheet opens read-only (no "Log Progress" button)
- [ ] Calendar: DayDetailSheet shows "Edit in Log History →" link below logs
- [ ] Calendar: Tapping the link navigates to LogHistoryScreen for that goal
- [ ] SmartLogModal: Entering 0 or negative value shows inline error, button disabled
- [ ] SmartLogModal: Empty field has disabled button but no error text
- [ ] SmartLogModal: Valid positive number enables button
- [ ] EditLogModal: Same validation behavior as SmartLogModal
- [ ] Log History: No batch add icon in the top bar
- [ ] Log History: Tapping delete icon removes log, shows "Log deleted — UNDO" snackbar
- [ ] Log History: Tapping UNDO restores the deleted log
- [ ] Log History: Snackbar disappears after ~5 seconds if not interacted with
