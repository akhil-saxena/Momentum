package com.momentum.app.widget

import androidx.activity.enableEdgeToEdge
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.momentum.app.ui.theme.MomentumTheme

/**
 * Configuration activity shown when the user adds a Log Progress widget.
 * Lets them pick which goal the widget should track.
 */
class LogWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Set result to CANCELED in case the user backs out
        setResult(Activity.RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val goals = WidgetDataProvider.readGoals(this)

        setContent {
            MomentumTheme {
                WidgetOptionPicker(
                    title = "Pick a goal",
                    subtitle = "The widget logs progress for this goal",
                    // A finished goal has nothing left to log.
                    options = goals.filter { it.progress < 1f || it.totalTarget <= 0.0 }.map { goal ->
                        goal.toOption(
                            "${(goal.progress * 100).toInt()}% \u00B7 " +
                                com.momentum.app.util.formatAmount(goal.totalLogged, goal.unit),
                        )
                    },
                    onSelected = { option -> goals.find { it.id == option.id }?.let { onGoalPicked(it) } },
                    emptyText = "Create a goal in Momentum, then add this widget",
                )
            }
        }
    }

    private fun onGoalPicked(goal: WidgetGoalData) {
        // Save selected goal ID for this widget instance
        WidgetDataProvider.writeWidgetGoalId(this, appWidgetId, goal.id)

        // Update the widget immediately
        val manager = AppWidgetManager.getInstance(this)
        LogProgressWidget().onUpdate(this, manager, intArrayOf(appWidgetId))

        // Return success
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(Activity.RESULT_OK, result)
        finish()
    }
}
