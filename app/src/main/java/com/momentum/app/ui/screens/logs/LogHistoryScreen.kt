package com.momentum.app.ui.screens.logs

import java.util.Locale
import java.time.format.TextStyle
import java.time.format.DateTimeFormatter
import java.time.LocalDate
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.components.TagPill
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.ui.components.MomentumSectionHeader
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.ActionSheet
import com.momentum.app.ui.animation.fadingEdges
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import com.momentum.app.util.formatAmount
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.components.MomentumTopBar
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.LogEntity
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.HapticUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogHistoryScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: LogHistoryViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView("LogHistoryScreen") }

    val project by viewModel.project.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val hasMore by viewModel.hasMore.collectAsState()

    var editingLog by remember { mutableStateOf<LogEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvent.collect {
            val result = snackbarHostState.showSnackbar(
                message = "Log deleted",
                actionLabel = "UNDO",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDelete()
            }
        }
    }

    val p = project
    val unit = p?.unit ?: "units"
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= logs.size - 3 && hasMore
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    val uniqueLogs = logs.distinctBy { it.id }
    // Newest day first, under a heading for each month
    val byMonth = uniqueLogs.groupBy { it.date }.toSortedMap(compareByDescending { it }).entries
        .groupBy { it.key.take(7) }
    val accent = parseHexColor(p?.color) ?: MaterialTheme.colorScheme.primary
    var actionsFor by remember { mutableStateOf<LogEntity?>(null) }

    val summary by viewModel.summary.collectAsState()
    val totalEntries = summary.entries
    val totalAmount = summary.total
    val activeDays = summary.days

    Scaffold(
        topBar = {
            MomentumTopBar(
                title = p?.name ?: "Log History",
                onBack = onNavigateBack,
                subtitle = "Log history",
                titleIcon = p?.let { AppIcons.resolve(it.icon) },
                titleIconTint = accent,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (logs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = "No logs yet",
                    subtitle = "Progress you log on this goal will be listed here",
                    icon = AppIcons.resolve("book-open"),
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding).fadingEdges(),
                contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.cardGap),
            ) {
                // What it all adds up to
                item(key = "summary") {
                    MomentumCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            SummaryStat(formatAmount(totalAmount, unit), "Logged", Modifier.weight(1.3f))
                            SummaryStat(totalEntries.toString(), if (totalEntries == 1) "Entry" else "Entries", Modifier.weight(1f))
                            SummaryStat(activeDays.toString(), if (activeDays == 1) "Day" else "Days", Modifier.weight(1f))
                        }
                    }
                }

                byMonth.forEach { (month, days) ->
                    item(key = "month_$month") {
                        val first = LocalDate.parse("$month-01")
                        MomentumSectionHeader(
                            title = first.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + first.year,
                        )
                    }
                    items(days, key = { "day_${it.key}" }) { (date, dateLogs) ->
                        DayLogCard(
                            date = date,
                            logs = dateLogs,
                            unit = unit,
                            accent = accent,
                            onEdit = { editingLog = it },
                            onActions = { HapticUtils.medium(context); Sfx.play(SoundEvent.SHEET_OPEN); actionsFor = it },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                if (hasMore) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(Spacing.lg), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(IconSize.lg))
                        }
                    }
                }
            }
        }
    }

    actionsFor?.let { log ->
        ActionSheet(
            visible = true,
            title = formatAmount(log.amount, unit) + " \u00B7 " + DateUtils.formatDisplay(log.date),
            onDismiss = { actionsFor = null },
            actions = listOf(
                SheetAction("Edit", AppIcons.resolve("edit-3"), color = Hue.Sky) { editingLog = log },
                SheetAction("Delete", AppIcons.resolve("trash-2"), destructive = true) {
                    HapticUtils.error(context); Sfx.play(SoundEvent.DELETED); viewModel.deleteLog(log)
                },
            ),
        )
    }

    EditLogModal(
        log = editingLog,
        unit = unit,
        onDismiss = { editingLog = null },
        onSave = { id, amount, note ->
            HapticUtils.light(context)
            Sfx.play(SoundEvent.CREATED)
            viewModel.editLog(id, amount, note)
            Toast.makeText(context, "Log updated", Toast.LENGTH_SHORT).show()
        },
    )
}

/** One figure in the summary card: the number, and what it counts. */
@Composable
private fun SummaryStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(Ui.field)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = Spacing.sm, vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * One day of logs: the date in a column, then each entry with its amount and note. Tap an
 * entry to edit it; press and hold for edit and delete. A day with several entries shows
 * their total.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DayLogCard(
    date: String,
    logs: List<LogEntity>,
    unit: String,
    accent: Color,
    onEdit: (LogEntity) -> Unit,
    onActions: (LogEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val day = remember(date) { LocalDate.parse(date) }
    MomentumCard(modifier = modifier, padding = 0.dp) {
        Row(
            modifier = Modifier.padding(start = Spacing.lg, end = Spacing.sm, top = Spacing.md, bottom = Spacing.md),
            // The date and the entries share a centre line, so a single short entry sits level
            // with the date instead of floating beside its top half.
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(40.dp)) {
                Text(
                    day.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault())),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                logs.forEach { log ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(Ui.small)
                            .combinedClickable(
                                onClickLabel = "Edit",
                                onLongClickLabel = "More actions",
                                onClick = { Sfx.play(SoundEvent.TAP); onEdit(log) },
                                onLongClick = { onActions(log) },
                            )
                            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                    ) {
                        Text(formatAmount(log.amount, unit), style = MaterialTheme.typography.titleMedium)
                        if (log.note.isNotBlank()) {
                            Text(
                                log.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            if (logs.size > 1) {
                TagPill(
                    text = formatAmount(logs.sumOf { it.amount }, unit),
                    color = accent,
                    modifier = Modifier.padding(end = Spacing.sm),
                )
            }
        }
    }
}
