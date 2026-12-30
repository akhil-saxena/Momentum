package com.momentum.app.ui.screens.journal

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.momentum.app.ui.components.ActionSheet
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.util.JournalExport
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.momentum.app.ui.components.IconLabel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.momentum.app.ui.theme.Ui
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ScaffoldDefaults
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
import com.momentum.app.ui.components.MomentumLargeTopBar
import com.momentum.app.ui.components.MomentumTopBar
import androidx.compose.foundation.layout.RowScope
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
 * @param onOpenEntry Called with a date (ISO) to open another day's entry.
 */
@Composable
fun JournalEditScreen(
    onNavigateBack: () -> Unit,
    onOpenAll: () -> Unit,
    onOpenEntry: (String) -> Unit,
    viewModel: JournalEditViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { Analytics.screenView("JournalEditScreen") }
    val draft by viewModel.draft.collectAsState()
    val day = remember(viewModel.date) { LocalDate.parse(viewModel.date) }
    val today = remember { LocalDate.now() }
    val anniversary by viewModel.anniversary.collectAsState()
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setPhoto(uri)
    }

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
            Spacer(Modifier.height(Spacing.lg))
            JournalPhotoSection(
                photo = draft.photo,
                onPick = {
                    pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onRemove = viewModel::removePhoto,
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
            anniversary?.let { past ->
                Spacer(Modifier.height(Spacing.xl))
                OnThisDayCard(anniversary = past, onClick = { viewModel.save(); onOpenEntry(past.entry.date) })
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
    onNavigateBack: (() -> Unit)?,
    onOpenEntry: (String) -> Unit,
    viewModel: JournalViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { Analytics.screenView("JournalScreen") }
    val months by viewModel.months.collectAsState()
    val count = months?.sumOf { it.entries.size } ?: 0
    val moodTrend by viewModel.moodTrend.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showExport by remember { mutableStateOf(false) }
    // Builds the file off the main thread, then hands it to the share sheet.
    fun export(pdf: Boolean) {
        val all = viewModel.allEntries()
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                val name = "journal-${LocalDate.now()}" + if (pdf) ".pdf" else ".txt"
                File(context.cacheDir, name).also {
                    if (pdf) JournalExport.writePdf(context, all, it) else it.writeText(JournalExport.toText(all))
                }
            }
            JournalExport.share(context, file, if (pdf) "application/pdf" else "text/plain")
        }
    }
    val onThisDay by viewModel.onThisDay.collectAsState()

    Scaffold(
        // As a page the app shell and the page title take care of the system bars.
        contentWindowInsets = if (onNavigateBack == null) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            val subtitle = when {
                months == null -> null
                count == 1 -> "1 entry"
                else -> "$count entries"
            }
            val actions: @Composable RowScope.() -> Unit = {
                if (count > 0) {
                    MomentumCircleButton(
                        icon = AppIcons.resolve("share"),
                        onClick = { showExport = true },
                        contentDescription = "Export journal",
                    )
                }
                MomentumCircleButton(
                    icon = AppIcons.resolve("edit-3"),
                    onClick = { onOpenEntry(LocalDate.now().toString()) },
                    contentDescription = "Write today's entry",
                )
            }
            // As a page of its own the journal has a page's title; opened over another screen
            // it has a way back.
            if (onNavigateBack != null) {
                MomentumTopBar(title = "Journal", subtitle = subtitle, onBack = onNavigateBack, actions = actions)
            } else {
                MomentumLargeTopBar(title = "Journal", subtitle = subtitle, actions = actions)
            }
        },
    ) { padding ->
        val loaded = months
        if (loaded != null && loaded.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "No entries yet",
                    subtitle = "A few lines a day adds up to a record of the year",
                    ctaText = "Write today's entry",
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
                moodTrend?.let { trend -> item(key = "mood_trend") { MoodTrendCard(trend) } }
                items(onThisDay, key = { "then_${it.entry.date}" }) { past ->
                    OnThisDayCard(anniversary = past, onClick = { onOpenEntry(past.entry.date) })
                }
                loaded.orEmpty().forEach { month ->
                    item(key = "month_${month.label}") { MomentumSectionHeader(title = month.label) }
                    items(month.entries, key = { it.date }) { entry ->
                        JournalEntryCard(entry = entry, onClick = { onOpenEntry(entry.date) })
                    }
                }
            }
        }
    }

    ExportSheet(visible = showExport, onDismiss = { showExport = false }, onExport = { export(it) })
}

/** The two ways to take the journal out of the app. */
@Composable
private fun ExportSheet(visible: Boolean, onDismiss: () -> Unit, onExport: (pdf: Boolean) -> Unit) {
    ActionSheet(
        visible = visible,
        title = "Export journal",
        onDismiss = onDismiss,
        actions = listOf(
            SheetAction("As a PDF, with photos", AppIcons.resolve("image")) { onExport(true) },
            SheetAction("As plain text", AppIcons.resolve("note")) { onExport(false) },
        ),
    )
}

/** One day in the journal list: the date in a column, then the mood and the first lines. */
@Composable
private fun JournalEntryCard(entry: JournalEntryEntity, onClick: () -> Unit) {
    val day = remember(entry.date) { LocalDate.parse(entry.date) }
    val mood = Mood.of(entry.mood)
    val photo = rememberJournalPhoto(entry.photo, maxEdge = 200)
    MomentumCard(padding = Spacing.lg, onClick = onClick) {
        // With nothing written, the mood alone sits level with the date.
        Row(verticalAlignment = if (entry.body.isBlank()) Alignment.CenterVertically else Alignment.Top) {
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
                    IconLabel(
                        icon = mood.icon,
                        text = mood.label,
                        tint = mood.color,
                        style = MaterialTheme.typography.labelMedium,
                        gap = Spacing.xs,
                    )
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
            if (photo != null) {
                Spacer(Modifier.width(Spacing.md))
                Image(
                    bitmap = photo.asImageBitmap(),
                    contentDescription = "Photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(Ui.badge),
                )
            }
        }
    }
}
