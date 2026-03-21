package com.momentum.app.widget

import android.content.Context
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
import com.momentum.app.MainActivity
import com.momentum.app.util.TimeOfDay
import com.momentum.app.util.formatNum

class GoalDetailsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val goals = WidgetDataProvider.readGoals(context).take(3)
        provideContent { GlanceTheme { GoalDetailsContent(goals) } }
    }
}

@Composable
private fun GoalDetailsContent(goals: List<WidgetGoalData>) {
    val timeOfDay = TimeOfDay.current()
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(12.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Text(
            "${timeOfDay.emoji} ${timeOfDay.greeting}",
            style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, color = GlanceTheme.colors.onSurface),
        )
        Spacer(GlanceModifier.height(8.dp))

        if (goals.isEmpty()) {
            Text("Open Momentum to get started", style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant))
        } else {
            goals.forEach { goal ->
                Column(modifier = GlanceModifier.fillMaxWidth()) {
                    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(goal.name, style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, color = GlanceTheme.colors.onSurface), modifier = GlanceModifier.defaultWeight(), maxLines = 1)
                        Text("${(goal.progress * 100).toInt()}%", style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant))
                    }
                    Spacer(GlanceModifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = goal.progress,
                        modifier = GlanceModifier.fillMaxWidth().height(4.dp),
                        color = ColorProvider(android.graphics.Color.parseColor(goal.color)),
                        backgroundColor = GlanceTheme.colors.surfaceVariant,
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text("${formatNum(goal.loggedToday)} ${goal.unit} today", style = TextStyle(fontSize = 10.sp, color = GlanceTheme.colors.onSurfaceVariant))
                }
                Spacer(GlanceModifier.height(6.dp))
            }
        }
    }
}

class GoalDetailsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GoalDetailsWidget()
}
