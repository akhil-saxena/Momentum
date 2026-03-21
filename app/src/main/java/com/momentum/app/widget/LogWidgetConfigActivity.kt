package com.momentum.app.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.MomentumTheme
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.Radius

/**
 * Configuration activity shown when the user adds a Log Progress widget.
 * Lets them pick which goal the widget should track.
 */
class LogWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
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
                GoalPickerScreen(
                    goals = goals,
                    onGoalSelected = { goal -> onGoalPicked(goal) },
                    onCancel = { finish() },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalPickerScreen(
    goals: List<WidgetGoalData>,
    onGoalSelected: (WidgetGoalData) -> Unit,
    onCancel: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pick a Goal") },
            )
        },
    ) { padding ->
        if (goals.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text("Open the app first to create goals", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                items(goals) { goal ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onGoalSelected(goal) },
                        shape = RoundedCornerShape(Radius.md),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Color dot
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        try { Color(android.graphics.Color.parseColor(goal.color)) }
                                        catch (_: Exception) { Color(0xFFE88D9B) }
                                    ),
                            )
                            Spacer(Modifier.width(Spacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(goal.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(
                                    "${(goal.progress * 100).toInt()}% · ${com.momentum.app.util.formatNum(goal.totalLogged)} ${goal.unit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
