package com.momentum.app.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing

class TasksWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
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
                TaskFilterPicker(
                    goals = goals,
                    onSelected = { goalId -> onPicked(goalId) },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskFilterPicker(
    goals: List<WidgetGoalData>,
    onSelected: (String?) -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Show tasks for") }) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            // All tasks option
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelected(null) },
                    shape = RoundedCornerShape(Radius.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("All Tasks", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Per-goal options
            items(goals) { goal ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelected(goal.id) },
                    shape = RoundedCornerShape(Radius.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(12.dp).clip(CircleShape)
                                .background(try { Color(android.graphics.Color.parseColor(goal.color)) } catch (_: Exception) { Color(0xFFE88D9B) }),
                        )
                        Spacer(Modifier.width(Spacing.md))
                        Text(goal.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
