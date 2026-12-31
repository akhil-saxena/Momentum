package com.momentum.app.ui.screens.search

import androidx.compose.foundation.lazy.rememberLazyListState
import com.momentum.app.util.NoteFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.components.EmptyHint
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.IconBadge
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumSectionHeader
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.components.MomentumTopBar
import com.momentum.app.ui.screens.journal.LocalJournalLocked
import com.momentum.app.ui.screens.journal.Mood
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * One search across tasks, goals, habits, notes and the journal. Results are grouped by kind
 * and each opens the thing it found.
 *
 * @param onOpenTask Called with a task's due date (or null) to show it on the Tasks tab.
 */
@Composable
fun SearchScreen(
    onNavigateBack: () -> Unit,
    onOpenTask: (dueDate: String?) -> Unit,
    onOpenGoal: (String) -> Unit,
    onOpenHabit: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenJournal: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { Analytics.screenView("SearchScreen") }
    val query by viewModel.query.collectAsState()
    val found by viewModel.results.collectAsState()
    // A locked journal stays out of search results.
    val results = if (LocalJournalLocked.current) found.copy(journal = emptyList()) else found
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Scaffold(
        topBar = {
            Column {
                MomentumTopBar(title = "Search", onBack = onNavigateBack)
                MomentumTextField(
                    value = query,
                    onValueChange = viewModel::search,
                    label = "Tasks, goals, habits, notes, journal",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.screen)
                        .padding(bottom = Spacing.sm)
                        .focusRequester(focus),
                    trailingIcon = {
                        Icon(AppIcons.resolve("search"), contentDescription = null, modifier = Modifier.size(IconSize.md))
                    },
                )
            }
        },
    ) { padding ->
        val scroll = rememberLazyListState()
        when {
            query.isBlank() -> Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Find anything",
                    subtitle = "Type a word or two; everything you have written in Momentum is searched",
                    icon = AppIcons.resolve("search"),
                )
            }
            results.count == 0 -> Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
                EmptyHint("Nothing matches \u201C${query.trim()}\u201D.", modifier = Modifier.padding(Spacing.screen))
            }
            else -> LazyColumn(
                state = scroll,
                modifier = Modifier.fillMaxSize().padding(padding).imePadding().fadingEdges(scroll),
                contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                if (results.tasks.isNotEmpty()) {
                    item(key = "h_tasks") { MomentumSectionHeader(title = "Tasks") }
                    items(results.tasks, key = { "t_${it.id}" }) { task ->
                        ResultRow(
                            icon = AppIcons.resolve("check-square"), color = Hue.Tasks,
                            title = task.title,
                            detail = listOfNotNull(
                                when {
                                    task.archivedAt != null -> "Archived"
                                    task.completedAt != null -> "Done"
                                    else -> null
                                },
                                task.dueDate?.let { DateUtils.formatFriendly(it) },
                            ).joinToString(" \u00B7 ").ifEmpty { "No date" },
                            onClick = { onOpenTask(task.dueDate) },
                        )
                    }
                }
                if (results.goals.isNotEmpty()) {
                    item(key = "h_goals") { MomentumSectionHeader(title = "Goals") }
                    items(results.goals, key = { "g_${it.id}" }) { goal ->
                        ResultRow(
                            icon = AppIcons.resolve(goal.icon), color = parseHexColor(goal.color) ?: Hue.Goals,
                            title = goal.name,
                            detail = if (goal.archived == 1) "Archived goal" else "Goal",
                            onClick = { onOpenGoal(goal.id) },
                        )
                    }
                }
                if (results.habits.isNotEmpty()) {
                    item(key = "h_habits") { MomentumSectionHeader(title = "Habits") }
                    items(results.habits, key = { "h_${it.id}" }) { habit ->
                        ResultRow(
                            icon = AppIcons.resolve(habit.icon), color = parseHexColor(habit.color) ?: Hue.Habits,
                            title = habit.name,
                            detail = if (habit.archivedAt != null) "Archived habit" else "Habit",
                            onClick = { onOpenHabit(habit.id) },
                        )
                    }
                }
                if (results.notes.isNotEmpty()) {
                    item(key = "h_notes") { MomentumSectionHeader(title = "Notes") }
                    items(results.notes, key = { "n_${it.id}" }) { note ->
                        ResultRow(
                            icon = AppIcons.resolve("note"), color = Hue.Notes,
                            title = note.title.ifBlank { NoteFormat.preview(note.body).lineSequence().firstOrNull().orEmpty() },
                            detail = if (note.title.isBlank()) "Note" else NoteFormat.preview(note.body).replace('\n', ' '),
                            onClick = { onOpenNote(note.id) },
                        )
                    }
                }
                if (results.journal.isNotEmpty()) {
                    item(key = "h_journal") { MomentumSectionHeader(title = "Journal") }
                    items(results.journal, key = { "j_${it.date}" }) { entry ->
                        val mood = Mood.of(entry.mood)
                        ResultRow(
                            icon = mood?.icon ?: AppIcons.resolve("journal"), color = mood?.color ?: Hue.Journal,
                            title = LocalDate.parse(entry.date).format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())),
                            detail = entry.body.replace('\n', ' '),
                            onClick = { onOpenJournal(entry.date) },
                        )
                    }
                }
            }
        }
    }
}

/** One thing a search found: what kind it is (by its badge), its name, and a line about it. */
@Composable
private fun ResultRow(icon: ImageVector, color: Color, title: String, detail: String, onClick: () -> Unit) {
    MomentumCard(padding = Spacing.md, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = icon, color = color)
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (detail.isNotBlank()) {
                    Spacer(Modifier.height(Spacing.xs / 2))
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
