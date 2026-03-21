package com.momentum.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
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
import com.momentum.app.ui.QuickLogActivity
import com.momentum.app.util.formatNum

class LogProgressWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val goal = WidgetDataProvider.readGoals(context).firstOrNull()
        provideContent { GlanceTheme { LogContent(goal) } }
    }
}

private val GOAL_ID_KEY = ActionParameters.Key<String>("goal_id")

@Composable
private fun LogContent(goal: WidgetGoalData?) {
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(12.dp)
            .background(GlanceTheme.colors.surface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (goal == null) {
            Text("Open Momentum first", style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant))
        } else {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(goal.name, style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GlanceTheme.colors.onSurface), maxLines = 1)
                Spacer(GlanceModifier.height(4.dp))
                LinearProgressIndicator(
                    progress = goal.progress,
                    modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                    color = ColorProvider(android.graphics.Color.parseColor(goal.color)),
                    backgroundColor = GlanceTheme.colors.surfaceVariant,
                )
                Spacer(GlanceModifier.height(3.dp))
                Text("${formatNum(goal.loggedToday)} ${goal.unit} today", style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant))
            }
            Spacer(GlanceModifier.width(10.dp))
            Box(
                modifier = GlanceModifier.height(36.dp).padding(horizontal = 12.dp)
                    .background(GlanceTheme.colors.primary)
                    .clickable(actionStartActivity<QuickLogActivity>(actionParametersOf(GOAL_ID_KEY to goal.id))),
                contentAlignment = Alignment.Center,
            ) {
                Text("Log", style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, color = GlanceTheme.colors.onPrimary))
            }
        }
    }
}

class LogProgressWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LogProgressWidget()
}
