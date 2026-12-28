package com.momentum.app.widget

import androidx.activity.enableEdgeToEdge
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.AppIcons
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

class TasksWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }

        val goals = WidgetDataProvider.readGoals(this)

        setContent {
            MomentumTheme {
                WidgetOptionPicker(
                    title = "Show tasks for",
                    subtitle = "Every task, or only one goal's",
                    options = listOf(
                        WidgetOption(
                            id = null,
                            title = "All tasks",
                            icon = AppIcons.resolve("check-square"),
                            color = Hue.Tasks,
                        ),
                    ) + goals.map { it.toOption() },
                    onSelected = { option -> onPicked(option.id) },
                )
            }
        }
    }

    private fun onPicked(goalId: String?) {
        if (goalId != null) {
            WidgetDataProvider.writeWidgetGoalId(this, appWidgetId, goalId)
        }
        val manager = AppWidgetManager.getInstance(this)
        TasksWidget().onUpdate(this, manager, intArrayOf(appWidgetId))
        setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        finish()
    }
}
