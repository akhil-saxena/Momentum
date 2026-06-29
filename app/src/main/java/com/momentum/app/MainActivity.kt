package com.momentum.app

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
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsDao: SettingsDao
    @Inject lateinit var sampleDataSeeder: SampleDataSeeder

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val goalId = intent?.getStringExtra("goal_id")
        val openTab = intent?.getIntExtra("open_tab", -1)?.takeIf { it >= 0 }
        val openNewTask = intent?.getBooleanExtra("open_new_task", false) == true

        // Read the onboarding flag off the main thread (a cold DB read here can ANR). Keep the
        // splash visible until it resolves; null = still loading.
        var showOnboarding by mutableStateOf<Boolean?>(null)
        splash.setKeepOnScreenCondition { showOnboarding == null }
        lifecycleScope.launch {
            showOnboarding = withContext(Dispatchers.IO) {
                settingsDao.get("onboarding_complete") == null
            }
        }

        setContent {
            val themeMode by settingsDao.observeValue("theme_mode")
                .map { it?.value ?: "system" }
                .collectAsStateWithLifecycle(initialValue = "system")

            val onboarding = showOnboarding
            MomentumTheme(themeMode = themeMode) {
                if (onboarding != null) {
                    MomentumApp(
                        deepLinkGoalId = goalId,
                        initialTab = openTab,
                        openNewTask = openNewTask,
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
    }
}
