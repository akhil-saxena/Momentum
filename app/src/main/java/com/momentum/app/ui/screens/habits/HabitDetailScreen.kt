package com.momentum.app.ui.screens.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.momentum.app.engine.HabitEngine
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.components.EmptyHint
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumCircleButton
import com.momentum.app.ui.components.MomentumSectionHeader
import com.momentum.app.ui.components.MomentumTopBar
import com.momentum.app.ui.components.charts.HeatmapGrid
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.Ui
import com.momentum.app.util.Analytics
import com.momentum.app.util.formatClockTime

/**
 * One habit in full: today's check, its streaks, the past week (tappable, to fix a day that
 * was missed or marked by mistake) and the whole history as an activity grid.
 */
@Composable
fun HabitDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (String) -> Unit,
    viewModel: HabitDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { Analytics.screenView("HabitDetailScreen") }
    LifecycleResumeEffect(Unit) {
        viewModel.refreshDay()
        onPauseOrDispose {}
    }
    val state by viewModel.state.collectAsState()
    val item = state.item

    // The habit was deleted (from the edit screen): there is nothing left to show.
    LaunchedEffect(state.loading, item) {
        if (!state.loading && item == null) onNavigateBack()
    }
    if (item == null) return

    Scaffold(
        topBar = {
            MomentumTopBar(
                title = item.habit.name,
                onBack = onNavigateBack,
                titleIcon = AppIcons.resolve(item.habit.icon),
                titleIconTint = item.color,
                actions = {
                    MomentumCircleButton(
                        icon = AppIcons.resolve("edit-3"),
                        onClick = { onNavigateToEdit(item.habit.id) },
                        contentDescription = "Edit habit",
                    )
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).fadingEdges(),
            contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            // Today
            item {
                MomentumCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    item.done -> "Done today"
                                    item.habit.targetCount > 1 -> item.statusText()
                                    item.scheduled -> "Not done yet today"
                                    else -> "Not scheduled today"
                                },
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append(HabitEngine.describeSchedule(item.habit.days))
                                    if (item.habit.targetCount > 1) {
                                        append(" \u00B7 ${item.habit.targetCount} ${item.habit.unit}".trimEnd())
                                        append(" a day")
                                    }
                                    item.habit.reminderTime?.let { append(" \u00B7 reminder ${formatClockTime(it)}") }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(Spacing.md))
                        HabitCheck(
                            item = item, onStep = { viewModel.step(state.today) }, size = 60.dp,
                            onSetCount = { viewModel.setCount(it) },
                        )
                    }
                }
            }

            // Streaks and totals
            item {
                MomentumCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        val stats = item.stats
                        Stat("Streak", dayCount(stats.currentStreak), Modifier.weight(1f))
                        Stat("Best", dayCount(stats.bestStreak), Modifier.weight(1f))
                        Stat("Last 30 days", "${(stats.recentRate * 100).toInt()}%", Modifier.weight(1f))
                    }
                }
            }

            // The past week, tappable
            item {
                MomentumSectionHeader(title = "This week")
            }
            item {
                MomentumCard {
                    RecentDays(
                        days = item.recent,
                        color = item.color,
                        dot = 26.dp,
                        modifier = Modifier.fillMaxWidth(),
                        onDayClick = { day -> viewModel.step(day.date) },
                    )
                    Spacer(Modifier.height(Spacing.md))
                    Text(
                        text = "Tap a day to change it",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Whole history
            item {
                if (state.history.isEmpty()) {
                    EmptyHint("Nothing logged yet. Your history will build up here.")
                } else {
                    HeatmapGrid(
                        dailyTotals = state.history,
                        accentColor = item.color,
                        startDate = item.habit.startDate,
                        todayStr = state.today.toString(),
                    )
                }
            }
        }
    }
}

private fun dayCount(days: Int): String = if (days == 1) "1 day" else "$days days"

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(Ui.field)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = Spacing.sm, vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
