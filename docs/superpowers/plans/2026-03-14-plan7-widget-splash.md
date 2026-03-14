# Widget Polish, Quick Log, Splash Screen & App Icon Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Polish the home screen widget with progress bars, deep links, and quick-log capability; add an animated splash screen; and replace the pixelated launcher icon with a high-res vector drawable mountain "M" with flag.

**Architecture:** Extend the existing Glance widget with `LinearProgressIndicator`, per-goal action URIs, and a broadcast-triggered refresh. Add a transparent `QuickLogActivity` for widget-initiated logging. Replace the splash icon with an `AnimatedVectorDrawable` progress ring. Create an adaptive icon from a new vector foreground.

**Tech Stack:** Kotlin, Jetpack Compose, Material3, Glance 1.1.1, Room, Hilt, SplashScreen 1.0.1, AnimatedVectorDrawable

**Spec:** `docs/superpowers/specs/2026-03-14-app-polish-design.md` --- Sections 8.1, 8.2, 9.1, 9.2

---

## File Structure

| Action | File | Responsibility |
|--------|------|---------------|
| Modify | `app/src/main/java/com/momentum/app/widget/MomentumWidget.kt` | Add progress bars, "Last updated" footer, per-goal deep links, per-goal "+" quick-log action, broadcast-triggered refresh |
| Create | `app/src/main/java/com/momentum/app/widget/QuickLogActivity.kt` | Minimal transparent Activity: amount field + Log button, pre-selected goal |
| Create | `app/src/main/java/com/momentum/app/widget/QuickLogViewModel.kt` | ViewModel for QuickLogActivity: load goal, insert log, send widget refresh broadcast |
| Modify | `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailViewModel.kt` | Send widget refresh broadcast after logging |
| Modify | `app/src/main/java/com/momentum/app/ui/MomentumApp.kt` | Add deep-link NavHost route for `goal/{id}` via URI |
| Modify | `app/src/main/java/com/momentum/app/MainActivity.kt` | Handle deep-link intent, pass to NavController; animated splash setup |
| Modify | `app/src/main/AndroidManifest.xml` | Register QuickLogActivity (transparent theme), add deep-link intent-filter to MainActivity |
| Modify | `app/src/main/res/values/themes.xml` | Add transparent Activity theme, update splash icon reference |
| Modify | `app/src/main/res/xml/momentum_widget_info.xml` | Add preview image reference |
| Create | `app/src/main/res/drawable/ic_launcher_foreground.xml` | Mountain "M" with flag vector drawable (rose tones) |
| Create | `app/src/main/res/drawable/ic_launcher_background.xml` | Solid rose-light background for adaptive icon |
| Create | `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` | Adaptive icon definition |
| Create | `app/src/main/res/drawable/avd_splash_progress.xml` | Animated vector drawable: progress ring 0-to-100% fill |
| Create | `app/src/main/res/drawable/splash_progress_ring.xml` | Static vector for the progress ring (base shape) |
| Create | `app/src/main/res/animator/splash_ring_fill.xml` | ObjectAnimator for the ring fill animation |
| Modify | `app/src/main/res/values/themes.xml` | Point splash icon to animated vector drawable |

---

## Chunk 1: Widget Polish (Spec 8.1) --- ~350 lines

### Task 1: Add LinearProgressIndicator, "Last updated" footer, and per-goal deep links

**Files:**
- Modify: `app/src/main/java/com/momentum/app/widget/MomentumWidget.kt` (lines 1--152)
- Modify: `app/src/main/java/com/momentum/app/ui/MomentumApp.kt` (lines 1--101)
- Modify: `app/src/main/java/com/momentum/app/MainActivity.kt` (lines 1--24)
- Modify: `app/src/main/AndroidManifest.xml` (lines 1--35)

- [ ] **Step 1: Add deep-link intent-filter to MainActivity in AndroidManifest.xml**

In `app/src/main/AndroidManifest.xml`, inside the existing `<activity android:name=".MainActivity">` block, add a second `<intent-filter>` after the LAUNCHER one (after line 21):

```xml
            <intent-filter android:autoVerify="false">
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <data
                    android:scheme="momentum"
                    android:host="goal" />
            </intent-filter>
```

- [ ] **Step 2: Update MainActivity to extract deep-link goal ID and expose it**

Replace the full content of `app/src/main/java/com/momentum/app/MainActivity.kt`:

```kotlin
package com.momentum.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.momentum.app.ui.MomentumApp
import com.momentum.app.ui.theme.MomentumTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Extract deep-link goal ID from momentum://goal/{id}
        val deepLinkGoalId: String? = intent?.data?.let { uri ->
            if (uri.scheme == "momentum" && uri.host == "goal") {
                uri.pathSegments.firstOrNull()
            } else null
        }

        setContent {
            MomentumTheme {
                MomentumApp(deepLinkGoalId = deepLinkGoalId)
            }
        }
    }
}
```

- [ ] **Step 3: Update MomentumApp to accept and navigate deep-link goal ID**

In `app/src/main/java/com/momentum/app/ui/MomentumApp.kt`, change the composable signature and add a `LaunchedEffect` that navigates when a deep-link goal ID is provided.

Change line 33 from:
```kotlin
fun MomentumApp() {
```
To:
```kotlin
fun MomentumApp(deepLinkGoalId: String? = null) {
```

Add the following after `val navController = rememberNavController()` (after line 34):

```kotlin
    // Handle deep-link navigation from widget
    LaunchedEffect(deepLinkGoalId) {
        deepLinkGoalId?.let { id ->
            navController.navigate("goal/$id") {
                launchSingleTop = true
            }
        }
    }
```

Add import at the top:
```kotlin
import androidx.compose.runtime.LaunchedEffect
```

- [ ] **Step 4: Rewrite MomentumWidget.kt with progress bars, footer, and per-goal deep links**

Replace the full content of `app/src/main/java/com/momentum/app/widget/MomentumWidget.kt`:

```kotlin
package com.momentum.app.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.components.CircleIconButton
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.room.Room
import com.momentum.app.MainActivity
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MomentumWidget : GlanceAppWidget() {

    companion object {
        const val ACTION_REFRESH = "com.momentum.app.WIDGET_REFRESH"
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadWidgetData(context) }
        val updatedAt = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

        provideContent {
            WidgetContent(data, updatedAt)
        }
    }

    private suspend fun loadWidgetData(context: Context): List<WidgetGoal> {
        val db = Room.databaseBuilder(context, MomentumDatabase::class.java, "momentum.db")
            .fallbackToDestructiveMigration()
            .build()

        val today = DateUtils.today()
        val projects = db.projectDao().getAllProjects()
            .filter { it.archived == 0 }
            .take(3)

        return projects.map { project ->
            val totalLogged = db.logDao().getTotalLogged(project.id)
            val loggedToday = db.logDao().getLoggedForDate(project.id, today)
            val milestones = db.milestoneDao().getForProject(project.id)
            val daily = DailyTargetEngine.compute(
                project, totalLogged, loggedToday, milestones, todayStr = today,
            )
            val progress = if ((project.totalTarget ?: 0.0) > 0) {
                (totalLogged / project.totalTarget!!).toFloat().coerceIn(0f, 1f)
            } else 0f

            WidgetGoal(
                id = project.id,
                name = project.name,
                color = project.color,
                unit = project.unit,
                progress = progress,
                message = "Achieve %.1f %s today".format(daily.finalRequired, project.unit),
            )
        }
    }
}

data class WidgetGoal(
    val id: String,
    val name: String,
    val color: String,
    val unit: String,
    val progress: Float,
    val message: String,
)

@Composable
private fun WidgetContent(goals: List<WidgetGoal>, updatedAt: String) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(12.dp)
            .background(GlanceTheme.colors.surface),
        verticalAlignment = Alignment.Top,
    ) {
        // Header
        Text(
            text = "Momentum",
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = GlanceTheme.colors.onSurface,
            ),
        )

        Spacer(GlanceModifier.height(8.dp))

        if (goals.isEmpty()) {
            Text(
                text = "No active goals",
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )
        } else {
            goals.forEach { goal ->
                WidgetGoalRow(goal)
                Spacer(GlanceModifier.height(6.dp))
            }
        }

        // Push footer to bottom
        Spacer(GlanceModifier.defaultWeight())

        // "Last updated" footer
        Text(
            text = "Last updated: $updatedAt",
            style = TextStyle(
                fontSize = 10.sp,
                color = GlanceTheme.colors.onSurfaceVariant,
            ),
        )
    }
}

@Composable
private fun WidgetGoalRow(goal: WidgetGoal) {
    val context = LocalContext.current

    // Tap goal name area -> deep link to GoalDetailScreen
    val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse("momentum://goal/${goal.id}"))
        .setClass(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    // Tap "+" -> open QuickLogActivity
    val quickLogIntent = Intent(context, QuickLogActivity::class.java).apply {
        putExtra("goal_id", goal.id)
        putExtra("goal_name", goal.name)
        putExtra("goal_unit", goal.unit)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Goal name (tappable -> deep link)
            Text(
                text = goal.name,
                style = TextStyle(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = GlanceTheme.colors.onSurface,
                ),
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(deepLinkIntent)),
            )

            // Percentage
            Text(
                text = "${(goal.progress * 100).toInt()}%",
                style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )

            Spacer(GlanceModifier.width(6.dp))

            // "+" quick log button
            Text(
                text = "+",
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = GlanceTheme.colors.primary,
                ),
                modifier = GlanceModifier
                    .padding(horizontal = 6.dp)
                    .clickable(actionStartActivity(quickLogIntent)),
            )
        }

        // LinearProgressIndicator
        androidx.glance.appwidget.LinearProgressIndicator(
            progress = goal.progress,
            modifier = GlanceModifier.fillMaxWidth(),
            color = ColorProvider(
                day = android.graphics.Color.parseColor(goal.color),
                night = android.graphics.Color.parseColor(goal.color),
            ),
            backgroundColor = GlanceTheme.colors.surfaceVariant,
        )

        Text(
            text = goal.message,
            style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
        )
    }
}

class MomentumWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MomentumWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == MomentumWidget.ACTION_REFRESH) {
            // Trigger widget update on log broadcast
            goAsync().let { result ->
                kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        glanceAppWidget.updateAll(context)
                    } finally {
                        result.finish()
                    }
                }
            }
        }
    }
}

private val kotlinx.coroutines.GlobalScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)
```

**Wait** --- the above has an issue with `GlobalScope` redefinition. Let me fix that. The correct `onReceive` should use `kotlinx.coroutines.CoroutineScope`. Actually, the `GlanceAppWidgetReceiver` already handles this. Let me simplify. The final file content is provided completely in the step --- the implementer should use this corrected version:

Replace the full content of `app/src/main/java/com/momentum/app/widget/MomentumWidget.kt`:

```kotlin
package com.momentum.app.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.room.Room
import com.momentum.app.MainActivity
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.engine.DailyTargetEngine
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MomentumWidget : GlanceAppWidget() {

    companion object {
        const val ACTION_REFRESH = "com.momentum.app.WIDGET_REFRESH"
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadWidgetData(context) }
        val updatedAt = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

        provideContent {
            WidgetContent(data, updatedAt)
        }
    }

    private suspend fun loadWidgetData(context: Context): List<WidgetGoal> {
        val db = Room.databaseBuilder(context, MomentumDatabase::class.java, "momentum.db")
            .fallbackToDestructiveMigration()
            .build()

        val today = DateUtils.today()
        val projects = db.projectDao().getAllProjects()
            .filter { it.archived == 0 }
            .take(3)

        return projects.map { project ->
            val totalLogged = db.logDao().getTotalLogged(project.id)
            val loggedToday = db.logDao().getLoggedForDate(project.id, today)
            val milestones = db.milestoneDao().getForProject(project.id)
            val daily = DailyTargetEngine.compute(
                project, totalLogged, loggedToday, milestones, todayStr = today,
            )
            val progress = if ((project.totalTarget ?: 0.0) > 0) {
                (totalLogged / project.totalTarget!!).toFloat().coerceIn(0f, 1f)
            } else 0f

            WidgetGoal(
                id = project.id,
                name = project.name,
                color = project.color,
                unit = project.unit,
                progress = progress,
                message = "Achieve %.1f %s today".format(daily.finalRequired, project.unit),
            )
        }
    }
}

data class WidgetGoal(
    val id: String,
    val name: String,
    val color: String,
    val unit: String,
    val progress: Float,
    val message: String,
)

@Composable
private fun WidgetContent(goals: List<WidgetGoal>, updatedAt: String) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(12.dp)
            .background(GlanceTheme.colors.surface),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "Momentum",
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = GlanceTheme.colors.onSurface,
            ),
        )

        Spacer(GlanceModifier.height(8.dp))

        if (goals.isEmpty()) {
            Text(
                text = "No active goals",
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )
        } else {
            goals.forEach { goal ->
                WidgetGoalRow(goal)
                Spacer(GlanceModifier.height(6.dp))
            }
        }

        Spacer(GlanceModifier.defaultWeight())

        Text(
            text = "Last updated: $updatedAt",
            style = TextStyle(
                fontSize = 10.sp,
                color = GlanceTheme.colors.onSurfaceVariant,
            ),
        )
    }
}

@Composable
private fun WidgetGoalRow(goal: WidgetGoal) {
    val context = LocalContext.current

    val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse("momentum://goal/${goal.id}"))
        .setClass(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    val quickLogIntent = Intent(context, QuickLogActivity::class.java).apply {
        putExtra("goal_id", goal.id)
        putExtra("goal_name", goal.name)
        putExtra("goal_unit", goal.unit)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = goal.name,
                style = TextStyle(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = GlanceTheme.colors.onSurface,
                ),
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(deepLinkIntent)),
            )
            Text(
                text = "${(goal.progress * 100).toInt()}%",
                style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = "+",
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = GlanceTheme.colors.primary,
                ),
                modifier = GlanceModifier
                    .padding(horizontal = 6.dp)
                    .clickable(actionStartActivity(quickLogIntent)),
            )
        }

        LinearProgressIndicator(
            progress = goal.progress,
            modifier = GlanceModifier.fillMaxWidth(),
            color = ColorProvider(
                day = android.graphics.Color.parseColor(goal.color),
                night = android.graphics.Color.parseColor(goal.color),
            ),
            backgroundColor = GlanceTheme.colors.surfaceVariant,
        )

        Text(
            text = goal.message,
            style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
        )
    }
}

class MomentumWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MomentumWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == MomentumWidget.ACTION_REFRESH) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    glanceAppWidget.updateAll(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
```

- [ ] **Step 5: Register widget receiver for the custom refresh action in AndroidManifest.xml**

In `app/src/main/AndroidManifest.xml`, update the widget receiver's intent-filter to also accept the refresh action. Change the receiver block (lines 24--33) to:

```xml
        <receiver
            android:name=".widget.MomentumWidgetReceiver"
            android:exported="true">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
                <action android:name="com.momentum.app.WIDGET_REFRESH" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/momentum_widget_info" />
        </receiver>
```

- [ ] **Step 6: Send widget refresh broadcast from GoalDetailViewModel after logging**

In `app/src/main/java/com/momentum/app/ui/screens/goals/GoalDetailViewModel.kt`, inject `Application` context and send a broadcast after each log.

Add to the constructor parameter list (after `private val taskDao: TaskDao,`):
```kotlin
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
```

Add a helper method before the `logProgress` function:
```kotlin
    private fun refreshWidget() {
        val intent = Intent(MomentumWidget.ACTION_REFRESH)
        intent.setPackage(appContext.packageName)
        appContext.sendBroadcast(intent)
    }
```

Update `logProgress` (line 114-118) to call `refreshWidget()`:
```kotlin
    fun logProgress(amount: Double, note: String) {
        viewModelScope.launch {
            logRepo.addLog(projectId, DateUtils.today(), amount, note, _project.value?.unit ?: "")
            refreshWidget()
            loadAll()
        }
    }
```

Add import at the top:
```kotlin
import android.content.Intent
import com.momentum.app.widget.MomentumWidget
```

- [ ] **Step 7: Verify build compiles**

Run:
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 8: Commit**

```bash
git add -A && git commit -m "feat: widget polish — progress bars, last-updated footer, deep links, broadcast refresh"
```

---

## Chunk 2: Quick Log from Widget (Spec 8.2) --- ~300 lines

### Task 2: Create QuickLogActivity — minimal transparent logging overlay

**Files:**
- Create: `app/src/main/java/com/momentum/app/widget/QuickLogActivity.kt`
- Create: `app/src/main/java/com/momentum/app/widget/QuickLogViewModel.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/res/values/themes.xml`

- [ ] **Step 1: Add transparent Activity theme to themes.xml**

In `app/src/main/res/values/themes.xml`, add a new style inside the `<resources>` block (after line 9):

```xml
    <style name="Theme.Momentum.Transparent" parent="android:Theme.Material.Light.NoActionBar">
        <item name="android:windowIsTranslucent">true</item>
        <item name="android:windowBackground">@android:color/transparent</item>
        <item name="android:windowNoTitle">true</item>
        <item name="android:windowIsFloating">false</item>
        <item name="android:backgroundDimEnabled">true</item>
    </style>
```

- [ ] **Step 2: Register QuickLogActivity in AndroidManifest.xml**

In `app/src/main/AndroidManifest.xml`, add a new activity declaration inside `<application>`, after the `</activity>` close tag of MainActivity (after line 22 in the updated manifest):

```xml
        <activity
            android:name=".widget.QuickLogActivity"
            android:exported="false"
            android:theme="@style/Theme.Momentum.Transparent"
            android:excludeFromRecents="true"
            android:taskAffinity=""
            android:windowSoftInputMode="adjustResize" />
```

- [ ] **Step 3: Create QuickLogViewModel**

Create `app/src/main/java/com/momentum/app/widget/QuickLogViewModel.kt`:

```kotlin
package com.momentum.app.widget

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.repository.LogRepository
import com.momentum.app.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class QuickLogViewModel @Inject constructor(
    private val logRepo: LogRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _isLogging = MutableStateFlow(false)
    val isLogging = _isLogging.asStateFlow()

    fun logProgress(
        goalId: String,
        goalUnit: String,
        amount: Double,
        onDone: () -> Unit,
    ) {
        if (_isLogging.value) return
        _isLogging.value = true

        viewModelScope.launch {
            logRepo.addLog(
                projectId = goalId,
                date = DateUtils.today(),
                amount = amount,
                note = "Quick log from widget",
                metric = goalUnit,
            )

            // Refresh widget
            val refreshIntent = Intent(MomentumWidget.ACTION_REFRESH)
            refreshIntent.setPackage(appContext.packageName)
            appContext.sendBroadcast(refreshIntent)

            // Toast
            Toast.makeText(
                appContext,
                "Logged %.1f %s".format(amount, goalUnit),
                Toast.LENGTH_SHORT,
            ).show()

            _isLogging.value = false
            onDone()
        }
    }
}
```

- [ ] **Step 4: Create QuickLogActivity**

Create `app/src/main/java/com/momentum/app/widget/QuickLogActivity.kt`:

```kotlin
package com.momentum.app.widget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.ui.theme.MomentumTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class QuickLogActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val goalId = intent.getStringExtra("goal_id") ?: run { finish(); return }
        val goalName = intent.getStringExtra("goal_name") ?: "Goal"
        val goalUnit = intent.getStringExtra("goal_unit") ?: "units"

        setContent {
            MomentumTheme {
                QuickLogScreen(
                    goalId = goalId,
                    goalName = goalName,
                    goalUnit = goalUnit,
                    onFinish = { finish() },
                )
            }
        }
    }
}

@Composable
private fun QuickLogScreen(
    goalId: String,
    goalName: String,
    goalUnit: String,
    onFinish: () -> Unit,
    viewModel: QuickLogViewModel = hiltViewModel(),
) {
    val isLogging by viewModel.isLogging.collectAsState()
    var amountText by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    // Dim background — tapping outside dismisses
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
            ) { onFinish() },
        contentAlignment = Alignment.Center,
    ) {
        // Card — prevent click-through
        Card(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) { /* consume click */ },
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "Quick Log — $goalName",
                    style = MaterialTheme.typography.titleMedium,
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($goalUnit)") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() },
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                ) {
                    TextButton(onClick = onFinish) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val amount = amountText.toDoubleOrNull()
                            if (amount != null && amount > 0) {
                                viewModel.logProgress(
                                    goalId = goalId,
                                    goalUnit = goalUnit,
                                    amount = amount,
                                    onDone = onFinish,
                                )
                            }
                        },
                        enabled = !isLogging && (amountText.toDoubleOrNull()?.let { it > 0 } == true),
                    ) {
                        if (isLogging) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Log")
                        }
                    }
                }
            }
        }
    }
}
```

- [ ] **Step 5: Verify build compiles**

Run:
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Test on emulator**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Verify:
- Widget shows progress bars per goal
- Widget footer shows "Last updated: X:XX AM/PM"
- Tapping a goal name opens GoalDetailScreen
- Tapping "+" opens the transparent QuickLogActivity
- Entering an amount and tapping "Log" shows toast, closes activity, stays on home screen
- Widget refreshes after logging from the app

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "feat: quick log from widget — transparent overlay activity with amount field"
```

---

## Chunk 3: Animated Splash Screen (Spec 9.1) --- ~200 lines

### Task 3: Create animated progress ring splash and wire SplashScreen API

**Files:**
- Create: `app/src/main/res/drawable/splash_progress_ring.xml`
- Create: `app/src/main/res/drawable/avd_splash_progress.xml`
- Modify: `app/src/main/res/values/themes.xml`

- [ ] **Step 1: Create the static progress ring vector drawable**

Create `app/src/main/res/drawable/splash_progress_ring.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">

    <!-- Background circle (track) -->
    <path
        android:name="track"
        android:pathData="M54,16A38,38,0,1,1,53.99,16"
        android:strokeColor="#FDE8EC"
        android:strokeWidth="6"
        android:fillColor="#00000000"
        android:strokeLineCap="round" />

    <!-- Foreground arc (progress) — trimPathEnd animated 0→1 -->
    <path
        android:name="progress"
        android:pathData="M54,16A38,38,0,1,1,53.99,16"
        android:strokeColor="#E88D9B"
        android:strokeWidth="6"
        android:fillColor="#00000000"
        android:strokeLineCap="round"
        android:trimPathEnd="0" />

    <!-- Mountain "M" icon in the center (scaled down) -->
    <group
        android:translateX="27"
        android:translateY="30">
        <path
            android:pathData="M0,48 L12,16 L27,36 L42,16 L54,48"
            android:strokeColor="#E8567A"
            android:strokeWidth="4"
            android:fillColor="#00000000"
            android:strokeLineCap="round"
            android:strokeLineJoin="round" />
        <!-- Flag on right peak -->
        <path
            android:pathData="M42,16 L42,4 L52,10 L42,16"
            android:fillColor="#E88D9B" />
    </group>
</vector>
```

- [ ] **Step 2: Create the animated vector drawable for the splash**

Create `app/src/main/res/drawable/avd_splash_progress.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<animated-vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:drawable="@drawable/splash_progress_ring">

    <target android:name="progress">
        <aapt:attr name="android:animation">
            <objectAnimator
                android:propertyName="trimPathEnd"
                android:valueFrom="0"
                android:valueTo="1"
                android:duration="1000"
                android:interpolator="@android:interpolator/accelerate_decelerate" />
        </aapt:attr>
    </target>
</animated-vector>
```

- [ ] **Step 3: Update themes.xml to use the animated splash icon**

In `app/src/main/res/values/themes.xml`, update the splash style to reference the animated vector:

Replace the entire file content with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.Momentum" parent="android:Theme.Material.Light.NoActionBar" />

    <style name="Theme.Momentum.Splash" parent="Theme.SplashScreen">
        <item name="windowSplashScreenBackground">#FAFAF8</item>
        <item name="windowSplashScreenAnimatedIcon">@drawable/avd_splash_progress</item>
        <item name="windowSplashScreenAnimationDuration">1000</item>
        <item name="postSplashScreenTheme">@style/Theme.Momentum</item>
    </style>

    <style name="Theme.Momentum.Transparent" parent="android:Theme.Material.Light.NoActionBar">
        <item name="android:windowIsTranslucent">true</item>
        <item name="android:windowBackground">@android:color/transparent</item>
        <item name="android:windowNoTitle">true</item>
        <item name="android:windowIsFloating">false</item>
        <item name="android:backgroundDimEnabled">true</item>
    </style>
</resources>
```

- [ ] **Step 4: Verify build compiles**

Run:
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Test splash on emulator**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk && ~/Library/Android/sdk/platform-tools/adb shell am force-stop com.momentum.app && ~/Library/Android/sdk/platform-tools/adb shell am start -n com.momentum.app/.MainActivity
```

Verify:
- Splash screen shows animated progress ring filling 0-to-100%
- Mountain "M" with flag visible in center of ring
- Animation completes in ~1 second
- Transitions smoothly to Goals screen

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat: animated splash screen — progress ring fill with mountain icon"
```

---

## Chunk 4: High-Res App Icon (Spec 9.2, 0.3) --- ~200 lines

### Task 4: Create vector drawable mountain "M" with flag icon and adaptive icon

**Files:**
- Create: `app/src/main/res/drawable/ic_launcher_foreground.xml`
- Create: `app/src/main/res/drawable/ic_launcher_background.xml`
- Create: `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`

- [ ] **Step 1: Create the foreground vector drawable**

The icon is a mountain in an "M" shape with a flag on the right peak, in rose tones. The vector occupies the standard adaptive icon safe zone (108dp viewport, content within center 72dp, so offset by 18dp).

Create `app/src/main/res/drawable/ic_launcher_foreground.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">

    <!-- Mountain "M" shape -->
    <!-- Left slope: bottom-left → left peak -->
    <!-- Valley: left peak → valley center → right peak -->
    <!-- Right slope: right peak → bottom-right -->
    <!-- Filled mountain body -->
    <path
        android:pathData="M18,78 L33,38 L54,62 L75,38 L90,78 Z"
        android:fillColor="#F0A8B8" />

    <!-- Mountain ridgeline (darker stroke for definition) -->
    <path
        android:pathData="M18,78 L33,38 L54,62 L75,38 L90,78"
        android:strokeColor="#E8567A"
        android:strokeWidth="3"
        android:fillColor="#00000000"
        android:strokeLineCap="round"
        android:strokeLineJoin="round" />

    <!-- Snow caps on peaks -->
    <path
        android:pathData="M28,52 L33,38 L38,52"
        android:fillColor="#FFFFFF"
        android:fillAlpha="0.6" />
    <path
        android:pathData="M70,52 L75,38 L80,52"
        android:fillColor="#FFFFFF"
        android:fillAlpha="0.6" />

    <!-- Flag pole on right peak -->
    <path
        android:pathData="M75,38 L75,22"
        android:strokeColor="#E8567A"
        android:strokeWidth="2"
        android:strokeLineCap="round" />

    <!-- Flag on right peak (triangle pennant) -->
    <path
        android:pathData="M75,22 L87,28 L75,34 Z"
        android:fillColor="#E88D9B" />

    <!-- Flag highlight -->
    <path
        android:pathData="M75,24 L83,28 L75,32"
        android:fillColor="#E8567A"
        android:fillAlpha="0.3" />
</vector>
```

- [ ] **Step 2: Create the background drawable**

Create `app/src/main/res/drawable/ic_launcher_background.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:pathData="M0,0h108v108h-108z"
        android:fillColor="#FDE8EC" />
</vector>
```

- [ ] **Step 3: Create the adaptive icon definition**

Create directory first, then the file.

Run:
```bash
mkdir -p /Users/akhilsaxena/Documents/Repositories/momentum-android/app/src/main/res/mipmap-anydpi-v26
```

Create `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

- [ ] **Step 4: Generate density PNGs from the vector for legacy support (pre-API 26)**

The existing PNG files in `mipmap-*dpi/ic_launcher.png` will be used as fallback on pre-26 devices. Generate replacements using the Android SDK `avdmanager` or Android Studio, or render manually.

For CLI generation, use `aapt2` or the Gradle build process. The simplest approach: the adaptive icon on API 26+ will use the vector. For legacy PNGs, render the foreground vector at each density.

Run this to verify the adaptive icon XML is valid:
```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

**Note to implementer:** To generate legacy PNGs, open the project in Android Studio and use Image Asset Studio (right-click res > New > Image Asset), or use a script with `inkscape`/`ImageMagick`. The vector drawable at `ic_launcher_foreground.xml` is the source of truth. The existing PNGs in `mipmap-*dpi/` serve as fallback; they should be replaced with renders of the new vector at the correct sizes:
- mdpi: 48x48
- hdpi: 72x72
- xhdpi: 96x96
- xxhdpi: 144x144
- xxxhdpi: 192x192

For now the adaptive icon (API 26+, which covers minSdk 26) will show the vector, making the PNGs a non-blocking concern.

- [ ] **Step 5: Verify the icon displays correctly**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Verify on emulator:
- Launcher shows the new mountain "M" with flag icon in rose tones on light pink background
- Icon is sharp and not pixelated
- Adaptive icon shape (circle, squircle, etc.) renders correctly

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat: high-res adaptive app icon — mountain M with flag in rose tones"
```

---

## Chunk 5: Final Verification --- ~0 new lines

### Task 5: End-to-end verification

**Files:** None (verification only)

- [ ] **Step 1: Run full test suite**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew testDebugUnitTest 2>&1 | tail -15
```

Expected: All tests pass

- [ ] **Step 2: Build release APK**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Install and verify all features on emulator**

```bash
~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk && ~/Library/Android/sdk/platform-tools/adb shell am start -n com.momentum.app/.MainActivity
```

Checklist:
- [ ] Splash screen shows animated progress ring (0-to-100% fill, ~1 second)
- [ ] Mountain "M" with flag visible in splash center
- [ ] Launcher icon is the new mountain "M" adaptive icon (rose tones)
- [ ] Widget shows LinearProgressIndicator per goal
- [ ] Widget shows "Last updated: X:XX AM/PM" footer
- [ ] Tapping goal name on widget opens GoalDetailScreen (deep link)
- [ ] Tapping "+" on widget opens QuickLogActivity (transparent overlay)
- [ ] Quick log: enter amount, tap "Log", toast appears, activity closes
- [ ] Widget auto-refreshes after logging from app or from widget quick-log
- [ ] No regressions on goal detail, tasks, calendar, settings screens
