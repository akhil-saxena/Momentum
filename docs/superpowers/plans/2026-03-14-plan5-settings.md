# Settings & Preferences Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Restructure the Settings screen into clean sections (Appearance, Notifications, Backup, Data, About), replace the dark-mode toggle with a three-way theme selector (System/Light/Dark), fix notifications with proper permission handling, add two-step delete-all confirmation, and add inline Terms of Service and Privacy Policy screens.

**Architecture:** Add a `Flow`-based query to `SettingsDao` so `Theme.kt` can reactively read the theme mode. Store `"theme_mode"` key in the settings table. `MainActivity` collects the Flow and passes the resolved `darkTheme` Boolean down to `MomentumTheme`. Settings screen is restructured in-place. Two new composable screens (`TermsScreen`, `PrivacyScreen`) are added as navigation destinations. Notification permission is requested at toggle-on time using `rememberLauncherForActivityResult`.

**Tech Stack:** Kotlin, Jetpack Compose, Material3, Hilt, Room, WorkManager

**Spec:** `docs/superpowers/specs/2026-03-14-app-polish-design.md` -- Sections 7.0-7.2, 7.4-7.6

**Depends on:** Plan 1 (Foundation) should be applied first. Plan 1 adds settings icon to CalendarScreen and wires `onNavigateToSettings` in MomentumApp. If Plan 1 is not yet applied, Task 1 of this plan handles the same wiring as a prerequisite.

---

## File Structure

| Action | File | Responsibility |
|--------|------|---------------|
| Modify | `app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt` | Add `Flow`-based `observeValue()` query |
| Modify | `app/src/main/java/com/momentum/app/ui/theme/Theme.kt` | Accept `themeMode` parameter in `MomentumTheme` |
| Modify | `app/src/main/java/com/momentum/app/MainActivity.kt` | Collect theme mode Flow, pass to `MomentumTheme` |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/settings/SettingsViewModel.kt` | Replace `darkMode` with `themeMode`, add `deleteAllData()`, add notification permission state |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/settings/SettingsScreen.kt` | Full restructure: segmented theme button, notification row with time, backup section, delete-all two-step, about section with nav links |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/settings/BackupSheet.kt` | Remove Google Drive placeholder and delete-all (moved to main settings) |
| Create | `app/src/main/java/com/momentum/app/ui/screens/settings/TermsScreen.kt` | Terms of Service inline text screen |
| Create | `app/src/main/java/com/momentum/app/ui/screens/settings/PrivacyScreen.kt` | Privacy Policy inline text screen |
| Modify | `app/src/main/java/com/momentum/app/ui/MomentumApp.kt` | Add routes for `terms` and `privacy` screens, pass nav callbacks to SettingsScreen |
| Modify | `app/src/main/java/com/momentum/app/util/NotificationUtils.kt` | Improve notification content with goal count, use app icon |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarScreen.kt` | Add `onNavigateToSettings` parameter + gear icon (if Plan 1 not yet applied) |

---

## Chunk 1: SettingsDao Flow + Theme Mode (~200 lines)

### Task 1: Add Flow-based query to SettingsDao

**Files:**
- Modify: `app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt`

- [ ] **Step 1: Add `observeValue` Flow query**

In `SettingsDao.kt` (line 8, after the existing `get` query), add a new query that returns `Flow<String?>`:

```kotlin
// app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt
package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.SettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Query("SELECT value FROM settings WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM settings WHERE `key` = :key")
    fun observeValue(key: String): Flow<String?>

    @Upsert
    suspend fun set(entity: SettingsEntity)
}
```

- [ ] **Step 2: Verify build compiles**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt
git commit -m "feat: add Flow-based observeValue query to SettingsDao"
```

---

### Task 2: Update Theme.kt to accept theme mode parameter

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/theme/Theme.kt`

- [ ] **Step 1: Add ThemeMode enum and update MomentumTheme signature**

Replace the `MomentumTheme` composable (lines 41-51) with a version that accepts an optional `themeMode` string. The existing `darkTheme` parameter is kept for backward compatibility, but `themeMode` takes precedence when provided.

Replace lines 41-51 of `Theme.kt` with:

```kotlin
enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.find { it.key == key } ?: SYSTEM
    }
}

@Composable
fun MomentumTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MomentumTypography,
        content = content,
    )
}
```

Note: `LightColors` and `DarkColors` need to remain accessible (not `private`). Check if they are currently `private val` -- in the current code they are `private val`. Remove the `private` modifier from both:

Line 15: Change `private val LightColors` to `val LightColors`
Line 28: Change `private val DarkColors` to `val DarkColors`

(These are needed internally only by `MomentumTheme`, so they could stay private. But since the function is in the same file, `private` at file level is fine. Actually they ARE in the same file, so `private` works. Keep them private.)

Wait -- re-reading the current source: the color schemes are file-private (`private val`), and `MomentumTheme` is in the same file, so it can access them. No change needed for visibility. Just replace the composable function.

- [ ] **Step 2: Verify build compiles**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL (or compile error if callers pass `darkTheme` -- check next step)

- [ ] **Step 3: Fix any callers**

The only caller of `MomentumTheme` is `MainActivity.kt` line 19: `MomentumTheme { MomentumApp() }`. Since the old `darkTheme` parameter is removed and replaced with `themeMode` which defaults to `SYSTEM`, the call site `MomentumTheme { ... }` still compiles with no changes. However, if Plan 1 has been applied and changed the signature, adjust accordingly.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/theme/Theme.kt
git commit -m "feat: add ThemeMode enum and three-way theme support to MomentumTheme"
```

---

### Task 3: Wire theme mode Flow in MainActivity

**Files:**
- Modify: `app/src/main/java/com/momentum/app/MainActivity.kt`

- [ ] **Step 1: Collect theme_mode from SettingsDao and pass to MomentumTheme**

Replace the entire `MainActivity.kt` content with:

```kotlin
package com.momentum.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.ui.MomentumApp
import com.momentum.app.ui.theme.MomentumTheme
import com.momentum.app.ui.theme.ThemeMode
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsDao: SettingsDao

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val themeModeFlow = settingsDao.observeValue("theme_mode")

        setContent {
            val themeModeKey by themeModeFlow.collectAsState(initial = null)
            val themeMode = ThemeMode.fromKey(themeModeKey)

            MomentumTheme(themeMode = themeMode) {
                MomentumApp()
            }
        }
    }
}
```

Key changes:
- `@Inject lateinit var settingsDao: SettingsDao` -- Hilt field injection in the Activity.
- `settingsDao.observeValue("theme_mode")` returns a `Flow<String?>` that emits whenever the DB value changes.
- `ThemeMode.fromKey(null)` returns `SYSTEM` (the default).
- Theme changes apply immediately because `collectAsState` recomposes when the Flow emits.

- [ ] **Step 2: Verify build compiles**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/MainActivity.kt
git commit -m "feat: wire theme mode Flow in MainActivity for live theme switching"
```

---

## Chunk 2: SettingsViewModel Overhaul (~250 lines)

### Task 4: Rewrite SettingsViewModel with theme mode, delete-all, notification permission

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/SettingsViewModel.kt`

- [ ] **Step 1: Replace SettingsViewModel with restructured version**

Replace the entire file content:

```kotlin
package com.momentum.app.ui.screens.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.util.NotificationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDao: SettingsDao,
    private val database: MomentumDatabase,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    // Theme mode: "system", "light", "dark"
    private val _themeMode = MutableStateFlow("system")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    // Notifications
    private val _notificationsEnabled = MutableStateFlow(false)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _reminderHour = MutableStateFlow(20)
    val reminderHour: StateFlow<Int> = _reminderHour.asStateFlow()

    private val _reminderMinute = MutableStateFlow(0)
    val reminderMinute: StateFlow<Int> = _reminderMinute.asStateFlow()

    // Delete flow
    private val _deleteStep = MutableStateFlow(0) // 0=none, 1=first dialog, 2=second dialog
    val deleteStep: StateFlow<Int> = _deleteStep.asStateFlow()

    private val _dataDeleted = MutableStateFlow(false)
    val dataDeleted: StateFlow<Boolean> = _dataDeleted.asStateFlow()

    init {
        viewModelScope.launch {
            _themeMode.value = settingsDao.get("theme_mode") ?: "system"
            _notificationsEnabled.value = settingsDao.get("notifications_enabled") == "true"
            _reminderHour.value = settingsDao.get("reminder_hour")?.toIntOrNull() ?: 20
            _reminderMinute.value = settingsDao.get("reminder_minute")?.toIntOrNull() ?: 0
        }
    }

    fun setThemeMode(mode: String) {
        _themeMode.value = mode
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("theme_mode", mode))
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        _notificationsEnabled.value = enabled
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("notifications_enabled", enabled.toString()))
            if (enabled) {
                NotificationUtils.createChannel(context)
                NotificationUtils.scheduleDailyReminder(context, _reminderHour.value, _reminderMinute.value)
            } else {
                NotificationUtils.cancelAll(context)
            }
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        _reminderHour.value = hour
        _reminderMinute.value = minute
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("reminder_hour", hour.toString()))
            settingsDao.set(SettingsEntity("reminder_minute", minute.toString()))
            if (_notificationsEnabled.value) {
                NotificationUtils.scheduleDailyReminder(context, hour, minute)
            }
        }
    }

    // Two-step delete
    fun requestDelete() {
        _deleteStep.value = 1
    }

    fun confirmFirstStep() {
        _deleteStep.value = 2
    }

    fun confirmFinalDelete() {
        viewModelScope.launch {
            database.clearAllTables()
            _deleteStep.value = 0
            _dataDeleted.value = true
        }
    }

    fun cancelDelete() {
        _deleteStep.value = 0
    }

    fun formatReminderTime(): String {
        val h = _reminderHour.value
        val m = _reminderMinute.value
        val suffix = if (h >= 12) "PM" else "AM"
        val displayHour = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return "%d:%02d %s".format(displayHour, m, suffix)
    }
}
```

Key changes from current code:
- Replaced `darkMode: StateFlow<Boolean>` with `themeMode: StateFlow<String>` (values: "system", "light", "dark").
- Removed `setDarkMode()`, added `setThemeMode()`.
- Added `database: MomentumDatabase` injection for `clearAllTables()` (proper Hilt-injected singleton, no manual Room builder).
- Added two-step delete flow with `deleteStep` state (0/1/2).
- Added `formatReminderTime()` for 12-hour display.
- Added `dataDeleted` flag so the UI can show a toast/snackbar after deletion.

- [ ] **Step 2: Verify build compiles**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: Compile errors in `SettingsScreen.kt` (references `darkMode` which no longer exists). This is expected -- fixed in Task 5.

- [ ] **Step 3: Commit (with build broken -- will fix in next task)**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/settings/SettingsViewModel.kt
git commit -m "feat: rewrite SettingsViewModel with three-way theme, two-step delete, 12h time format"
```

---

## Chunk 3: Settings Screen Restructure (~400 lines)

### Task 5: Rewrite SettingsScreen with clean sections

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/SettingsScreen.kt`

- [ ] **Step 1: Replace SettingsScreen with restructured layout**

Replace the entire file content:

```kotlin
package com.momentum.app.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToTerms: () -> Unit = {},
    onNavigateToPrivacy: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val themeMode by viewModel.themeMode.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
    val reminderHour by viewModel.reminderHour.collectAsState()
    val reminderMinute by viewModel.reminderMinute.collectAsState()
    val deleteStep by viewModel.deleteStep.collectAsState()
    val dataDeleted by viewModel.dataDeleted.collectAsState()

    var showTimePicker by remember { mutableStateOf(false) }
    var showBackup by remember { mutableStateOf(false) }

    // Notification permission launcher (Android 13+)
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setNotificationsEnabled(true)
        } else {
            Toast.makeText(context, "Notification permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    // Show toast when data is deleted
    LaunchedEffect(dataDeleted) {
        if (dataDeleted) {
            Toast.makeText(context, "All data deleted", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            // ── Appearance ──────────────────────────────────────────
            SectionHeader("Appearance")
            ThemeSelectorRow(
                selectedMode = themeMode,
                onSelect = { viewModel.setThemeMode(it) },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // ── Notifications ───────────────────────────────────────
            SectionHeader("Notifications")
            SettingsRow(
                title = "Daily Reminder",
                subtitle = if (notificationsEnabled) viewModel.formatReminderTime() else null,
                trailing = {
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                // Check/request POST_NOTIFICATIONS permission on Android 13+
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPermission) {
                                        viewModel.setNotificationsEnabled(true)
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    viewModel.setNotificationsEnabled(true)
                                }
                            } else {
                                viewModel.setNotificationsEnabled(false)
                            }
                        },
                    )
                },
            )
            if (notificationsEnabled) {
                SettingsRow(
                    title = "Reminder Time",
                    subtitle = viewModel.formatReminderTime(),
                    onClick = { showTimePicker = true },
                    trailing = {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // ── Backup ──────────────────────────────────────────────
            SectionHeader("Backup")
            SettingsRow(
                title = "Export Data (JSON)",
                subtitle = "Share a full backup as JSON",
                onClick = { showBackup = true },
                trailing = {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // ── Data ────────────────────────────────────────────────
            SectionHeader("Data")
            SettingsRow(
                title = "Delete All Data",
                titleColor = MaterialTheme.colorScheme.error,
                onClick = { viewModel.requestDelete() },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // ── About ───────────────────────────────────────────────
            SectionHeader("About")
            SettingsRow(
                title = "Version",
                subtitle = "1.0.0",
            )
            SettingsRow(
                title = "Terms of Service",
                onClick = onNavigateToTerms,
                trailing = {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
            SettingsRow(
                title = "Privacy Policy",
                onClick = onNavigateToPrivacy,
                trailing = {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )

            Spacer(Modifier.height(32.dp))
        }
    }

    // ── Time Picker Dialog ──────────────────────────────────────────
    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setReminderTime(timeState.hour, timeState.minute)
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = timeState) },
        )
    }

    // ── Backup Sheet (Export JSON + CSV only, no Drive) ─────────────
    BackupSheet(
        visible = showBackup,
        onDismiss = { showBackup = false },
    )

    // ── Delete Confirmation Dialogs (Two-step) ─────────────────────
    when (deleteStep) {
        1 -> {
            AlertDialog(
                onDismissRequest = { viewModel.cancelDelete() },
                title = { Text("Delete All Data?") },
                text = {
                    Text("This will permanently delete all goals, tasks, logs, milestones, and settings.")
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.confirmFirstStep() }) {
                        Text("Continue")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.cancelDelete() }) {
                        Text("Cancel")
                    }
                },
            )
        }
        2 -> {
            AlertDialog(
                onDismissRequest = { viewModel.cancelDelete() },
                title = { Text("Are you really sure?") },
                text = {
                    Text("This cannot be undone. All your data will be permanently deleted.")
                },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.confirmFinalDelete() },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text("Delete Everything")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.cancelDelete() }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }
}

// ── Theme Selector (Segmented Button) ───────────────────────────────
@Composable
private fun ThemeSelectorRow(
    selectedMode: String,
    onSelect: (String) -> Unit,
) {
    val options = listOf("system" to "System", "light" to "Light", "dark" to "Dark")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Theme", style = MaterialTheme.typography.bodyLarge)

        SingleChoiceSegmentedButtonRow {
            options.forEachIndexed { index, (key, label) ->
                SegmentedButton(
                    selected = selectedMode == key,
                    onClick = { onSelect(key) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = options.size,
                    ),
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

// ── Reusable Row Components ─────────────────────────────────────────
@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    titleColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}
```

- [ ] **Step 2: Verify build compiles**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: May fail due to `SettingsScreen` now expecting `onNavigateToTerms` / `onNavigateToPrivacy` params that `MomentumApp.kt` doesn't pass yet. These have defaults `= {}`, so it should compile. If not, proceed to Task 7 to fix the callsite.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/settings/SettingsScreen.kt
git commit -m "feat: restructure SettingsScreen with segmented theme, permission-aware notifications, two-step delete"
```

---

### Task 6: Simplify BackupSheet (remove Drive placeholder and delete-all)

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/BackupSheet.kt`

- [ ] **Step 1: Replace BackupSheet -- keep only Export JSON and Export CSV**

Delete-all is now handled by the main SettingsScreen. Google Drive is out of scope for this plan.

Replace the entire file:

```kotlin
package com.momentum.app.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.util.ExportUtils
import kotlinx.coroutines.launch

@Composable
fun BackupSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Export Data", style = MaterialTheme.typography.titleMedium)

            Text(
                "Export your data to share or keep as a local backup.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedButton(
                onClick = {
                    scope.launch {
                        try {
                            val db = androidx.room.Room.databaseBuilder(
                                context, MomentumDatabase::class.java, "momentum.db"
                            ).build()
                            val json = ExportUtils.exportJson(db)
                            ExportUtils.shareFile(context, json, "momentum-backup.json")
                        } catch (e: Exception) {
                            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Export JSON")
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        try {
                            val db = androidx.room.Room.databaseBuilder(
                                context, MomentumDatabase::class.java, "momentum.db"
                            ).build()
                            val csv = ExportUtils.exportCsv(db)
                            ExportUtils.shareFile(context, csv, "momentum-export.csv")
                        } catch (e: Exception) {
                            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Export CSV")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
```

- [ ] **Step 2: Verify build compiles**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/settings/BackupSheet.kt
git commit -m "refactor: simplify BackupSheet to export-only, remove Drive placeholder and delete-all"
```

---

## Chunk 4: Terms, Privacy Screens + Navigation (~350 lines)

### Task 7: Create Terms of Service screen

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/screens/settings/TermsScreen.kt`

- [ ] **Step 1: Create the TermsScreen composable**

```kotlin
package com.momentum.app.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsScreen(
    onNavigateBack: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Terms of Service") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(8.dp))

            Text(
                "Terms of Service",
                style = MaterialTheme.typography.headlineSmall,
            )

            Spacer(Modifier.height(16.dp))

            Text(
                "Last updated: March 2026",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))

            SectionTitle("1. Acceptance of Terms")
            BodyText(
                "By using Momentum, you agree to these terms. If you do not agree, please do not use the app."
            )

            SectionTitle("2. Description of Service")
            BodyText(
                "Momentum is a personal goal-tracking and productivity app. It allows you to create goals, log progress, manage tasks, and track your habits over time. The app is provided as a personal tool for your own use."
            )

            SectionTitle("3. Your Data")
            BodyText(
                "All your data (goals, tasks, logs, settings) is stored locally on your device. We do not collect, transmit, or store your data on any external server. If you choose to back up your data to Google Drive, that backup is stored in your own Google account and is not accessible to us."
            )

            SectionTitle("4. No Warranties")
            BodyText(
                "Momentum is provided \"as is\" without warranties of any kind, either express or implied. We do not guarantee that the app will be error-free, uninterrupted, or meet your specific requirements. You use the app at your own discretion."
            )

            SectionTitle("5. Limitation of Liability")
            BodyText(
                "To the fullest extent permitted by law, we shall not be liable for any indirect, incidental, or consequential damages arising from your use of the app, including any loss of data."
            )

            SectionTitle("6. Your Responsibility")
            BodyText(
                "You are responsible for maintaining backups of your data. The app provides export functionality -- we recommend using it regularly. We are not responsible for data loss due to device failure, app uninstallation, or any other cause."
            )

            SectionTitle("7. Changes to Terms")
            BodyText(
                "We may update these terms from time to time. Continued use of the app after changes constitutes acceptance of the updated terms."
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(16.dp))
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun BodyText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/settings/TermsScreen.kt
git commit -m "feat: add Terms of Service inline text screen"
```

---

### Task 8: Create Privacy Policy screen

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/screens/settings/PrivacyScreen.kt`

- [ ] **Step 1: Create the PrivacyScreen composable**

```kotlin
package com.momentum.app.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(
    onNavigateBack: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privacy Policy") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(8.dp))

            Text(
                "Privacy Policy",
                style = MaterialTheme.typography.headlineSmall,
            )

            Spacer(Modifier.height(16.dp))

            Text(
                "Last updated: March 2026",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))

            PrivacySectionTitle("Data Collection")
            PrivacyBodyText(
                "Momentum does not collect any personal data. We do not use analytics, tracking pixels, crash reporters, or any form of telemetry. The app works entirely offline."
            )

            PrivacySectionTitle("Data Storage")
            PrivacyBodyText(
                "All your data -- goals, tasks, logs, milestones, and settings -- is stored locally on your device using an on-device database. Nothing is transmitted to external servers."
            )

            PrivacySectionTitle("Google Drive Backup")
            PrivacyBodyText(
                "If you choose to enable Google Drive backup, your data is uploaded to your own Google Drive account in a folder called \"Momentum Backups.\" This happens only with your explicit consent. We do not have access to your Google Drive or your backup files. You can disconnect Google Drive at any time from Settings."
            )

            PrivacySectionTitle("Third-Party Services")
            PrivacyBodyText(
                "Momentum does not integrate with any third-party analytics, advertising, or data-processing services. The only external service is Google Drive, which is entirely optional and user-initiated."
            )

            PrivacySectionTitle("Data Sharing")
            PrivacyBodyText(
                "We do not share your data with anyone. Period. Your goals, progress, and personal information stay on your device (or in your own Google Drive if you opt in to backup)."
            )

            PrivacySectionTitle("Data Deletion")
            PrivacyBodyText(
                "You can delete all your data at any time from Settings > Data > Delete All Data. This permanently removes everything from the local database. If you have Google Drive backups, you can delete those separately from your Google Drive."
            )

            PrivacySectionTitle("Children's Privacy")
            PrivacyBodyText(
                "Momentum does not knowingly collect data from children. Since we collect no data at all, this is not applicable."
            )

            PrivacySectionTitle("Changes to This Policy")
            PrivacyBodyText(
                "We may update this policy if the app's functionality changes. Any updates will be reflected in the app."
            )

            PrivacySectionTitle("Contact")
            PrivacyBodyText(
                "If you have questions about this privacy policy, you can reach us through the app's listing on Google Play."
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun PrivacySectionTitle(text: String) {
    Spacer(Modifier.height(16.dp))
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun PrivacyBodyText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/settings/PrivacyScreen.kt
git commit -m "feat: add Privacy Policy inline text screen"
```

---

### Task 9: Add navigation routes for Terms, Privacy, and settings callbacks

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/MomentumApp.kt`
- Modify: `app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarScreen.kt` (if Plan 1 not applied)

- [ ] **Step 1: Add Terms and Privacy routes to MomentumApp NavHost**

In `MomentumApp.kt`, add three new composable routes after the existing `"settings"` route (around line 96-98):

After:
```kotlin
composable("settings") {
    SettingsScreen(onNavigateBack = { navController.popBackStack() })
}
```

Replace with:
```kotlin
composable("settings") {
    SettingsScreen(
        onNavigateBack = { navController.popBackStack() },
        onNavigateToTerms = { navController.navigate("terms") },
        onNavigateToPrivacy = { navController.navigate("privacy") },
    )
}
composable("terms") {
    TermsScreen(onNavigateBack = { navController.popBackStack() })
}
composable("privacy") {
    PrivacyScreen(onNavigateBack = { navController.popBackStack() })
}
```

Add imports at the top of the file:
```kotlin
import com.momentum.app.ui.screens.settings.TermsScreen
import com.momentum.app.ui.screens.settings.PrivacyScreen
```

- [ ] **Step 2: Wire CalendarScreen settings navigation (if not already done by Plan 1)**

Check if `CalendarScreen` currently accepts `onNavigateToSettings`. Looking at the current source (read above), it does NOT accept this parameter, and `MomentumApp.kt` calls it as `CalendarScreen()` with no args.

In `MomentumApp.kt`, change line 73 from:
```kotlin
composable(Tab.Calendar.route) { CalendarScreen() }
```
To:
```kotlin
composable(Tab.Calendar.route) {
    CalendarScreen(
        onNavigateToSettings = { navController.navigate("settings") },
    )
}
```

In `CalendarScreen.kt`, add the parameter and a TopAppBar. Currently the screen has no Scaffold/TopAppBar -- it's just a `Column`. Wrap the content in a Scaffold with a TopAppBar that includes the settings gear icon.

Replace the `CalendarScreen` function signature (line 26-28) from:
```kotlin
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = hiltViewModel(),
) {
```
To:
```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onNavigateToSettings: () -> Unit = {},
    viewModel: CalendarViewModel = hiltViewModel(),
) {
```

Then wrap the existing `Column` content in a `Scaffold` with a TopAppBar. Add a settings icon in the `actions` slot:

Replace the body starting at line 46 (`Column(`) -- wrap it:

```kotlin
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Calendar",
                        style = MaterialTheme.typography.headlineLarge,
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = "Settings",
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
        ) {
            // ... existing content (chips, month nav, grid, legend) unchanged ...
        }
    }
```

Add imports to CalendarScreen.kt:
```kotlin
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
```

Note: The existing `Column` has `.padding(vertical = 8.dp)` at the top level. Move that inside the Scaffold content area.

- [ ] **Step 3: Also wire TasksScreen settings nav in MomentumApp**

In `MomentumApp.kt`, the current code at line 72 is:
```kotlin
composable(Tab.Tasks.route) { TasksScreen() }
```

Change to:
```kotlin
composable(Tab.Tasks.route) {
    TasksScreen(
        onNavigateToSettings = { navController.navigate("settings") },
    )
}
```

`TasksScreen` already accepts `onNavigateToSettings: () -> Unit = {}` (confirmed from source line 34), so this just wires the callback.

- [ ] **Step 4: Verify build compiles**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/MomentumApp.kt app/src/main/java/com/momentum/app/ui/screens/calendar/CalendarScreen.kt
git commit -m "feat: add Terms/Privacy routes, wire settings nav on all tabs including Calendar"
```

---

## Chunk 5: Notification Fixes (~100 lines)

### Task 10: Improve NotificationUtils -- better content, app icon, goal count

**Files:**
- Modify: `app/src/main/java/com/momentum/app/util/NotificationUtils.kt`

- [ ] **Step 1: Update ReminderWorker notification content**

The current notification says "Don't forget to log your progress today!" -- update it to include the number of active goals and use the app's launcher icon instead of the generic system icon.

Replace the `ReminderWorker` class (lines 58-74) with:

```kotlin
class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)

        // Count active goals for personalized message
        val goalCount = try {
            val db = androidx.room.Room.databaseBuilder(
                applicationContext,
                com.momentum.app.data.db.MomentumDatabase::class.java,
                "momentum.db",
            ).build()
            val count = db.projectDao().getAllProjects().count { it.archived == 0 }
            db.close()
            count
        } catch (_: Exception) {
            0
        }

        val contentText = if (goalCount > 0) {
            "Time to log your progress! You have $goalCount goal${if (goalCount != 1) "s" else ""} to work on today."
        } else {
            "Time to log your progress!"
        }

        val intent = android.content.Intent(
            applicationContext,
            Class.forName("com.momentum.app.MainActivity"),
        ).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                    android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = android.app.Notification.Builder(applicationContext, NotificationUtils.getChannelId())
            .setSmallIcon(com.momentum.app.R.mipmap.ic_launcher)
            .setContentTitle("Momentum")
            .setContentText(contentText)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        manager.notify(1, notification)
        return Result.success()
    }
}
```

Key improvements:
- Counts active (non-archived) goals and includes in notification text: "You have N goals to work on today."
- Uses the app's launcher icon (`R.mipmap.ic_launcher`) instead of generic `android.R.drawable.ic_dialog_info`.
- Adds a `PendingIntent` so tapping the notification opens the app.
- Uses `FLAG_IMMUTABLE` for the PendingIntent (required Android 12+).

- [ ] **Step 2: Verify build compiles**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/util/NotificationUtils.kt
git commit -m "feat: improve notification with goal count, app icon, and tap-to-open intent"
```

---

## Chunk 6: Final Build Verification

### Task 11: Full build and manual verification

**Files:** None (verification only)

- [ ] **Step 1: Run full test suite**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew testDebugUnitTest 2>&1 | tail -15
```

Expected: All tests pass

- [ ] **Step 2: Build debug APK**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Install on emulator and verify**

```bash
~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk && ~/Library/Android/sdk/platform-tools/adb shell am start -n com.momentum.app/.MainActivity
```

Verify all items:

**Settings Access (Spec 7.0):**
- [ ] Settings gear icon visible on Goals tab top bar
- [ ] Settings gear icon visible on Tasks tab top bar
- [ ] Settings gear icon visible on Calendar tab top bar
- [ ] Tapping gear on any tab navigates to Settings screen

**Settings Structure (Spec 7.1):**
- [ ] Sections: Appearance, Notifications, Backup, Data, About
- [ ] Clean layout with section headers and dividers
- [ ] No "Backup & Sync" catch-all -- backup is its own section
- [ ] Version shows "1.0.0"
- [ ] Terms of Service and Privacy Policy links in About section

**Theme Selector (Spec 7.2):**
- [ ] Three-way segmented button: System / Light / Dark
- [ ] Default is "System"
- [ ] Selecting "Light" immediately switches to light theme
- [ ] Selecting "Dark" immediately switches to dark theme
- [ ] Selecting "System" follows device setting
- [ ] Theme persists after closing and reopening Settings
- [ ] Theme persists after killing and relaunching the app

**Notifications (Spec 7.5):**
- [ ] Toggle shows "Daily Reminder" with current time when enabled
- [ ] Toggling ON on Android 13+ shows permission request dialog
- [ ] Granting permission enables notifications
- [ ] Denying permission shows toast and toggle stays off
- [ ] Reminder time row appears when enabled, shows 12-hour format (e.g., "8:00 PM")
- [ ] Tapping reminder time opens TimePicker pre-set to current time
- [ ] Changing time reschedules the WorkManager reminder

**Delete All Data (Spec 7.4):**
- [ ] "Delete All Data" row shows in red text
- [ ] Tapping shows first dialog: "This will permanently delete all goals, tasks, logs, milestones, and settings."
- [ ] First dialog has "Continue" and "Cancel" buttons
- [ ] Tapping "Continue" shows second dialog: "Are you really sure? This cannot be undone."
- [ ] Second dialog has red "Delete Everything" and "Cancel" buttons
- [ ] Tapping "Delete Everything" clears database and shows toast
- [ ] Tapping "Cancel" on either dialog dismisses without action

**Terms & Privacy (Spec 7.6):**
- [ ] Tapping "Terms of Service" navigates to scrollable text screen
- [ ] Tapping "Privacy Policy" navigates to scrollable text screen
- [ ] Both screens have back button in top bar
- [ ] Content is readable, mentions local-only data storage, no tracking
- [ ] No external links or web views

**Backup Sheet:**
- [ ] Export JSON and Export CSV still work from Backup section
- [ ] No Google Drive button (removed -- separate plan)
- [ ] No delete-all in backup sheet (moved to Data section)

- [ ] **Step 4: Commit any fixes, then final commit**

If any adjustments were needed during verification, commit them individually with descriptive messages.
