package com.momentum.app.ui.screens.review

import androidx.compose.foundation.lazy.rememberLazyListState
import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.screens.journal.LocalJournalLocked
import com.momentum.app.ui.components.IconLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.engine.GoalWeek
import com.momentum.app.engine.HabitWeek
import com.momentum.app.engine.WeekReview
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.IconBadge
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumCircleButton
import com.momentum.app.ui.components.MomentumSectionHeader
import com.momentum.app.ui.components.MomentumTopBar
import com.momentum.app.ui.screens.habits.DayMark
import com.momentum.app.ui.screens.habits.HabitDay
import com.momentum.app.ui.screens.habits.RecentDays
import com.momentum.app.ui.screens.journal.Mood
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.LocalWeekStart
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.util.Analytics
import com.momentum.app.util.formatAmount
import com.momentum.app.util.formatNum
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

/**
 * A week summed up: what got done, how the habits held, what was logged on each goal against
 * the week before, and how the days felt. Opens on the current week; the arrows step back
 * through earlier ones.
 */
@Composable
fun ReviewScreen(
    onNavigateBack: () -> Unit,
    viewModel: ReviewViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { Analytics.screenView("ReviewScreen") }
    val firstDay = LocalWeekStart.current
    var weeksBack by rememberSaveable { mutableIntStateOf(0) }
    val start = LocalDate.now().with(TemporalAdjusters.previousOrSame(firstDay)).minusWeeks(weeksBack.toLong())
    LaunchedEffect(start) { viewModel.load(start) }
    val review by viewModel.review.collectAsState()

    val range = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
    val journalLocked = LocalJournalLocked.current

    Scaffold(
        topBar = {
            MomentumTopBar(
                title = when (weeksBack) {
                    0 -> "This week"
                    1 -> "Last week"
                    else -> "Week in review"
                },
                subtitle = "${start.format(range)} \u2013 ${start.plusDays(6).format(range)}",
                onBack = onNavigateBack,
                actions = {
                    MomentumCircleButton(
                        icon = AppIcons.resolve("chevron-left"),
                        onClick = { weeksBack++ },
                        contentDescription = "Earlier week",
                    )
                    if (weeksBack > 0) {
                        MomentumCircleButton(
                            icon = AppIcons.resolve("chevron-right"),
                            onClick = { weeksBack-- },
                            contentDescription = "Later week",
                        )
                    }
                },
            )
        },
    ) { padding ->
        val week = review?.takeIf { it.start == start }
        val scroll = rememberLazyListState()
        when {
            week == null -> Box(Modifier.fillMaxSize().padding(padding))
            week.isEmpty -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Nothing to review",
                    subtitle = "Tasks, habits, goal progress and journal entries from this week will be summed up here",
                    icon = AppIcons.resolve("bar-chart-2"),
                )
            }
            else -> LazyColumn(
                state = scroll,
                modifier = Modifier.fillMaxSize().padding(padding).fadingEdges(scroll),
                contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.cardGap),
            ) {
                item { Headline(week) }
                // How the days felt comes from the journal, so it stays hidden while that is locked.
                if (week.moods.any { it != null } && !journalLocked) {
                    item { MomentumSectionHeader(title = "How the days felt") }
                    item { MoodWeek(week) }
                }
                if (week.goals.isNotEmpty()) {
                    item { MomentumSectionHeader(title = "Goals") }
                    items(week.goals, key = { "goal_${it.goal.id}" }) { GoalRow(it, weekOver = weeksBack > 0) }
                }
                if (week.habits.isNotEmpty()) {
                    item { MomentumSectionHeader(title = "Habits") }
                    items(week.habits, key = { "habit_${it.habit.id}" }) { HabitRow(it, week.start) }
                }
            }
        }
    }
}

/** The week in three numbers, and the day most got done. */
@Composable
private fun Headline(week: WeekReview) {
    MomentumCard {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Stat(
                value = week.tasksDone.toString(),
                label = if (week.tasksDone == 1) "Task done" else "Tasks done",
                modifier = Modifier.weight(1f),
            )
            Stat(
                value = week.habitRate?.let { "${(it * 100).roundToInt()}%" } ?: "\u2013",
                label = "Habits kept",
                modifier = Modifier.weight(1f),
            )
            Stat(
                value = "${week.journalDays}/7",
                label = "Days written",
                modifier = Modifier.weight(1f),
            )
        }
        week.bestDay?.let { day ->
            Spacer(Modifier.height(Spacing.md))
            IconLabel(
                icon = AppIcons.resolve("star"),
                text = "Most got done on ${day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())}",
                tint = Hue.Sun.asInk,
                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                gap = Spacing.sm,
            )
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(Ui.field)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = Spacing.xs, vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** Seven days, each with the face chosen in that day's journal, and what they average to. */
@Composable
private fun MoodWeek(week: WeekReview) {
    MomentumCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            week.moods.forEachIndexed { index, value ->
                val mood = Mood.of(value)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        week.start.plusDays(index.toLong()).dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                        if (mood != null) {
                            Icon(mood.icon, contentDescription = mood.label, tint = mood.color.asInk, modifier = Modifier.size(28.dp))
                        } else {
                            Box(Modifier.size(5.dp).clip(Ui.round).background(MaterialTheme.colorScheme.outlineVariant))
                        }
                    }
                }
            }
        }
        week.averageMood?.let { average ->
            val mood = Mood.of(average.roundToInt())
            if (mood != null) {
                Spacer(Modifier.height(Spacing.md))
                Text(
                    "On the whole: ${mood.label.lowercase()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * A goal's week: how much was logged, and how that compares with the week before.
 *
 * @param weekOver False for the week still in progress, where "less than last week" would be
 *   an unfair comparison against seven full days; it then just states last week's figure.
 */
@Composable
private fun GoalRow(week: GoalWeek, weekOver: Boolean) {
    val goal = week.goal
    val change = week.amount - week.previous
    MomentumCard(padding = Spacing.lg) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = AppIcons.resolve(goal.icon), color = parseHexColor(goal.color) ?: Hue.Goals)
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(goal.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        week.previous == 0.0 -> "Nothing the week before"
                        !weekOver -> "${formatAmount(week.previous, goal.unit)} the week before"
                        change > 0 -> "${formatNum(change)} more than the week before"
                        change < 0 -> "${formatNum(-change)} less than the week before"
                        else -> "Same as the week before"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (weekOver && change > 0 && week.previous > 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            Text(formatAmount(week.amount, goal.unit), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** A habit's week: days done out of days scheduled, and the seven days as dots. */
@Composable
private fun HabitRow(week: HabitWeek, start: LocalDate) {
    val habit = week.habit
    val color = parseHexColor(habit.color) ?: Hue.Habits
    val today = LocalDate.now()
    MomentumCard(padding = Spacing.lg) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = AppIcons.resolve(habit.icon), color = color)
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(habit.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${week.done} of ${week.scheduled} ${if (week.scheduled == 1) "day" else "days"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            RecentDays(
                days = week.days.mapIndexed { index, done ->
                    val date = start.plusDays(index.toLong())
                    HabitDay(
                        date = date,
                        mark = when {
                            done == true -> DayMark.DONE
                            done == null -> DayMark.OFF
                            date == today -> DayMark.OPEN
                            else -> DayMark.MISSED
                        },
                        count = 0,
                    )
                },
                color = color,
            )
        }
    }
}
