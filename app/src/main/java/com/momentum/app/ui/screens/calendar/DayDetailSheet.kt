package com.momentum.app.ui.screens.calendar

import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.screens.habits.HabitCount
import com.momentum.app.ui.screens.habits.HabitLine
import com.momentum.app.ui.components.GoalDot
import com.momentum.app.ui.theme.cardBorder
import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.theme.checkRing
import com.momentum.app.ui.theme.onAccentFill
import com.momentum.app.ui.theme.accentFill
import java.util.Locale
import java.time.format.DateTimeFormatter
import java.time.LocalDate
import com.momentum.app.util.formatClockTime
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.screens.journal.JournalRow
import com.momentum.app.ui.screens.habits.HabitItem
import com.momentum.app.ui.screens.habits.HabitCheck
import com.momentum.app.ui.components.IconBadge
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.data.model.HabitEntity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.remember
import androidx.compose.foundation.selection.toggleable
import com.momentum.app.util.formatAmount
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.components.EmptyHint
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.DayDetail
import com.momentum.app.ui.components.AnimatedProgressBar
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumMiniCard
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import com.momentum.app.util.formatNum


/**
 * What a calendar day held, in the same language as the Today list: the goals that were
 * logged against, the day's tasks and habits (both tickable), and its journal entry.
 *
 * @param dayDetail the day to show, or null to hide the sheet
 * @param selectedGoalUnit unit of the goal the calendar is filtered to, if any
 * @param selectedGoalColor colour of that goal, used for its progress bar
 * @param selectedGoalId when set, only that goal's tasks are listed
 * @param goalColorMap goal id to colour, for the badge on each task
 * @param goalNameMap goal id to name, which the classic look writes under each task
 * @param onViewTasksForDate opens the Tasks tab filtered to this day
 * @param habits habits that apply on the day, with that day's count
 * @param journal the day's journal entry, if there is one
 * @param inline draws the day in place, for a side panel, instead of in a bottom sheet
 */
@Composable
fun DayDetailSheet(
    dayDetail: DayDetail?,
    selectedGoalUnit: String?,
    selectedGoalColor: Color,
    selectedGoalId: String? = null,
    goalColorMap: Map<String, String> = emptyMap(),
    goalNameMap: Map<String, String> = emptyMap(),
    onDismiss: () -> Unit,
    onViewTasksForDate: ((String) -> Unit)? = null,
    onToggleTask: ((String) -> Unit)? = null,
    journal: JournalEntryEntity? = null,
    onOpenJournal: ((String) -> Unit)? = null,
    habits: List<HabitItem> = emptyList(),
    onStepHabit: (HabitEntity) -> Unit = {},
    inline: Boolean = false,
) {
    val body: @Composable () -> Unit = body@{
        val detail = dayDetail ?: return@body
        val today = DateUtils.today()
        val isFuture = DateUtils.isAfter(detail.date, today)
        val unit = selectedGoalUnit ?: "units"
        val day = remember(detail.date) { LocalDate.parse(detail.date) }
        val tasks = if (selectedGoalId != null) detail.tasks.filter { it.goalId == selectedGoalId } else detail.tasks
        // With the calendar filtered to one goal, habits and the journal are beside the point.
        val shownHabits = if (selectedGoalId == null) habits else emptyList()
        val total = tasks.size + shownHabits.size
        val done = tasks.count { it.completedAt != null } + shownHabits.count { it.done }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    // On the classic calendar the day is part of the page, so it keeps its margins.
                    horizontal = if (inline && AppLook.classic) Spacing.screen else Spacing.sheet,
                )
                .padding(top = Spacing.xs, bottom = Spacing.sheet),
        ) {
            // Header: the day, and how much of it is done
            Text(
                text = day.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = when {
                    total == 0 && isFuture -> "Nothing planned yet"
                    total == 0 -> DateUtils.formatFriendly(detail.date).takeIf { it == "Today" || it == "Yesterday" } ?: "Nothing was planned"
                    done >= total -> "All $total done"
                    else -> "$done of $total done"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (total > 0 && done >= total) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // The goal the calendar is filtered to: logged against what the day asked for
            if (detail.required > 0) {
                SheetSection("Progress") {
                    SheetRow {
                        Column(modifier = Modifier.weight(1f).padding(vertical = Spacing.xs)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    "${formatNum(detail.logged)} / ${formatNum(detail.required)} $unit",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                if (detail.remaining > 0) {
                                    Text(
                                        "${formatNum(detail.remaining)} to go",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.height(Spacing.sm))
                            AnimatedProgressBar(
                                progress = (detail.logged / detail.required).toFloat().coerceIn(0f, 1f),
                                color = selectedGoalColor,
                            )
                        }
                    }
                }
            } else if (detail.logged > 0 && detail.goalSummaries.isEmpty()) {
                SheetSection("Progress") {
                    SheetRow { Text("${formatAmount(detail.logged, unit)} logged", style = MaterialTheme.typography.titleMedium) }
                }
            }

            // Goals logged against that day
            if (detail.goalSummaries.isNotEmpty()) {
                SheetSection("Goals") {
                    detail.goalSummaries.forEach { summary ->
                        SheetRow {
                            IconBadge(
                                icon = AppIcons.resolve(summary.goalIcon),
                                color = parseHexColor(summary.goalColor) ?: MaterialTheme.colorScheme.primary,
                                size = 36.dp,
                            )
                            Spacer(Modifier.width(Spacing.md))
                            Text(
                                summary.goalName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(Spacing.sm))
                            Text(
                                formatAmount(summary.logged, summary.goalUnit),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Tasks due that day
            if (tasks.isNotEmpty()) {
                SheetSection(
                    title = "Tasks",
                    action = onViewTasksForDate?.let { open -> "Open in Tasks" to { open(detail.date) } },
                ) {
                    tasks.forEach { task ->
                        val completed = task.completedAt != null
                        val overdue = !completed && task.dueDate != null && task.dueDate < today
                        val color = (task.goalId?.let { goalColorMap[it] }?.let(::parseHexColor) ?: Hue.Tasks)
                        SheetRow {
                            if (AppLook.classic) Spacer(Modifier.width(Spacing.xs)) else {
                                IconBadge(
                                    icon = AppIcons.resolve("check-square"),
                                    color = if (completed) color.copy(alpha = 0.5f) else color,
                                    size = 36.dp,
                                )
                                Spacer(Modifier.width(Spacing.md))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (completed) TextDecoration.LineThrough else null,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val sub = listOfNotNull(
                                    "Overdue".takeIf { overdue },
                                    task.dueTime?.takeIf { it.isNotBlank() }?.let { formatClockTime(it) },
                                ).joinToString(" \u00B7 ")
                                val goalName = if (AppLook.classic) task.goalId?.let { goalNameMap[it] } else null
                                if (goalName != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        if (sub.isNotEmpty()) Text(
                                            sub, style = MaterialTheme.typography.labelSmall,
                                            color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        GoalDot(text = goalName, color = color)
                                    }
                                } else if (sub.isNotEmpty()) {
                                    Text(
                                        sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            TaskCheck(completed = completed, title = task.title, onToggle = { onToggleTask?.invoke(task.id) })
                        }
                    }
                }
            }

            // Habits that applied that day
            if (shownHabits.isNotEmpty()) {
                SheetSection("Habits") {
                    shownHabits.forEach { item ->
                        SheetRow {
                            if (AppLook.classic) Spacer(Modifier.width(Spacing.xs)) else {
                                IconBadge(
                                    icon = AppIcons.resolve(item.habit.icon),
                                    color = if (item.done) item.color.copy(alpha = 0.5f) else item.color,
                                    size = 36.dp,
                                )
                                Spacer(Modifier.width(Spacing.md))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.habit.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (AppLook.classic) HabitLine(item)
                                else if (item.habit.targetCount > 1) {
                                    Text(
                                        item.statusText(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            HabitCount(item)
                            HabitCheck(item = item, onStep = { onStepHabit(item.habit) }, enabled = !isFuture)
                        }
                    }
                }
            }

            // Nothing at all
            val empty = detail.goalSummaries.isEmpty() && tasks.isEmpty() && shownHabits.isEmpty() && detail.logged == 0.0
            if (empty && (journal == null || selectedGoalId != null)) {
                Spacer(Modifier.height(Spacing.lg))
                EmptyHint(if (isFuture) "Nothing planned for this day yet." else "Nothing logged or planned for this day.")
            }

            // The day's journal: read it, or write it if the day has happened
            if (onOpenJournal != null && !isFuture && selectedGoalId == null) {
                SheetSection("Journal") {
                    JournalRow(
                        entry = journal,
                        prompt = "Write about this day",
                        onClick = { onOpenJournal(detail.date) },
                        flat = true,
                    )
                }
            }
        }
    }
    if (inline) body() else MomentumBottomSheet(visible = dayDetail != null, onDismiss = onDismiss) { body() }
}

/** A captioned group of rows in the sheet, with an optional text action beside the caption. */
@Composable
private fun SheetSection(
    title: String,
    action: Pair<String, () -> Unit>? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.lg).heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (action != null) {
            Text(
                action.first,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clip(Ui.small).clickable(onClick = action.second).padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm), content = content)
}

/**
 * One row in the sheet. Rows sit on the sheet's own paper colour, so they are softly tinted
 * blocks, where the same items on a screen would be raised cards.
 */
@Composable
private fun SheetRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                // On the classic look's plain page a row is a card like any other.
                if (AppLook.classic) Modifier.background(MaterialTheme.colorScheme.surface, Ui.card).border(cardBorder(), Ui.card)
                else Modifier.background(MaterialTheme.colorScheme.surfaceVariant, Ui.field)
            )
            .heightIn(min = if (AppLook.classic) 56.dp else 60.dp)
            .padding(start = Spacing.md, end = Spacing.sm, top = Spacing.sm, bottom = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** The ring that ticks a task off: an outline when open, filled with a check when done. */
@Composable
private fun TaskCheck(completed: Boolean, title: String, onToggle: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(Ui.check)
            .toggleable(value = completed, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { contentDescription = "Done: $title" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(ComponentSize.check)
                .then(
                    if (completed) Modifier.background(MaterialTheme.colorScheme.accentFill, Ui.check)
                    else Modifier.border(2.dp, MaterialTheme.colorScheme.checkRing, Ui.check),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (completed) {
                Icon(
                    AppIcons.resolve("check"), contentDescription = null,
                    tint = MaterialTheme.colorScheme.onAccentFill, modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
