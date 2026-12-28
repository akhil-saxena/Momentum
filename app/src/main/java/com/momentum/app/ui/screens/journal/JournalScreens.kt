package com.momentum.app.ui.screens.journal

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.components.ChoiceGroup
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumCircleButton
import com.momentum.app.ui.components.MomentumSectionHeader
import com.momentum.app.ui.components.MomentumTopBar
import com.momentum.app.ui.components.PlainTextField
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.Analytics
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val JOURNAL_PROMPTS = listOf("One good thing today", "What I learned", "Tomorrow I will")

/**
 * One day's journal entry: how the day felt and whatever there is to say about it. It saves
 * itself on the way out.
 *
 * @param onOpenAll Opens the list of every entry.
 */
@Composable
fun JournalEditScreen(
    onNavigateBack: () -> Unit,
    onOpenAll: () -> Unit,
    viewModel: JournalEditViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { Analytics.screenView("JournalEditScreen") }
    val draft by viewModel.draft.collectAsState()
    val day = remember(viewModel.date) { LocalDate.parse(viewModel.date) }
    val today = remember { LocalDate.now() }

    LifecycleStartEffect(Unit) {
        onStopOrDispose { viewModel.save() }
    }

    Scaffold(
        topBar = {
            MomentumTopBar(
                title = when (day) {
                    today -> "Today"
                    today.minusDays(1) -> "Yesterday"
                    else -> day.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))
                },
                subtitle = day.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())),
                onBack = onNavigateBack,
                titleIcon = AppIcons.resolve("journal"),
                titleIconTint = Hue.Journal,
                actions = {
                    MomentumCircleButton(
                        icon = AppIcons.resolve("list"),
                        onClick = { viewModel.save(); onOpenAll() },
                        contentDescription = "All journal entries",
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen, vertical = Spacing.lg),
        ) {
            ChoiceGroup(label = if (day == today) "How is today going?" else "How was the day?") {
                MoodPicker(selected = draft.mood, onSelect = viewModel::setMood)
            }
            Spacer(Modifier.height(Spacing.xl))
            PlainTextField(
                value = draft.body,
                onValueChange = viewModel::setBody,
                placeholder = "Write about your day\u2026",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Spacing.xl))
            ChoiceGroup(label = "Not sure where to start?") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    JOURNAL_PROMPTS.forEach { prompt ->
                        MomentumChip(selected = false, onClick = { viewModel.addPrompt(prompt) }, label = prompt)
                    }
                }
            }
        }
    }
}

/**
 * Every journal entry, newest first, under a heading for each month.
 *
 * @param onOpenEntry Called with a date (ISO) to open that day's entry.
 */
@Composable
fun JournalScreen(
    onNavigateBack: () -> Unit,
    onOpenEntry: (String) -> Unit,
    viewModel: JournalViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { Analytics.screenView("JournalScreen") }
    val months by viewModel.months.collectAsState()
    val count = months?.sumOf { it.entries.size } ?: 0

    Scaffold(
        topBar = {
            MomentumTopBar(
                title = "Journal",
                subtitle = when {
                    months == null -> null
                    count == 1 -> "1 entry"
                    else -> "$count entries"
                },
                onBack = onNavigateBack,
                actions = {
                    MomentumCircleButton(
                        icon = AppIcons.resolve("edit-3"),
                        onClick = { onOpenEntry(LocalDate.now().toString()) },
                        contentDescription = "Write today's entry",
                    )
                },
            )
        },
    ) { padding ->
        val loaded = months
        if (loaded != null && loaded.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "No entries yet",
                    subtitle = "A few lines a day adds up to a record of the year",
                    ctaText = "Write Today's Entry",
                    onCta = { onOpenEntry(LocalDate.now().toString()) },
                    icon = AppIcons.resolve("journal"),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).fadingEdges(),
                contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.cardGap),
            ) {
                loaded.orEmpty().forEach { month ->
                    item(key = "month_${month.label}") { MomentumSectionHeader(title = month.label) }
                    items(month.entries, key = { it.date }) { entry ->
                        JournalEntryCard(entry = entry, onClick = { onOpenEntry(entry.date) })
                    }
                }
            }
        }
    }
}

/** One day in the journal list: the date in a column, then the mood and the first lines. */
@Composable
private fun JournalEntryCard(entry: JournalEntryEntity, onClick: () -> Unit) {
    val day = remember(entry.date) { LocalDate.parse(entry.date) }
    val mood = Mood.of(entry.mood)
    MomentumCard(padding = Spacing.lg, onClick = onClick) {
        Row(verticalAlignment = Alignment.Top) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(40.dp)) {
                Text(
                    text = day.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault())),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = day.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                if (mood != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(mood.icon, contentDescription = null, tint = mood.color, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(Spacing.xs))
                        Text(mood.label, style = MaterialTheme.typography.labelMedium, color = mood.color)
                    }
                    if (entry.body.isNotBlank()) Spacer(Modifier.height(Spacing.xs))
                }
                if (entry.body.isNotBlank()) {
                    Text(
                        text = entry.body,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
