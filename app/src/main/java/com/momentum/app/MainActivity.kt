package com.momentum.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.ui.MomentumApp
import com.momentum.app.ui.theme.MomentumTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsDao: SettingsDao

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val goalId = intent?.getStringExtra("goal_id")

        setContent {
            val themeMode by settingsDao.observeValue("theme_mode")
                .map { it?.value ?: "system" }
                .collectAsStateWithLifecycle(initialValue = "system")

            MomentumTheme(themeMode = themeMode) {
                MomentumApp(deepLinkGoalId = goalId)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}
