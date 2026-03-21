package com.momentum.app.ui.screens.logs

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.LogEntity
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumMiniCard
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.momentumTopAppBarColors
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.HapticUtils
import com.momentum.app.util.formatNum

/**
 * Full log history screen for a single goal, showing all logs grouped by date
 * with infinite scrolling pagination. Supports editing and deleting individual logs
 * with undo via snackbar.
 *
 * @param onNavigateBack called to return to the previous screen
 */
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

    // Collect snackbar events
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

    // Load more when reaching end
    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= logs.size - 3 && hasMore
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    // Group logs by date — deduplicate by ID to prevent key collision crashes
    val uniqueLogs = logs.distinctBy { it.id }
    val grouped = uniqueLogs.groupBy { it.date }.toSortedMap(compareByDescending { it })

    Scaffold(
        topBar = {
            TopAppBar(
                colors = momentumTopAppBarColors(),
                title = { Text("Log History${p?.let { " — ${it.name}" } ?: ""}") },
                navigationIcon = {
                    MomentumIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onNavigateBack,
                        contentDescription = "Back",
                    )
                },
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
                    icon = FeatherIcon.resolve("book-open"),
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                grouped.forEach { (date, dateLogs) ->
                    item(key = "header_$date") {
                        Text(
                            DateUtils.formatDisplay(date),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
                        )
                    }
                    items(dateLogs, key = { it.id }) { log ->
                        LogRow(
                            log = log,
                            unit = unit,
                            onClick = { editingLog = log },
                            onDelete = { HapticUtils.error(context); viewModel.deleteLog(log) },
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

    // Edit log modal
    EditLogModal(
        log = editingLog,
        unit = unit,
        onDismiss = { editingLog = null },
        onSave = { id, amount, note ->
            HapticUtils.light(context)
            viewModel.editLog(id, amount, note)
            Toast.makeText(context, "Log updated", Toast.LENGTH_SHORT).show()
        },
    )
}

@Composable
private fun LogRow(
    log: LogEntity,
    unit: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MomentumMiniCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${formatNum(log.amount)} $unit",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                if (log.note.isNotBlank()) {
                    Text(
                        log.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            MomentumIconButton(
                icon = FeatherIcon.resolve("trash-2"),
                onClick = onDelete,
                contentDescription = "Delete",
                iconSize = IconSize.sm,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
