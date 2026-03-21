package com.momentum.app.ui.screens.logs

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.momentum.app.ui.components.MomentumDivider
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.momentumTopAppBarColors
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.HapticUtils
import com.momentum.app.util.formatNum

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
    val grouped = uniqueLogs.groupBy { it.date }.toSortedMap(compareByDescending { it })

    // Summary stats
    val totalEntries = uniqueLogs.size
    val totalAmount = uniqueLogs.sumOf { it.amount }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = momentumTopAppBarColors(),
                title = {
                    Column {
                        Text(p?.name ?: "Log History", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (totalEntries > 0) {
                            Text(
                                "$totalEntries ${if (totalEntries == 1) "entry" else "entries"} · ${formatNum(totalAmount)} $unit total",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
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
                contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
            ) {
                grouped.forEach { (date, dateLogs) ->
                    // Date header — clean, subtle
                    item(key = "header_$date") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = Spacing.md, bottom = Spacing.xs),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                DateUtils.formatDisplay(date),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            // Day total
                            val dayTotal = dateLogs.sumOf { it.amount }
                            Text(
                                "${formatNum(dayTotal)} $unit",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    // Grouped card for the day's logs
                    item(key = "card_$date") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.md),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                        ) {
                            dateLogs.forEachIndexed { index, log ->
                                LogRow(
                                    log = log,
                                    unit = unit,
                                    onClick = { editingLog = log },
                                    onDelete = { HapticUtils.error(context); viewModel.deleteLog(log) },
                                )
                                if (index < dateLogs.lastIndex) {
                                    MomentumDivider(
                                        withPadding = false,
                                        modifier = Modifier.padding(horizontal = Spacing.md),
                                    )
                                }
                            }
                        }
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
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Amount — bold, prominent
        Text(
            "${formatNum(log.amount)} $unit",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(100.dp),
        )

        // Note — fills remaining space
        if (log.note.isNotBlank()) {
            Text(
                log.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }

        // Delete button — subtle
        MomentumIconButton(
            icon = FeatherIcon.resolve("trash-2"),
            onClick = onDelete,
            contentDescription = "Delete",
            iconSize = IconSize.sm,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
        )
    }
}
