# Google Drive Auto Backup + Manual Restore Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add Google Drive backup and restore — auto-backup daily (and on significant changes), manual restore from a list of available backups, sign-in/sign-out, and backup rotation keeping the last 7 files.

**Architecture:** Google Sign-In via Credential Manager + Drive REST API v3 (no full SDK — lightweight HTTP calls with kotlinx.serialization). WorkManager for scheduled daily backup. Full JSON serialization of all 8 Room tables. Backup state persisted in SettingsDao. UI integrated into SettingsScreen with a dedicated Google Drive section.

**Tech Stack:** Kotlin, Jetpack Compose, Material3, Hilt, Room, WorkManager, Google Identity Services (Credential Manager), Google Drive REST API v3, kotlinx.serialization

**Spec:** `docs/superpowers/specs/2026-03-14-app-polish-design.md` — Section 7.3

---

## File Structure

| Action | File | Responsibility |
|--------|------|---------------|
| Modify | `build.gradle.kts` (project) | Add Google Services plugin |
| Modify | `app/build.gradle.kts` | Add Google Sign-In, Drive API, Credential Manager deps |
| Create | `app/google-services.json` | Google Cloud project config (manual step) |
| Modify | `settings.gradle.kts` | No changes needed |
| Modify | `app/src/main/AndroidManifest.xml` | Internet permission (already present) |
| Modify | `app/src/main/java/com/momentum/app/data/dao/LogDao.kt` | Add `getAllLogs()` suspend query |
| Modify | `app/src/main/java/com/momentum/app/data/dao/TaskDao.kt` | Add `getAllTasks()` suspend query |
| Modify | `app/src/main/java/com/momentum/app/data/dao/MilestoneDao.kt` | Add `getAllMilestones()` suspend query |
| Modify | `app/src/main/java/com/momentum/app/data/dao/TimerDao.kt` | Add `getAllSessions()` suspend query |
| Modify | `app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt` | Add `getAllSettings()` suspend query |
| Modify | `app/src/main/java/com/momentum/app/util/ExportUtils.kt` | Complete full JSON export/import for all tables |
| Create | `app/src/main/java/com/momentum/app/data/repository/GoogleDriveRepository.kt` | Drive REST API calls: upload, list, download, delete |
| Create | `app/src/main/java/com/momentum/app/data/repository/BackupRepository.kt` | Orchestrates backup/restore: serialize DB, call Drive, rotate files |
| Create | `app/src/main/java/com/momentum/app/worker/BackupWorker.kt` | WorkManager worker for scheduled daily backup |
| Create | `app/src/main/java/com/momentum/app/di/BackupModule.kt` | Hilt module providing GoogleDriveRepository, BackupRepository |
| Modify | `app/src/main/java/com/momentum/app/MomentumApp.kt` | Initialize WorkManager with HiltWorkerFactory |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/settings/SettingsViewModel.kt` | Add backup state, sign-in/out, trigger backup/restore |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/settings/SettingsScreen.kt` | Google Drive section in settings |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/settings/BackupSheet.kt` | Replace placeholder with real Drive backup UI |
| Create | `app/src/main/java/com/momentum/app/ui/screens/settings/DriveBackupSheet.kt` | Backup detail: last backup time, Backup Now, Restore, Sign Out |
| Create | `app/src/main/java/com/momentum/app/ui/screens/settings/RestorePickerSheet.kt` | List available backups, pick one, confirm restore |
| Modify | `app/proguard-rules.pro` | Add Google API / Credential Manager keep rules |
| Create | `app/src/test/java/com/momentum/app/util/ExportUtilsFullTest.kt` | Test full JSON round-trip serialization |

---

## Chunk 1: Google Cloud Console Setup + Dependencies (~200 lines)

### Task 1: Google Cloud Console Setup (Manual)

**Files:** None (external setup)

This task is performed manually in the Google Cloud Console. The implementation agent should output these instructions and pause for the developer to complete them.

- [ ] **Step 1: Create or select a Google Cloud project**

Go to https://console.cloud.google.com/ and create a new project named "Momentum Android" (or select an existing one).

- [ ] **Step 2: Enable the Google Drive API**

Navigate to **APIs & Services > Library**, search for "Google Drive API", and click **Enable**.

- [ ] **Step 3: Configure OAuth Consent Screen**

Navigate to **APIs & Services > OAuth consent screen**:
- User Type: **External**
- App name: "Momentum"
- User support email: saxena.akhil42@gmail.com
- Scopes: add `https://www.googleapis.com/auth/drive.file`
- Test users: add your Google account email
- Save

- [ ] **Step 4: Create OAuth 2.0 Client ID (Android)**

Navigate to **APIs & Services > Credentials > Create Credentials > OAuth client ID**:
- Application type: **Android**
- Name: "Momentum Android"
- Package name: `com.momentum.app`
- SHA-1 signing certificate fingerprint: obtain via:

```bash
# Debug keystore SHA-1:
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android 2>/dev/null | grep SHA1
```

Copy the SHA-1 and paste it. Click **Create**.

- [ ] **Step 5: Create OAuth 2.0 Client ID (Web)**

Navigate to **APIs & Services > Credentials > Create Credentials > OAuth client ID**:
- Application type: **Web application**
- Name: "Momentum Web Client"
- No redirect URIs needed
- Click **Create**
- **Copy the Client ID** — this is the `server_client_id` used in Google Sign-In (Credential Manager `GetGoogleIdOption`).

- [ ] **Step 6: Download google-services.json**

Navigate to https://console.firebase.google.com/ (Firebase uses the same GCP project):
- Add an Android app with package name `com.momentum.app` and the same SHA-1
- Download `google-services.json`
- Place it at `app/google-services.json`

Alternatively, if not using Firebase, create a minimal `google-services.json` manually with the project info. The Google Sign-In library needs the `client[].oauth_client[].client_id` entries.

- [ ] **Step 7: Add google-services.json to .gitignore**

Append to `.gitignore`:
```
app/google-services.json
```

- [ ] **Step 8: Commit .gitignore update**

```bash
git add .gitignore
git commit -m "chore: add google-services.json to gitignore"
```

---

### Task 2: Add Dependencies

**Files:**
- Modify: `build.gradle.kts` (project-level, line 7)
- Modify: `app/build.gradle.kts` (lines 1-8 plugins, lines 43-95 dependencies)
- Modify: `settings.gradle.kts` (no changes needed — google() already in repos)

- [ ] **Step 1: Add Google Services plugin to project-level build.gradle.kts**

In `/Users/akhilsaxena/Documents/Repositories/momentum-android/build.gradle.kts`, add the Google Services plugin alongside existing plugin declarations:

```kotlin
// Add after the last plugin line (line 7):
    id("com.google.gms.google-services") version "4.4.2" apply false
```

Full file becomes:
```kotlin
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.1.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.0" apply false
    id("com.google.devtools.ksp") version "2.1.0-1.0.29" apply false
    id("com.google.dagger.hilt.android") version "2.54" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.1.0" apply false
    id("com.google.gms.google-services") version "4.4.2" apply false
}
```

- [ ] **Step 2: Apply Google Services plugin in app/build.gradle.kts**

In `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/build.gradle.kts`, add to the plugins block after line 7:

```kotlin
    id("com.google.gms.google-services")
```

- [ ] **Step 3: Add Google Sign-In, Credential Manager, and Drive API dependencies**

In `app/build.gradle.kts`, add to the dependencies block (after the existing WorkManager deps, around line 76):

```kotlin
    // Google Sign-In (Credential Manager)
    implementation("com.google.android.gms:play-services-auth:21.3.0")
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    // Google Drive REST API v3 (lightweight HTTP client, no full SDK)
    implementation("com.google.api-client:google-api-client-android:2.7.1") {
        exclude(group = "org.apache.httpcomponents")
    }
    implementation("com.google.apis:google-api-services-drive:v3-rev20241206-2.0.0") {
        exclude(group = "org.apache.httpcomponents")
    }
    implementation("com.google.http-client:google-http-client-gson:1.45.1")
```

- [ ] **Step 4: Sync and verify build**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew dependencies --configuration debugRuntimeClasspath 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

**Note:** If `google-services.json` is not yet present, the build will fail with "File google-services.json is missing". The `google-services` plugin requires this file. If you need to build before the Cloud Console setup is complete, temporarily comment out `id("com.google.gms.google-services")` in `app/build.gradle.kts`. Re-enable it once `google-services.json` is in place.

- [ ] **Step 5: Commit**

```bash
git add build.gradle.kts app/build.gradle.kts
git commit -m "chore: add Google Sign-In, Credential Manager, and Drive API dependencies"
```

---

## Chunk 2: DAO Bulk Queries + Complete ExportUtils (~400 lines)

### Task 3: Add Bulk Query Methods to DAOs

**Files:**
- Modify: `app/src/main/java/com/momentum/app/data/dao/LogDao.kt` (line 49)
- Modify: `app/src/main/java/com/momentum/app/data/dao/TaskDao.kt` (line 32)
- Modify: `app/src/main/java/com/momentum/app/data/dao/MilestoneDao.kt` (line 19)
- Modify: `app/src/main/java/com/momentum/app/data/dao/TimerDao.kt` (line 19)
- Modify: `app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt` (line 13)

The existing DAOs lack `getAll*()` suspend methods needed for full backup serialization. We need bulk queries for every table.

- [ ] **Step 1: Add getAllLogs() to LogDao.kt**

In `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/data/dao/LogDao.kt`, add before the closing `}` (after line 48):

```kotlin
    @Query("SELECT * FROM logs ORDER BY date DESC")
    suspend fun getAllLogs(): List<LogEntity>
```

- [ ] **Step 2: Add getAllTasks() to TaskDao.kt**

In `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/data/dao/TaskDao.kt`, add before the closing `}` (after line 31):

```kotlin
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Insert
    suspend fun insertAll(tasks: List<TaskEntity>)
```

- [ ] **Step 3: Add getAllMilestones() to MilestoneDao.kt**

In `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/data/dao/MilestoneDao.kt`, add before the closing `}` (after line 18):

```kotlin
    @Query("SELECT * FROM milestones ORDER BY date ASC")
    suspend fun getAllMilestones(): List<MilestoneEntity>

    @Insert
    suspend fun insertAll(milestones: List<MilestoneEntity>)
```

- [ ] **Step 4: Add getAllSessions() to TimerDao.kt**

In `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/data/dao/TimerDao.kt`, add before the closing `}` (after line 18):

```kotlin
    @Query("SELECT * FROM timer_sessions ORDER BY startTime DESC")
    suspend fun getAllSessions(): List<TimerSessionEntity>

    @Insert
    suspend fun insertAll(sessions: List<TimerSessionEntity>)
```

- [ ] **Step 5: Add getAllSettings() and insertAll() to SettingsDao.kt**

In `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt`, add before the closing `}` (after line 12):

```kotlin
    @Query("SELECT * FROM settings")
    suspend fun getAllSettings(): List<SettingsEntity>

    @Upsert
    suspend fun setAll(entities: List<SettingsEntity>)
```

- [ ] **Step 6: Verify build**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/com/momentum/app/data/dao/LogDao.kt app/src/main/java/com/momentum/app/data/dao/TaskDao.kt app/src/main/java/com/momentum/app/data/dao/MilestoneDao.kt app/src/main/java/com/momentum/app/data/dao/TimerDao.kt app/src/main/java/com/momentum/app/data/dao/SettingsDao.kt
git commit -m "feat: add bulk query methods to all DAOs for full backup serialization"
```

---

### Task 4: Complete ExportUtils — Full JSON Round-trip

**Files:**
- Modify: `app/src/main/java/com/momentum/app/util/ExportUtils.kt` (full rewrite, currently 101 lines)
- Create: `app/src/test/java/com/momentum/app/util/ExportUtilsFullTest.kt`

The current ExportUtils only exports projects (and with TODO stubs for logs, tasks, milestones, tags). The import only handles projects. We need full serialization of all 8 tables and a complete restore flow.

- [ ] **Step 1: Write the round-trip test**

Create `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/test/java/com/momentum/app/util/ExportUtilsFullTest.kt`:

```kotlin
package com.momentum.app.util

import org.junit.Assert.*
import org.junit.Test
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

class ExportUtilsFullTest {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    @Test
    fun `ExportData serializes and deserializes all tables`() {
        val data = ExportUtils.ExportData(
            version = 1,
            exportedAt = "2026-03-14T10:00:00Z",
            projects = listOf(
                ExportUtils.ProjectExport(
                    id = "p1", name = "Read Books", icon = "book", color = "#E88D9B",
                    totalTarget = 12.0, startDate = "2026-01-01", deadline = "2026-12-31",
                    planningMode = "smart", unit = "books", dailyTarget = 0.033,
                    restDays = "[0,6]", archived = 0, createdAt = "2026-01-01T00:00:00Z",
                    updatedAt = null, reminderEnabled = 0, reminderHour = 20,
                    reminderMinute = 0, effortEstimate = null,
                ),
            ),
            logs = listOf(
                ExportUtils.LogExport(
                    id = "l1", projectId = "p1", date = "2026-03-14",
                    amount = 1.0, note = "Chapter 5", metric = "books",
                    createdAt = "2026-03-14T10:00:00Z", updatedAt = null,
                ),
            ),
            tasks = listOf(
                ExportUtils.TaskExport(
                    id = "t1", title = "Buy new book", dueDate = "2026-03-15",
                    dueTime = "14:00", goalId = "p1", milestoneId = null,
                    effortEstimate = null, recurring = "none",
                    completedAt = null, notes = "From bookstore",
                    createdAt = "2026-03-14T10:00:00Z", updatedAt = null,
                ),
            ),
            milestones = listOf(
                ExportUtils.MilestoneExport(
                    id = "m1", projectId = "p1", name = "6 Books Done",
                    date = "2026-06-30", targetPercent = 50.0,
                    targetUnits = null, status = "pending",
                ),
            ),
            tags = listOf(
                ExportUtils.TagExport(
                    id = "tag1", name = "Personal", color = "#6B7280",
                    createdAt = "2026-01-01T00:00:00Z",
                ),
            ),
            tagMappings = listOf(
                ExportUtils.TagMappingExport(projectId = "p1", tagId = "tag1"),
            ),
            timerSessions = listOf(
                ExportUtils.TimerSessionExport(
                    id = "ts1", projectId = "p1", startTime = "2026-03-14T09:00:00Z",
                    endTime = "2026-03-14T09:30:00Z", durationMinutes = 30.0,
                    date = "2026-03-14",
                ),
            ),
            settings = listOf(
                ExportUtils.SettingsExport(key = "dark_mode", value = "false"),
            ),
        )

        val jsonStr = json.encodeToString(data)
        val restored = json.decodeFromString<ExportUtils.ExportData>(jsonStr)

        assertEquals(1, restored.projects.size)
        assertEquals("Read Books", restored.projects[0].name)
        assertEquals(1, restored.logs.size)
        assertEquals(1.0, restored.logs[0].amount, 0.001)
        assertEquals(1, restored.tasks.size)
        assertEquals("Buy new book", restored.tasks[0].title)
        assertEquals(1, restored.milestones.size)
        assertEquals(1, restored.tags.size)
        assertEquals(1, restored.tagMappings.size)
        assertEquals(1, restored.timerSessions.size)
        assertEquals(1, restored.settings.size)
        assertEquals(1, restored.version)
    }

    @Test
    fun `ExportData handles empty collections`() {
        val data = ExportUtils.ExportData(
            version = 1,
            exportedAt = "2026-03-14T10:00:00Z",
            projects = emptyList(),
            logs = emptyList(),
            tasks = emptyList(),
            milestones = emptyList(),
            tags = emptyList(),
            tagMappings = emptyList(),
            timerSessions = emptyList(),
            settings = emptyList(),
        )
        val jsonStr = json.encodeToString(data)
        val restored = json.decodeFromString<ExportUtils.ExportData>(jsonStr)
        assertEquals(0, restored.projects.size)
        assertEquals(0, restored.logs.size)
    }

    @Test
    fun `ExportData ignores unknown keys on import`() {
        val jsonStr = """
        {
            "version": 1,
            "exportedAt": "2026-03-14T10:00:00Z",
            "projects": [],
            "logs": [],
            "tasks": [],
            "milestones": [],
            "tags": [],
            "tagMappings": [],
            "timerSessions": [],
            "settings": [],
            "futureField": "should be ignored"
        }
        """.trimIndent()
        val restored = json.decodeFromString<ExportUtils.ExportData>(jsonStr)
        assertNotNull(restored)
        assertEquals(1, restored.version)
    }
}
```

- [ ] **Step 2: Run tests — expect failure (ExportData has wrong shape)**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew testDebugUnitTest --tests "com.momentum.app.util.ExportUtilsFullTest" 2>&1 | tail -10
```

Expected: FAIL — `ExportData` doesn't yet have `version`, `exportedAt`, `tagMappings`, `timerSessions`, `settings` fields.

- [ ] **Step 3: Rewrite ExportUtils.kt with full serialization**

Replace the entire content of `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/util/ExportUtils.kt`:

```kotlin
package com.momentum.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.data.model.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant

object ExportUtils {

    val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    @Serializable
    data class ExportData(
        val version: Int = 1,
        val exportedAt: String = Instant.now().toString(),
        val projects: List<ProjectExport>,
        val logs: List<LogExport>,
        val tasks: List<TaskExport>,
        val milestones: List<MilestoneExport>,
        val tags: List<TagExport>,
        val tagMappings: List<TagMappingExport> = emptyList(),
        val timerSessions: List<TimerSessionExport> = emptyList(),
        val settings: List<SettingsExport> = emptyList(),
    )

    @Serializable
    data class ProjectExport(
        val id: String,
        val name: String,
        val icon: String,
        val color: String,
        val totalTarget: Double?,
        val startDate: String?,
        val deadline: String?,
        val planningMode: String,
        val unit: String,
        val dailyTarget: Double,
        val restDays: String,
        val archived: Int,
        val createdAt: String,
        val updatedAt: String? = null,
        val reminderEnabled: Int = 0,
        val reminderHour: Int = 20,
        val reminderMinute: Int = 0,
        val effortEstimate: Double? = null,
    )

    @Serializable
    data class LogExport(
        val id: String,
        val projectId: String,
        val date: String,
        val amount: Double,
        val note: String,
        val metric: String,
        val createdAt: String,
        val updatedAt: String? = null,
    )

    @Serializable
    data class TaskExport(
        val id: String,
        val title: String,
        val dueDate: String?,
        val dueTime: String?,
        val goalId: String?,
        val milestoneId: String? = null,
        val effortEstimate: Double? = null,
        val recurring: String? = null,
        val completedAt: String?,
        val notes: String?,
        val createdAt: String,
        val updatedAt: String? = null,
    )

    @Serializable
    data class MilestoneExport(
        val id: String,
        val projectId: String,
        val name: String,
        val date: String,
        val targetPercent: Double?,
        val targetUnits: Double?,
        val status: String,
    )

    @Serializable
    data class TagExport(
        val id: String,
        val name: String,
        val color: String,
        val createdAt: String,
    )

    @Serializable
    data class TagMappingExport(
        val projectId: String,
        val tagId: String,
    )

    @Serializable
    data class TimerSessionExport(
        val id: String,
        val projectId: String,
        val startTime: String,
        val endTime: String?,
        val durationMinutes: Double?,
        val date: String,
    )

    @Serializable
    data class SettingsExport(
        val key: String,
        val value: String,
    )

    // ── Serialization: Entity → Export ────────────────────────

    fun ProjectEntity.toExport() = ProjectExport(
        id, name, icon, color, totalTarget, startDate, deadline,
        planningMode, unit, dailyTarget, restDays, archived, createdAt,
        updatedAt, reminderEnabled, reminderHour, reminderMinute, effortEstimate,
    )

    fun LogEntity.toExport() = LogExport(
        id, projectId, date, amount, note, metric, createdAt, updatedAt,
    )

    fun TaskEntity.toExport() = TaskExport(
        id, title, dueDate, dueTime, goalId, milestoneId,
        effortEstimate, recurring, completedAt, notes, createdAt, updatedAt,
    )

    fun MilestoneEntity.toExport() = MilestoneExport(
        id, projectId, name, date, targetPercent, targetUnits, status,
    )

    fun TagEntity.toExport() = TagExport(id, name, color, createdAt)

    fun ProjectTagMap.toExport() = TagMappingExport(projectId, tagId)

    fun TimerSessionEntity.toExport() = TimerSessionExport(
        id, projectId, startTime, endTime, durationMinutes, date,
    )

    fun SettingsEntity.toExport() = SettingsExport(key, value)

    // ── Deserialization: Export → Entity ────────────────────────

    fun ProjectExport.toEntity() = ProjectEntity(
        id, name, icon, color, totalTarget, startDate, deadline,
        planningMode, unit, dailyTarget, restDays, reminderEnabled,
        reminderHour, reminderMinute, effortEstimate, archived, createdAt, updatedAt,
    )

    fun LogExport.toEntity() = LogEntity(
        id, projectId, date, amount, note, metric, createdAt, updatedAt,
    )

    fun TaskExport.toEntity() = TaskEntity(
        id, title, dueDate, dueTime, goalId, milestoneId,
        effortEstimate, recurring, completedAt, notes, createdAt, updatedAt,
    )

    fun MilestoneExport.toEntity() = MilestoneEntity(
        id, projectId, name, date, targetPercent, targetUnits, status,
    )

    fun TagExport.toEntity() = TagEntity(id, name, color, createdAt)

    fun TagMappingExport.toEntity() = ProjectTagMap(projectId, tagId)

    fun TimerSessionExport.toEntity() = TimerSessionEntity(
        id, projectId, startTime, endTime, durationMinutes, date,
    )

    fun SettingsExport.toEntity() = SettingsEntity(key, value)

    // ── Full DB Export ────────────────────────

    suspend fun exportJson(db: MomentumDatabase): String {
        val data = ExportData(
            version = 1,
            exportedAt = Instant.now().toString(),
            projects = db.projectDao().getAllProjects().map { it.toExport() },
            logs = db.logDao().getAllLogs().map { it.toExport() },
            tasks = db.taskDao().getAllTasks().map { it.toExport() },
            milestones = db.milestoneDao().getAllMilestones().map { it.toExport() },
            tags = db.tagDao().getAllTags().let { flow ->
                // getAllTags returns Flow — collect snapshot
                val list = mutableListOf<TagEntity>()
                flow.collect { list.addAll(it); return@collect }
                // Fallback: use a direct query approach instead
                emptyList()
            }.map { it.toExport() },
            tagMappings = db.tagDao().getAllMappings().map { it.toExport() },
            timerSessions = db.timerDao().getAllSessions().map { it.toExport() },
            settings = db.settingsDao().getAllSettings().map { it.toExport() },
        )
        return json.encodeToString(data)
    }

    /**
     * Builds ExportData from the database using suspend DAO calls.
     * This avoids the Flow issue with TagDao.getAllTags().
     */
    suspend fun buildExportData(db: MomentumDatabase): ExportData {
        return ExportData(
            version = 1,
            exportedAt = Instant.now().toString(),
            projects = db.projectDao().getAllProjects().map { it.toExport() },
            logs = db.logDao().getAllLogs().map { it.toExport() },
            tasks = db.taskDao().getAllTasks().map { it.toExport() },
            milestones = db.milestoneDao().getAllMilestones().map { it.toExport() },
            tags = db.tagDao().getAllMappings().let {
                // Tags need a suspend query — we'll add one in the DAO step
                emptyList()
            },
            tagMappings = db.tagDao().getAllMappings().map { it.toExport() },
            timerSessions = db.timerDao().getAllSessions().map { it.toExport() },
            settings = db.settingsDao().getAllSettings().map { it.toExport() },
        )
    }

    // ── Full DB Import (Clear + Re-insert) ────────────────────────

    suspend fun importJson(db: MomentumDatabase, jsonStr: String) {
        val data = json.decodeFromString<ExportData>(jsonStr)

        // Clear all tables
        db.clearAllTables()

        // Re-insert all data
        data.projects.forEach { db.projectDao().upsert(it.toEntity()) }
        data.logs.forEach { db.logDao().upsert(it.toEntity()) }
        data.tasks.forEach { db.taskDao().upsert(it.toEntity()) }
        data.milestones.forEach { db.milestoneDao().upsert(it.toEntity()) }
        data.tags.forEach { db.tagDao().upsert(it.toEntity()) }
        data.tagMappings.forEach { db.tagDao().addTagMapping(it.toEntity()) }
        data.timerSessions.forEach { db.timerDao().insert(it.toEntity()) }
        data.settings.forEach { db.settingsDao().set(it.toEntity()) }
    }

    // ── CSV Export ────────────────────────

    suspend fun exportCsv(db: MomentumDatabase): String {
        val sb = StringBuilder()
        sb.appendLine("project_id,project_name,date,amount,note,metric")
        val logs = db.logDao().getAllLogs()
        val projectNames = db.projectDao().getAllProjects().associate { it.id to it.name }
        logs.forEach { log ->
            val name = projectNames[log.projectId] ?: "Unknown"
            sb.appendLine("${log.projectId},\"$name\",${log.date},${log.amount},\"${log.note}\",${log.metric}")
        }
        return sb.toString()
    }

    // ── Share Helper ────────────────────────

    fun shareFile(context: Context, content: String, filename: String) {
        val file = File(context.cacheDir, filename)
        file.writeText(content)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export"))
    }
}
```

**Important note:** The `TagDao.getAllTags()` returns a `Flow`, not a suspend list. We need to add a suspend `getAllTagsList()` query. Add to `TagDao.kt` (before closing `}`):

```kotlin
    @Query("SELECT * FROM tags ORDER BY name ASC")
    suspend fun getAllTagsList(): List<TagEntity>
```

Then update the `buildExportData` method to use `db.tagDao().getAllTagsList()` instead of the Flow-based call. And fix the `exportJson` method similarly. The final working version of `exportJson` should be:

```kotlin
    suspend fun exportJson(db: MomentumDatabase): String {
        val data = ExportData(
            version = 1,
            exportedAt = Instant.now().toString(),
            projects = db.projectDao().getAllProjects().map { it.toExport() },
            logs = db.logDao().getAllLogs().map { it.toExport() },
            tasks = db.taskDao().getAllTasks().map { it.toExport() },
            milestones = db.milestoneDao().getAllMilestones().map { it.toExport() },
            tags = db.tagDao().getAllTagsList().map { it.toExport() },
            tagMappings = db.tagDao().getAllMappings().map { it.toExport() },
            timerSessions = db.timerDao().getAllSessions().map { it.toExport() },
            settings = db.settingsDao().getAllSettings().map { it.toExport() },
        )
        return json.encodeToString(data)
    }
```

Remove the now-unnecessary `buildExportData` method (it was a workaround). The single `exportJson` method handles everything.

- [ ] **Step 4: Add getAllTagsList() to TagDao.kt**

In `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/data/dao/TagDao.kt`, add before closing `}`:

```kotlin
    @Query("SELECT * FROM tags ORDER BY name ASC")
    suspend fun getAllTagsList(): List<TagEntity>
```

- [ ] **Step 5: Run tests**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew testDebugUnitTest --tests "com.momentum.app.util.ExportUtilsFullTest" 2>&1 | tail -10
```

Expected: PASS — all 3 tests green

- [ ] **Step 6: Verify full build**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/com/momentum/app/util/ExportUtils.kt app/src/main/java/com/momentum/app/data/dao/TagDao.kt app/src/test/java/com/momentum/app/util/ExportUtilsFullTest.kt
git commit -m "feat: complete ExportUtils with full JSON round-trip for all 8 Room tables"
```

---

## Chunk 3: Google Sign-In + Drive API Repository (~500 lines)

### Task 5: GoogleDriveRepository — Sign-In and Drive REST Calls

**Files:**
- Create: `app/src/main/java/com/momentum/app/data/repository/GoogleDriveRepository.kt`

This class handles all Google Drive interactions: authentication, file upload, file listing, file download, and file deletion. It uses the Google Drive REST API v3 via the `google-api-services-drive` library.

- [ ] **Step 1: Create GoogleDriveRepository**

Create `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/data/repository/GoogleDriveRepository.kt`:

```kotlin
package com.momentum.app.data.repository

import android.content.Context
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.ByteArrayContent
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.google.api.services.drive.model.File as DriveFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class DriveBackupFile(
    val id: String,
    val name: String,
    val createdTime: String,
    val size: Long,
)

@Singleton
class GoogleDriveRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private var driveService: Drive? = null

    /**
     * Initialize the Drive service with the signed-in account email.
     * Must be called after successful Google Sign-In.
     */
    fun initialize(accountEmail: String) {
        val credential = GoogleAccountCredential.usingOAuth2(
            context,
            listOf(DriveScopes.DRIVE_FILE),
        )
        credential.selectedAccountName = accountEmail

        driveService = Drive.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            credential,
        )
            .setApplicationName("Momentum")
            .build()
    }

    fun isInitialized(): Boolean = driveService != null

    fun disconnect() {
        driveService = null
    }

    /**
     * Get or create the "Momentum Backups" folder in the user's Drive root.
     * Returns the folder's Drive file ID.
     */
    suspend fun getOrCreateBackupFolder(): String = withContext(Dispatchers.IO) {
        val drive = requireDrive()

        // Search for existing folder
        val query = "name = 'Momentum Backups' and mimeType = 'application/vnd.google-apps.folder' and trashed = false"
        val result = drive.files().list()
            .setQ(query)
            .setSpaces("drive")
            .setFields("files(id, name)")
            .execute()

        if (result.files.isNotEmpty()) {
            return@withContext result.files[0].id
        }

        // Create folder
        val folderMetadata = DriveFile().apply {
            name = "Momentum Backups"
            mimeType = "application/vnd.google-apps.folder"
        }
        val folder = drive.files().create(folderMetadata)
            .setFields("id")
            .execute()

        folder.id
    }

    /**
     * Upload a JSON backup file to the Momentum Backups folder.
     * If a file with the same name exists, it is updated (overwritten).
     */
    suspend fun uploadBackup(
        folderId: String,
        fileName: String,
        jsonContent: String,
    ): String = withContext(Dispatchers.IO) {
        val drive = requireDrive()

        // Check if file already exists (same day backup update)
        val existingQuery = "name = '$fileName' and '$folderId' in parents and trashed = false"
        val existing = drive.files().list()
            .setQ(existingQuery)
            .setSpaces("drive")
            .setFields("files(id)")
            .execute()

        val content = ByteArrayContent.fromString("application/json", jsonContent)

        if (existing.files.isNotEmpty()) {
            // Update existing file
            val fileId = existing.files[0].id
            drive.files().update(fileId, null, content).execute()
            return@withContext fileId
        }

        // Create new file
        val fileMetadata = DriveFile().apply {
            name = fileName
            parents = listOf(folderId)
        }
        val file = drive.files().create(fileMetadata, content)
            .setFields("id")
            .execute()

        file.id
    }

    /**
     * List all backup files in the Momentum Backups folder, sorted by creation time descending.
     */
    suspend fun listBackups(folderId: String): List<DriveBackupFile> = withContext(Dispatchers.IO) {
        val drive = requireDrive()

        val query = "'$folderId' in parents and mimeType = 'application/json' and trashed = false"
        val result = drive.files().list()
            .setQ(query)
            .setSpaces("drive")
            .setFields("files(id, name, createdTime, size)")
            .setOrderBy("createdTime desc")
            .execute()

        result.files.map { file ->
            DriveBackupFile(
                id = file.id,
                name = file.name,
                createdTime = file.createdTime?.toStringRfc3339() ?: "",
                size = file.getSize() ?: 0L,
            )
        }
    }

    /**
     * Download the content of a backup file by its Drive file ID.
     */
    suspend fun downloadBackup(fileId: String): String = withContext(Dispatchers.IO) {
        val drive = requireDrive()
        val outputStream = ByteArrayOutputStream()
        drive.files().get(fileId).executeMediaAndDownloadTo(outputStream)
        outputStream.toString("UTF-8")
    }

    /**
     * Delete a backup file by its Drive file ID.
     */
    suspend fun deleteBackup(fileId: String) = withContext(Dispatchers.IO) {
        val drive = requireDrive()
        drive.files().delete(fileId).execute()
    }

    /**
     * Keep only the most recent [keepCount] backups. Delete older ones.
     */
    suspend fun rotateBackups(folderId: String, keepCount: Int = 7) {
        val backups = listBackups(folderId)
        if (backups.size > keepCount) {
            val toDelete = backups.drop(keepCount) // Already sorted desc by createdTime
            toDelete.forEach { deleteBackup(it.id) }
        }
    }

    private fun requireDrive(): Drive {
        return driveService ?: throw IllegalStateException(
            "Google Drive not initialized. Call initialize() after sign-in."
        )
    }
}
```

- [ ] **Step 2: Verify build**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/data/repository/GoogleDriveRepository.kt
git commit -m "feat: add GoogleDriveRepository with Drive REST API v3 calls"
```

---

### Task 6: BackupRepository — Orchestration Layer

**Files:**
- Create: `app/src/main/java/com/momentum/app/data/repository/BackupRepository.kt`

This repository ties together ExportUtils (serialization) and GoogleDriveRepository (Drive I/O) to provide high-level backup/restore operations.

- [ ] **Step 1: Create BackupRepository**

Create `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/data/repository/BackupRepository.kt`:

```kotlin
package com.momentum.app.data.repository

import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.util.ExportUtils
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepository @Inject constructor(
    private val db: MomentumDatabase,
    private val driveRepo: GoogleDriveRepository,
    private val settingsDao: SettingsDao,
) {
    companion object {
        const val KEY_DRIVE_EMAIL = "drive_account_email"
        const val KEY_LAST_BACKUP_TIME = "last_backup_time"
        const val KEY_LOG_COUNT_AT_LAST_BACKUP = "log_count_at_last_backup"
        private const val BACKUP_RETENTION = 7
    }

    /**
     * Perform a full backup to Google Drive.
     * 1. Serialize all Room tables to JSON
     * 2. Upload to "Momentum Backups" folder
     * 3. Rotate old backups (keep 7)
     * 4. Update last-backup timestamp in settings
     */
    suspend fun performBackup(): Result<Unit> = runCatching {
        val jsonContent = ExportUtils.exportJson(db)
        val folderId = driveRepo.getOrCreateBackupFolder()
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val fileName = "momentum-backup-$today.json"

        driveRepo.uploadBackup(folderId, fileName, jsonContent)
        driveRepo.rotateBackups(folderId, BACKUP_RETENTION)

        // Record backup timestamp and current log count
        val now = Instant.now().toString()
        settingsDao.set(SettingsEntity(KEY_LAST_BACKUP_TIME, now))
        val logCount = db.logDao().getAllLogs().size
        settingsDao.set(SettingsEntity(KEY_LOG_COUNT_AT_LAST_BACKUP, logCount.toString()))
    }

    /**
     * List available backups from Google Drive.
     */
    suspend fun listAvailableBackups(): Result<List<DriveBackupFile>> = runCatching {
        val folderId = driveRepo.getOrCreateBackupFolder()
        driveRepo.listBackups(folderId)
    }

    /**
     * Restore from a specific backup file.
     * Clears all current data and imports from the selected backup.
     */
    suspend fun restoreFromBackup(fileId: String): Result<Unit> = runCatching {
        val jsonContent = driveRepo.downloadBackup(fileId)
        ExportUtils.importJson(db, jsonContent)
    }

    /**
     * Check if a backup is needed due to significant changes.
     * Returns true if 10+ new logs have been added since last backup.
     */
    suspend fun isSignificantChangeBackupNeeded(): Boolean {
        val lastCountStr = settingsDao.get(KEY_LOG_COUNT_AT_LAST_BACKUP) ?: "0"
        val lastCount = lastCountStr.toIntOrNull() ?: 0
        val currentCount = db.logDao().getAllLogs().size
        return (currentCount - lastCount) >= 10
    }

    /**
     * Get the signed-in Drive account email, or null if not signed in.
     */
    suspend fun getSignedInEmail(): String? {
        return settingsDao.get(KEY_DRIVE_EMAIL)
    }

    /**
     * Save the signed-in account email after Google Sign-In.
     */
    suspend fun saveSignedInEmail(email: String) {
        settingsDao.set(SettingsEntity(KEY_DRIVE_EMAIL, email))
        driveRepo.initialize(email)
    }

    /**
     * Sign out: clear saved email and disconnect Drive.
     */
    suspend fun signOut() {
        settingsDao.set(SettingsEntity(KEY_DRIVE_EMAIL, ""))
        settingsDao.set(SettingsEntity(KEY_LAST_BACKUP_TIME, ""))
        settingsDao.set(SettingsEntity(KEY_LOG_COUNT_AT_LAST_BACKUP, ""))
        driveRepo.disconnect()
    }

    /**
     * Get the last backup timestamp (ISO instant string), or null if never backed up.
     */
    suspend fun getLastBackupTime(): String? {
        val value = settingsDao.get(KEY_LAST_BACKUP_TIME)
        return if (value.isNullOrBlank()) null else value
    }

    /**
     * Re-initialize Drive service from saved credentials on app start.
     * Call this in Application.onCreate or ViewModel init.
     */
    suspend fun initializeFromSavedCredentials() {
        val email = settingsDao.get(KEY_DRIVE_EMAIL)
        if (!email.isNullOrBlank()) {
            driveRepo.initialize(email)
        }
    }
}
```

- [ ] **Step 2: Verify build**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/data/repository/BackupRepository.kt
git commit -m "feat: add BackupRepository orchestrating JSON export and Drive upload"
```

---

### Task 7: Hilt DI Module for Backup

**Files:**
- Create: `app/src/main/java/com/momentum/app/di/BackupModule.kt`

- [ ] **Step 1: Create BackupModule**

Create `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/di/BackupModule.kt`:

```kotlin
package com.momentum.app.di

import android.content.Context
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.data.repository.BackupRepository
import com.momentum.app.data.repository.GoogleDriveRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BackupModule {

    @Provides
    @Singleton
    fun provideGoogleDriveRepository(
        @ApplicationContext context: Context,
    ): GoogleDriveRepository {
        return GoogleDriveRepository(context)
    }

    @Provides
    @Singleton
    fun provideBackupRepository(
        db: MomentumDatabase,
        driveRepo: GoogleDriveRepository,
        settingsDao: SettingsDao,
    ): BackupRepository {
        return BackupRepository(db, driveRepo, settingsDao)
    }
}
```

- [ ] **Step 2: Verify build**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/di/BackupModule.kt
git commit -m "feat: add Hilt BackupModule for DI of Drive and Backup repositories"
```

---

## Chunk 4: WorkManager Scheduled Backup (~250 lines)

### Task 8: BackupWorker + WorkManager Initialization

**Files:**
- Create: `app/src/main/java/com/momentum/app/worker/BackupWorker.kt`
- Modify: `app/src/main/java/com/momentum/app/MomentumApp.kt` (currently 7 lines)
- Modify: `app/proguard-rules.pro` (line 27)

- [ ] **Step 1: Create BackupWorker**

Create `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/worker/BackupWorker.kt`:

```kotlin
package com.momentum.app.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.momentum.app.data.repository.BackupRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class BackupWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val backupRepository: BackupRepository,
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val TAG = "BackupWorker"
        const val WORK_NAME = "momentum_daily_backup"
    }

    override suspend fun doWork(): Result {
        return try {
            // Re-initialize Drive from saved credentials
            backupRepository.initializeFromSavedCredentials()

            // Check if signed in
            val email = backupRepository.getSignedInEmail()
            if (email.isNullOrBlank()) {
                Log.d(TAG, "No Drive account signed in, skipping backup")
                return Result.success()
            }

            // Perform backup
            backupRepository.performBackup()
                .onSuccess { Log.d(TAG, "Backup completed successfully") }
                .onFailure { Log.e(TAG, "Backup failed", it) }

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "BackupWorker failed", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
```

- [ ] **Step 2: Update MomentumApp.kt with WorkManager + HiltWorkerFactory**

Replace the content of `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/MomentumApp.kt`:

```kotlin
package com.momentum.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.*
import com.momentum.app.worker.BackupWorker
import dagger.hilt.android.HiltAndroidApp
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class MomentumApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        scheduleDailyBackup()
    }

    private fun scheduleDailyBackup() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val backupRequest = PeriodicWorkRequestBuilder<BackupWorker>(
            repeatInterval = 24,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
        )
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkManager.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS,
            )
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            BackupWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            backupRequest,
        )
    }
}
```

- [ ] **Step 3: Update proguard-rules.pro**

In `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/proguard-rules.pro`, add after line 27 (`-keep class com.momentum.app.util.ReminderWorker { *; }`):

```
-keep class com.momentum.app.worker.BackupWorker { *; }

# Google API Client
-keep class com.google.api.** { *; }
-keep class com.google.http.** { *; }
-dontwarn com.google.api.client.**
-dontwarn org.apache.http.**
-dontwarn com.google.common.**

# Credential Manager
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.** { *; }
```

- [ ] **Step 4: Verify build**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/worker/BackupWorker.kt app/src/main/java/com/momentum/app/MomentumApp.kt app/proguard-rules.pro
git commit -m "feat: add BackupWorker with daily WorkManager schedule and Hilt integration"
```

---

## Chunk 5: Settings UI — Google Drive Sign-In + Backup Controls (~600 lines)

### Task 9: Update SettingsViewModel with Google Sign-In + Backup State

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/SettingsViewModel.kt` (currently 75 lines)

- [ ] **Step 1: Extend SettingsViewModel with backup state and actions**

Replace the full content of `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/ui/screens/settings/SettingsViewModel.kt`:

```kotlin
package com.momentum.app.ui.screens.settings

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.data.repository.BackupRepository
import com.momentum.app.data.repository.DriveBackupFile
import com.momentum.app.util.NotificationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDao: SettingsDao,
    private val backupRepository: BackupRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    // ── Existing Settings State ──

    private val _darkMode = MutableStateFlow(false)
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(false)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _reminderHour = MutableStateFlow(20)
    val reminderHour: StateFlow<Int> = _reminderHour.asStateFlow()

    private val _reminderMinute = MutableStateFlow(0)
    val reminderMinute: StateFlow<Int> = _reminderMinute.asStateFlow()

    // ── Google Drive Backup State ──

    private val _driveEmail = MutableStateFlow<String?>(null)
    val driveEmail: StateFlow<String?> = _driveEmail.asStateFlow()

    private val _lastBackupTime = MutableStateFlow<String?>(null)
    val lastBackupTime: StateFlow<String?> = _lastBackupTime.asStateFlow()

    private val _lastBackupRelative = MutableStateFlow<String?>(null)
    val lastBackupRelative: StateFlow<String?> = _lastBackupRelative.asStateFlow()

    private val _isBackingUp = MutableStateFlow(false)
    val isBackingUp: StateFlow<Boolean> = _isBackingUp.asStateFlow()

    private val _isRestoring = MutableStateFlow(false)
    val isRestoring: StateFlow<Boolean> = _isRestoring.asStateFlow()

    private val _availableBackups = MutableStateFlow<List<DriveBackupFile>>(emptyList())
    val availableBackups: StateFlow<List<DriveBackupFile>> = _availableBackups.asStateFlow()

    private val _backupError = MutableStateFlow<String?>(null)
    val backupError: StateFlow<String?> = _backupError.asStateFlow()

    private val _restoreSuccess = MutableStateFlow(false)
    val restoreSuccess: StateFlow<Boolean> = _restoreSuccess.asStateFlow()

    init {
        viewModelScope.launch {
            // Load existing settings
            _darkMode.value = settingsDao.get("dark_mode") == "true"
            _notificationsEnabled.value = settingsDao.get("notifications_enabled") == "true"
            _reminderHour.value = settingsDao.get("reminder_hour")?.toIntOrNull() ?: 20
            _reminderMinute.value = settingsDao.get("reminder_minute")?.toIntOrNull() ?: 0

            // Load Drive state
            val email = backupRepository.getSignedInEmail()
            _driveEmail.value = email
            if (!email.isNullOrBlank()) {
                backupRepository.initializeFromSavedCredentials()
            }
            refreshLastBackupTime()
        }
    }

    // ── Existing Settings Methods ──

    fun setDarkMode(enabled: Boolean) {
        _darkMode.value = enabled
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("dark_mode", enabled.toString()))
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

    // ── Google Sign-In ──

    /**
     * SERVER_CLIENT_ID is the Web OAuth client ID from Google Cloud Console.
     * This must match the Web client created in Task 1, Step 5.
     * Replace with your actual Web client ID.
     */
    companion object {
        // TODO: Replace with actual Web Client ID from Google Cloud Console
        const val SERVER_CLIENT_ID = "YOUR_WEB_CLIENT_ID.apps.googleusercontent.com"
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            try {
                _backupError.value = null
                val credentialManager = CredentialManager.create(activityContext)

                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(SERVER_CLIENT_ID)
                    .setAutoSelectEnabled(true)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val result = credentialManager.getCredential(
                    context = activityContext,
                    request = request,
                )

                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(
                    result.credential.data
                )

                val email = googleIdTokenCredential.id
                backupRepository.saveSignedInEmail(email)
                _driveEmail.value = email

            } catch (e: GetCredentialCancellationException) {
                // User cancelled — do nothing
            } catch (e: Exception) {
                _backupError.value = "Sign-in failed: ${e.message}"
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            backupRepository.signOut()
            _driveEmail.value = null
            _lastBackupTime.value = null
            _lastBackupRelative.value = null
            _availableBackups.value = emptyList()
        }
    }

    // ── Backup Actions ──

    fun backupNow() {
        viewModelScope.launch {
            _isBackingUp.value = true
            _backupError.value = null
            backupRepository.performBackup()
                .onSuccess {
                    refreshLastBackupTime()
                }
                .onFailure { e ->
                    _backupError.value = "Backup failed: ${e.message}"
                }
            _isBackingUp.value = false
        }
    }

    fun loadAvailableBackups() {
        viewModelScope.launch {
            _backupError.value = null
            backupRepository.listAvailableBackups()
                .onSuccess { _availableBackups.value = it }
                .onFailure { e ->
                    _backupError.value = "Failed to load backups: ${e.message}"
                }
        }
    }

    fun restoreFromBackup(fileId: String) {
        viewModelScope.launch {
            _isRestoring.value = true
            _backupError.value = null
            _restoreSuccess.value = false
            backupRepository.restoreFromBackup(fileId)
                .onSuccess {
                    _restoreSuccess.value = true
                }
                .onFailure { e ->
                    _backupError.value = "Restore failed: ${e.message}"
                }
            _isRestoring.value = false
        }
    }

    fun clearRestoreSuccess() {
        _restoreSuccess.value = false
    }

    fun clearError() {
        _backupError.value = null
    }

    // ── Helpers ──

    private suspend fun refreshLastBackupTime() {
        val time = backupRepository.getLastBackupTime()
        _lastBackupTime.value = time
        _lastBackupRelative.value = time?.let { formatRelativeTime(it) }
    }

    private fun formatRelativeTime(isoInstant: String): String {
        return try {
            val backupTime = Instant.parse(isoInstant)
            val now = Instant.now()
            val duration = Duration.between(backupTime, now)

            when {
                duration.toMinutes() < 1 -> "Just now"
                duration.toMinutes() < 60 -> "${duration.toMinutes()} min ago"
                duration.toHours() < 24 -> "${duration.toHours()} hours ago"
                duration.toDays() < 7 -> "${duration.toDays()} days ago"
                else -> {
                    val weeks = duration.toDays() / 7
                    "$weeks weeks ago"
                }
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }
}
```

- [ ] **Step 2: Verify build**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/settings/SettingsViewModel.kt
git commit -m "feat: extend SettingsViewModel with Google Sign-In, backup, and restore state"
```

---

### Task 10: DriveBackupSheet — Backup Detail UI

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/screens/settings/DriveBackupSheet.kt`

- [ ] **Step 1: Create DriveBackupSheet composable**

Create `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/ui/screens/settings/DriveBackupSheet.kt`:

```kotlin
package com.momentum.app.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.components.MomentumBottomSheet

@Composable
fun DriveBackupSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    viewModel: SettingsViewModel,
) {
    val driveEmail by viewModel.driveEmail.collectAsState()
    val lastBackupRelative by viewModel.lastBackupRelative.collectAsState()
    val isBackingUp by viewModel.isBackingUp.collectAsState()
    val backupError by viewModel.backupError.collectAsState()
    val activityContext = LocalContext.current

    var showRestore by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Google Drive Backup",
                style = MaterialTheme.typography.titleMedium,
            )

            if (driveEmail == null || driveEmail!!.isBlank()) {
                // Not signed in
                Text(
                    text = "Sign in with Google to automatically back up your data to Google Drive.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Button(
                    onClick = { viewModel.signInWithGoogle(activityContext) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Sign in with Google")
                }
            } else {
                // Signed in
                Text(
                    text = driveEmail ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Last backup info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Last backup",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = lastBackupRelative ?: "Never",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Backup Now
                Button(
                    onClick = { viewModel.backupNow() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isBackingUp,
                ) {
                    if (isBackingUp) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Backing up...")
                    } else {
                        Text("Backup Now")
                    }
                }

                // Restore
                OutlinedButton(
                    onClick = {
                        viewModel.loadAvailableBackups()
                        showRestore = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Restore from Backup")
                }

                HorizontalDivider()

                // Sign Out
                TextButton(
                    onClick = { showSignOutConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("Sign Out")
                }
            }

            // Error message
            backupError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }

    // Restore picker
    RestorePickerSheet(
        visible = showRestore,
        onDismiss = { showRestore = false },
        viewModel = viewModel,
    )

    // Sign-out confirmation
    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign Out?") },
            text = { Text("Automatic backups will stop. Your existing backups on Google Drive will not be deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.signOut()
                        showSignOutConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            },
        )
    }
}
```

- [ ] **Step 2: Verify build**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/settings/DriveBackupSheet.kt
git commit -m "feat: add DriveBackupSheet UI for Google Drive backup controls"
```

---

### Task 11: RestorePickerSheet — List + Select + Confirm Restore

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/screens/settings/RestorePickerSheet.kt`

- [ ] **Step 1: Create RestorePickerSheet composable**

Create `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/ui/screens/settings/RestorePickerSheet.kt`:

```kotlin
package com.momentum.app.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.data.repository.DriveBackupFile
import com.momentum.app.ui.components.MomentumBottomSheet
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun RestorePickerSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    viewModel: SettingsViewModel,
) {
    val backups by viewModel.availableBackups.collectAsState()
    val isRestoring by viewModel.isRestoring.collectAsState()
    val restoreSuccess by viewModel.restoreSuccess.collectAsState()
    val backupError by viewModel.backupError.collectAsState()

    var selectedBackup by remember { mutableStateOf<DriveBackupFile?>(null) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    // Handle restore success — app needs to restart state
    LaunchedEffect(restoreSuccess) {
        if (restoreSuccess) {
            // Dismiss both sheets — caller should trigger app restart
            viewModel.clearRestoreSuccess()
            onDismiss()
        }
    }

    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Text(
                text = "Restore from Backup",
                style = MaterialTheme.typography.titleMedium,
            )

            Spacer(Modifier.height(8.dp))

            if (backups.isEmpty() && backupError == null) {
                // Loading state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else if (backups.isEmpty()) {
                Text(
                    text = "No backups found on Google Drive.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                Text(
                    text = "Select a backup to restore:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(backups) { backup ->
                        BackupListItem(
                            backup = backup,
                            onClick = {
                                selectedBackup = backup
                                showConfirmDialog = true
                            },
                        )
                    }
                }
            }

            // Error message
            backupError?.let { error ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            // Restoring indicator
            if (isRestoring) {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Restoring data...",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    // Confirm restore dialog
    if (showConfirmDialog && selectedBackup != null) {
        AlertDialog(
            onDismissRequest = {
                showConfirmDialog = false
                selectedBackup = null
            },
            title = { Text("Restore Backup?") },
            text = {
                Text(
                    "This will replace all current data with the backup from ${selectedBackup!!.name}. " +
                    "This cannot be undone. Continue?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedBackup?.let { viewModel.restoreFromBackup(it.id) }
                        showConfirmDialog = false
                        selectedBackup = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showConfirmDialog = false
                    selectedBackup = null
                }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun BackupListItem(
    backup: DriveBackupFile,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = backup.name.removeSuffix(".json").removePrefix("momentum-backup-"),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = formatBackupDate(backup.createdTime),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (backup.size > 0) {
                Text(
                    text = formatFileSize(backup.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun formatBackupDate(isoString: String): String {
    return try {
        val instant = Instant.parse(isoString)
        val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a")
            .withZone(ZoneId.systemDefault())
        formatter.format(instant)
    } catch (e: Exception) {
        isoString
    }
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> "${bytes / (1024 * 1024)} MB"
    }
}
```

- [ ] **Step 2: Verify build**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/settings/RestorePickerSheet.kt
git commit -m "feat: add RestorePickerSheet UI for listing and selecting backups to restore"
```

---

## Chunk 6: Wire Up Settings Screen + Significant Change Trigger (~300 lines)

### Task 12: Update SettingsScreen and BackupSheet

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/SettingsScreen.kt` (currently 167 lines)
- Modify: `app/src/main/java/com/momentum/app/ui/screens/settings/BackupSheet.kt` (currently 128 lines)

- [ ] **Step 1: Update SettingsScreen to show Google Drive status**

In `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/ui/screens/settings/SettingsScreen.kt`, update the Data section (around lines 84-91) to show the Google Drive account status and replace the old "Backup & Sync" row.

Replace the Data section:

```kotlin
            // Data → Backup
            SectionHeader("Backup")
```

Replace the existing `SettingsRow` for "Backup & Sync" (lines 86-90) with:

```kotlin
            // Google Drive
            val driveEmail by viewModel.driveEmail.collectAsState()
            val lastBackupRelative by viewModel.lastBackupRelative.collectAsState()

            SettingsRow(
                title = "Google Drive",
                subtitle = if (!driveEmail.isNullOrBlank()) {
                    val backupInfo = lastBackupRelative?.let { "Last backup: $it" } ?: "No backup yet"
                    "$driveEmail\n$backupInfo"
                } else {
                    "Not connected"
                },
                onClick = { showDriveBackup = true },
            )
            SettingsRow(
                title = "Export Data (JSON)",
                subtitle = "Share as JSON file",
                onClick = { showBackup = true },
            )
            SettingsRow(
                title = "Export Data (CSV)",
                subtitle = "Share as CSV file",
                onClick = { showCsvExport = true },
            )
```

Add these state variables at the top of the composable (near line 29):

```kotlin
    var showDriveBackup by remember { mutableStateOf(false) }
    var showCsvExport by remember { mutableStateOf(false) }
```

Add the DriveBackupSheet at the bottom (before the closing `}`):

```kotlin
    // Drive backup sheet
    DriveBackupSheet(
        visible = showDriveBackup,
        onDismiss = { showDriveBackup = false },
        viewModel = viewModel,
    )
```

- [ ] **Step 2: Simplify BackupSheet to export-only actions**

In `/Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/java/com/momentum/app/ui/screens/settings/BackupSheet.kt`, remove the Google Drive placeholder button (lines 73-82) since that's now handled by DriveBackupSheet. The BackupSheet becomes a simple JSON export sheet.

Remove these lines from BackupSheet.kt (the Google Drive placeholder):
```kotlin
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Google Drive placeholder
            OutlinedButton(
                onClick = {
                    Toast.makeText(context, "Google Drive sync coming soon", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Google Drive Backup")
            }
```

- [ ] **Step 3: Verify build**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/screens/settings/SettingsScreen.kt app/src/main/java/com/momentum/app/ui/screens/settings/BackupSheet.kt
git commit -m "feat: wire Google Drive backup into SettingsScreen, remove placeholder"
```

---

### Task 13: Trigger Backup on Significant Changes

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailViewModel.kt` (or equivalent ViewModel that handles log insertion)

The spec says to trigger backup when 10+ logs are added since last backup. We check after each log insertion.

- [ ] **Step 1: Find the ViewModel that handles log insertion**

Search for the composable/ViewModel that calls `logDao.upsert(log)`:

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && grep -rn "logDao\.\|upsert.*log\|insertLog\|addLog" app/src/main/java/ --include="*.kt" | grep -v build | head -20
```

- [ ] **Step 2: Inject BackupRepository into the log-handling ViewModel**

In the ViewModel that handles log creation (likely `GoalDetailViewModel.kt` or similar), add `BackupRepository` as a constructor parameter:

```kotlin
@HiltViewModel
class GoalDetailViewModel @Inject constructor(
    private val logDao: LogDao,
    // ... existing deps ...
    private val backupRepository: BackupRepository,
) : ViewModel() {
```

- [ ] **Step 3: Add significant-change check after log insertion**

After each successful log upsert, add:

```kotlin
    // Check if significant change triggers backup
    viewModelScope.launch {
        try {
            if (backupRepository.isSignificantChangeBackupNeeded()) {
                val email = backupRepository.getSignedInEmail()
                if (!email.isNullOrBlank()) {
                    backupRepository.performBackup()
                }
            }
        } catch (_: Exception) {
            // Silent failure — don't disrupt log flow for backup issues
        }
    }
```

**Note:** The exact file and line numbers depend on the ViewModel found in Step 1. The agent should identify the correct file and inject the backup check at the appropriate location after the log upsert call.

- [ ] **Step 4: Verify build**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "feat: trigger backup on significant changes (10+ new logs since last backup)"
```

---

## Chunk 7: Final Integration + Testing (~100 lines)

### Task 14: Final Build Verification + ProGuard Check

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

- [ ] **Step 3: Build release APK (ProGuard check)**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleRelease 2>&1 | tail -10
```

Expected: BUILD SUCCESSFUL (no ProGuard stripping issues)

- [ ] **Step 4: Install on emulator and verify full flow**

```bash
~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk && ~/Library/Android/sdk/platform-tools/adb shell am start -n com.momentum.app/.MainActivity
```

Verify:
- [ ] Settings > Google Drive shows "Not connected"
- [ ] Tapping "Google Drive" opens DriveBackupSheet
- [ ] Sign-in with Google launches Credential Manager flow
- [ ] After sign-in, email is displayed, "Last backup: Never" shows
- [ ] "Backup Now" uploads JSON to Drive
- [ ] "Last backup" updates to "Just now" / "X min ago"
- [ ] "Restore from Backup" lists available backups
- [ ] Picking a backup shows confirmation dialog
- [ ] Confirming restores data
- [ ] "Sign Out" disconnects and clears state
- [ ] Verify "Momentum Backups" folder appears in Google Drive
- [ ] Verify backup file is named `momentum-backup-YYYY-MM-DD.json`
- [ ] Verify only 7 most recent backups are kept after multiple backups

- [ ] **Step 5: Commit if any fixes needed**

```bash
git add -A
git commit -m "chore: final integration fixes for Google Drive backup"
```
