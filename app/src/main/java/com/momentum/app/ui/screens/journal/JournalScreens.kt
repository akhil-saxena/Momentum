package com.momentum.app.ui.screens.journal

import androidx.compose.foundation.background
import androidx.compose.material3.Icon
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import com.momentum.app.ui.components.IconLabel
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.util.PhotoList
import com.momentum.app.util.TagList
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
    val summary by viewModel.summary.collectAsState()
    val knownTags by viewModel.knownTags.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pickPhotos = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(JournalEditViewModel.MAX_PHOTOS),
    ) { uris -> if (uris.isNotEmpty()) viewModel.addPhotos(uris) }
    var showPlace by remember { mutableStateOf(false) }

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
            Spacer(Modifier.height(Spacing.lg))
            // Where and when: the place is the user's to add, the time is kept on its own.
            Row(verticalAlignment = Alignment.CenterVertically) {
                MomentumChip(
                    selected = draft.place != null,
                    onClick = { showPlace = true },
                    label = draft.place ?: "Add a place",
                    leadingIcon = AppIcons.resolve("place"),
                    accentColor = Hue.Journal,
                )
                draft.writtenAt?.let { stamp ->
                    Spacer(Modifier.width(Spacing.md))
                    IconLabel(
                        icon = AppIcons.resolve("clock"),
                        text = "Written " + writtenLabel(stamp, viewModel.date),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Spacer(Modifier.height(Spacing.xl))
            PlainTextField(
                value = draft.body,
                onValueChange = viewModel::setBody,
                // A different question each day, for the days the page stays blank.
                placeholder = OPENERS[day.dayOfYear % OPENERS.size],
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Spacing.lg))
            JournalPhotosSection(
                photos = draft.photos,
                canAdd = draft.photos.size < JournalEditViewModel.MAX_PHOTOS,
                onPick = {
                    pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onRemove = viewModel::removePhoto,
            )
            Spacer(Modifier.height(Spacing.xl))
            ChoiceGroup(label = "Tags") {
                TagEditor(
                    tags = draft.tags,
                    suggestions = knownTags.filter { it !in draft.tags }.take(8),
                    onAdd = viewModel::addTag,
                    onRemove = viewModel::removeTag,
                )
            }
            if (!summary.isEmpty) {
                Spacer(Modifier.height(Spacing.xl))
                DaySummaryCard(summary = summary, isToday = day == today)
            }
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

    PlaceSheet(
        visible = showPlace,
        place = draft.place,
        onDismiss = { showPlace = false },
        onSave = { viewModel.setPlace(it); showPlace = false },
        find = { viewModel.findPlace() },
    )
}

/** Questions the empty page asks, one a day. */
private val OPENERS = listOf(
    "What went well today?",
    "What is on your mind?",
    "What would you do differently?",
    "Who made today better?",
    "What are you looking forward to?",
    "What took the most out of you?",
    "What did you notice today?",
)

/** "9:42 PM", with the date as well when the entry was written on another day than its own. */
private fun writtenLabel(stamp: String, entryDate: String): String = runCatching {
    val at = java.time.LocalDateTime.parse(stamp)
    val time = at.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
    if (at.toLocalDate().toString() == entryDate) time
    else at.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())) + ", " + time
}.getOrDefault("")

/**
 * Every journal entry, newest first, under a heading for each month.
 *
 * @param onOpenEntry Called with a date (ISO) to open that day's entry.
 */
@Composable
fun JournalScreen(
    onNavigateBack: (() -> Unit)?,
    onOpenEntry: (String) -> Unit,
    onOpenInsights: () -> Unit = {},
    viewModel: JournalViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { Analytics.screenView("JournalScreen") }
    val months by viewModel.months.collectAsState()
    val moodTrend by viewModel.moodTrend.collectAsState()
    val total by viewModel.total.collectAsState()
    val count = total ?: 0
    val query by viewModel.query.collectAsState()
    val tagFilter by viewModel.tag.collectAsState()
    val tags by viewModel.tags.collectAsState()
    val streak by viewModel.streak.collectAsState()
    val moods by viewModel.moods.collectAsState()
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
                total == null -> null
                count == 1 -> "1 entry"
                else -> "$count entries"
            }?.let { if (streak >= 2) "$it \u00B7 $streak days in a row" else it }
            val actions: @Composable RowScope.() -> Unit = {
                if (count > 0) {
                    // The same button the Calendar uses for its review: what the entries add up to.
                    MomentumCircleButton(
                        icon = AppIcons.resolve("bar-chart-2"),
                        onClick = onOpenInsights,
                        contentDescription = "Journal insights",
                    )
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
        if (loaded != null && count == 0) {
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
                // A search is only worth its space once the journal is longer than a screen.
                if (count > 4) {
                    item(key = "search") {
                        MomentumTextField(
                            value = query,
                            onValueChange = viewModel::search,
                            label = "Search the journal",
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                Icon(AppIcons.resolve("search"), contentDescription = null, modifier = Modifier.size(IconSize.md))
                            },
                        )
                    }
                }
                if (tags.isNotEmpty()) {
                    item(key = "tags") {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            MomentumChip(selected = tagFilter == null, onClick = { viewModel.filterBy(null) }, label = "All")
                            tags.forEach { tag ->
                                MomentumChip(
                                    selected = tagFilter == tag,
                                    onClick = { viewModel.filterBy(if (tagFilter == tag) null else tag) },
                                    label = "#$tag",
                                    accentColor = Hue.Journal,
                                )
                            }
                        }
                    }
                }
                val searching = query.isNotBlank() || tagFilter != null
                if (searching && loaded.orEmpty().isEmpty()) {
                    item(key = "no_match") {
                        Text(
                            "No entry matches.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = Spacing.lg),
                        )
                    }
                }
                if (!searching) {
                    items(onThisDay, key = { "then_${it.entry.date}" }) { past ->
                        OnThisDayCard(anniversary = past, onClick = { onOpenEntry(past.entry.date) })
                    }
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
    val photoNames = remember(entry.photo) { PhotoList.parse(entry.photo) }
    val photo = rememberJournalPhoto(photoNames.firstOrNull(), maxEdge = 200)
    val tags = remember(entry.tags) { TagList.parse(entry.tags) }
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
                // Where it was written and what it is about, quietly under the words.
                val foot = listOfNotNull(entry.place?.takeIf { it.isNotBlank() }, tags.joinToString(" ") { "#$it" }.ifEmpty { null })
                if (foot.isNotEmpty()) {
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = foot.joinToString(" \u00B7 "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (photo != null) {
                Spacer(Modifier.width(Spacing.md))
                Box {
                    Image(
                        bitmap = photo.asImageBitmap(),
                        contentDescription = if (photoNames.size > 1) "${photoNames.size} photos" else "Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(Ui.badge),
                    )
                    if (photoNames.size > 1) {
                        Text(
                            "+${photoNames.size - 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .background(Color.Black.copy(alpha = 0.55f), Ui.small)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }
    }
}


/**
 * What the journal adds up to: how often it is written, how the days have felt lately, and a
 * month of moods to look back through. Reached from the chart button on the Journal page.
 */
@Composable
fun JournalInsightsScreen(
    onNavigateBack: () -> Unit,
    onOpenEntry: (String) -> Unit,
    viewModel: JournalViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { Analytics.screenView("JournalInsightsScreen") }
    val total by viewModel.total.collectAsState()
    val streak by viewModel.streak.collectAsState()
    val moodTrend by viewModel.moodTrend.collectAsState()
    val moods by viewModel.moods.collectAsState()
    val tags by viewModel.tags.collectAsState()
    Scaffold(
        topBar = {
            MomentumTopBar(
                title = "Journal insights", onBack = onNavigateBack,
                titleIcon = AppIcons.resolve("journal"), titleIconTint = Hue.Journal,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.cardGap),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                InsightTile("${total ?: 0}", if (total == 1) "Entry" else "Entries", Modifier.weight(1f))
                InsightTile("$streak", if (streak == 1) "Day in a row" else "Days in a row", Modifier.weight(1f))
                val usual = Mood.of(moodTrend?.average?.let { kotlin.math.round(it).toInt() })
                InsightTile(usual?.label ?: "\u2013", "Usual mood", Modifier.weight(1f), usual?.color)
            }
            moodTrend?.let { MoodTrendCard(it) }
            MoodMonthCard(moods = moods, onOpenDay = onOpenEntry)
            if (tags.isNotEmpty()) {
                MomentumCard(padding = Spacing.lg) {
                    Text("Written about most", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(Spacing.sm))
                    Text(
                        tags.take(8).joinToString("   ") { "#$it" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightTile(value: String, label: String, modifier: Modifier = Modifier, color: Color? = null) {
    MomentumCard(modifier = modifier, padding = Spacing.md) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color ?: MaterialTheme.colorScheme.onSurface, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}
