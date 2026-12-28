package com.momentum.app

import com.momentum.app.ui.theme.WeekStart
import com.momentum.app.ui.screens.journal.LocalJournalLocked
import com.momentum.app.util.JournalLock
import com.momentum.app.ui.theme.LocalWeekStart
import com.momentum.app.ui.theme.localeWeekStart
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.ui.MomentumApp
import com.momentum.app.ui.theme.MomentumTheme
import com.momentum.app.util.SampleDataSeeder
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Single-activity entry point for the Momentum app.
 *
 * Handles the splash screen, reads the user's theme preference from the database,
 * and hosts the root [MomentumApp] composable. Supports deep-linking into a specific
 * goal via the `goal_id` intent extra (used by the home screen widget).
 */
/** Widest the app's content grows before it is centred with space either side. */
private val MAX_CONTENT_WIDTH = 640.dp

/** Narrowest side, in dp, from which a screen counts as a tablet and may rotate. */
private const val TABLET_MIN_WIDTH_DP = 600

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsDao: SettingsDao
    @Inject lateinit var sampleDataSeeder: SampleDataSeeder
    @Inject lateinit var widgetSync: com.momentum.app.widget.WidgetSync
    private val widgetSyncScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)

    /**
     * The navigation instructions carried by the launching intent (widget deep links,
     * notification taps). Re-assigned on [onNewIntent] so a tap on a widget while the app is
     * already in the foreground still navigates.
     *
     * @property nonce distinguishes two otherwise-identical requests so repeating the same
     *   widget tap re-triggers navigation instead of being swallowed as "unchanged state".
     */
    private data class LaunchRequest(
        val goalId: String? = null,
        val habitId: String? = null,
        val tab: Int? = null,
        val newTask: Boolean = false,
        val showHabits: Boolean = false,
        val nonce: Long = 0L,
    ) {
        companion object {
            private var counter = 0L

            fun from(intent: Intent?): LaunchRequest = LaunchRequest(
                goalId = intent?.getStringExtra("goal_id"),
                habitId = intent?.getStringExtra("habit_id"),
                tab = intent?.getIntExtra("open_tab", -1)?.takeIf { it >= 0 },
                newTask = intent?.getBooleanExtra("open_new_task", false) == true,
                showHabits = intent?.getBooleanExtra("open_habits", false) == true,
                nonce = ++counter,
            )
        }
    }

    private var launchRequest by mutableStateOf(LaunchRequest())

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Held as state so a widget tap that arrives via onNewIntent (app already running)
        // is honoured too — reading the extras once in onCreate meant those taps did nothing.
        // Only on a fresh start: after a rotation or theme change the activity is recreated
        // with the same intent, and replaying it would reopen the sheet or push the goal again.
        if (savedInstanceState == null) launchRequest = LaunchRequest.from(intent)
        applyDesignPreview(intent)

        // Read the onboarding flag off the main thread (a cold DB read here can ANR). Keep the
        // splash visible until it resolves; null = still loading.
        var showOnboarding by mutableStateOf<Boolean?>(null)
        splash.setKeepOnScreenCondition { showOnboarding == null }
        // Debug builds can force the onboarding flow with `--ez show_onboarding true`.
        val forceOnboarding = isDebuggable() && intent?.getBooleanExtra("show_onboarding", false) == true
        // Debug builds can load the demo dataset with `--ez demo_data true`. This replaces
        // everything in the database, so it runs before any screen reads from it.
        val loadDemoData = isDebuggable() && savedInstanceState == null &&
            intent?.getBooleanExtra("demo_data", false) == true
        lifecycleScope.launch {
            showOnboarding = forceOnboarding || withContext(Dispatchers.IO) {
                if (loadDemoData) sampleDataSeeder.seedDemo()
                settingsDao.get("onboarding_complete") == null
            }
        }

        // Phones stay upright: on its side a phone is too short for the header and the day's
        // list together. Tablets and unfolded phones turn freely.
        if (resources.configuration.smallestScreenWidthDp < TABLET_MIN_WIDTH_DP) {
            requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        setContent {
            val themeMode by settingsDao.observeValue("theme_mode")
                .map { it?.value ?: "system" }
                .collectAsStateWithLifecycle(initialValue = "system")

            val weekStart by settingsDao.observeValue(WeekStart.KEY)
                .map { WeekStart.parse(it?.value) }
                .collectAsStateWithLifecycle(initialValue = localeWeekStart())

            val journalLockOn by settingsDao.observeValue(JournalLock.KEY)
                .map { it?.value == "true" }
                .collectAsStateWithLifecycle(initialValue = true)
            val journalUnlocked by JournalLock.unlocked.collectAsStateWithLifecycle()

            val onboarding = showOnboarding
            val request = launchRequest
            MomentumTheme(themeMode = themeMode) {
              CompositionLocalProvider(
                  LocalWeekStart provides weekStart,
                  // Starts locked until the setting is read, so nothing shows in between.
                  LocalJournalLocked provides (journalLockOn && !journalUnlocked),
              ) {
                // On a tablet, an unfolded phone or in landscape the app keeps a comfortable
                // reading width in the middle of the window instead of stretching across it.
                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.TopCenter,
                ) {
                  Box(modifier = Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxHeight()) {
                if (onboarding != null) {
                    MomentumApp(
                        deepLinkGoalId = request.goalId,
                        deepLinkHabitId = request.habitId,
                        initialTab = request.tab,
                        openNewTask = request.newTask,
                        openHabits = request.showHabits,
                        navigationNonce = request.nonce,
                        showOnboarding = onboarding,
                        onOnboardingComplete = {
                            lifecycleScope.launch(Dispatchers.IO) {
                                settingsDao.set(SettingsEntity("onboarding_complete", "true"))
                            }
                        },
                    )
                }
                  }
                }
              }
            }
        }
    }

    private fun isDebuggable(): Boolean =
        (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

    /**
     * Debug builds only: lets a launch intent pick the home landscape's time of day, e.g.
     * `adb shell am start -n <activity> --es scene_time MORNING`.
     */
    private fun applyDesignPreview(intent: Intent?) {
        if (!isDebuggable() || intent == null) return
        if (intent.getBooleanExtra("celebrate", false)) com.momentum.app.ui.theme.DesignPreview.celebrateOnOpen = true
        intent.getStringExtra("scene_time")?.let { name ->
            com.momentum.app.ui.theme.DesignPreview.sceneTime =
                runCatching { com.momentum.app.util.TimeOfDay.valueOf(name) }.getOrNull()
        }
    }

    override fun onStart() {
        super.onStart()
        JournalLock.onAppStarted()
    }

    override fun onStop() {
        super.onStop()
        JournalLock.onAppStopped()
        // Whatever changed while the app was open (on any tab), the widgets show it as soon
        // as the app is left. Runs on the app's scope so it outlives this activity.
        widgetSyncScope.launch { widgetSync.sync() }
    }

    override fun onResume() {
        super.onResume()
        // Directly update all widgets — bypasses stale broadcast receiver context
        refreshAllWidgets()
    }

    private fun refreshAllWidgets() {
        val manager = android.appwidget.AppWidgetManager.getInstance(this)
        listOf(
            com.momentum.app.widget.GoalDetailsWidget::class.java,
            com.momentum.app.widget.TasksWidget::class.java,
            com.momentum.app.widget.HabitsWidget::class.java,
            com.momentum.app.widget.LogProgressWidget::class.java,
        ).forEach { widgetClass ->
            val ids = manager.getAppWidgetIds(android.content.ComponentName(this, widgetClass))
            if (ids.isNotEmpty()) {
                sendBroadcast(
                    Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                        .setComponent(android.content.ComponentName(this, widgetClass))
                        .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchRequest = LaunchRequest.from(intent)
    }
}
