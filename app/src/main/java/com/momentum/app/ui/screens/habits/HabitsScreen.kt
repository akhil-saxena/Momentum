package com.momentum.app.ui.screens.habits

import com.momentum.app.ui.theme.Ui
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalDensity
import com.momentum.app.ui.components.rememberReorderState
import com.momentum.app.ui.components.reorderable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import com.momentum.app.ui.theme.LocalWindowLayout
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.momentum.app.data.model.HabitEntity
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.components.ActionSheet
import com.momentum.app.ui.components.ARCHIVED_BELOW
import com.momentum.app.ui.components.ArchiveBar
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.IconBadge
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumLargeTopBar
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.util.Analytics
import com.momentum.app.util.Haptics
import kotlinx.coroutines.launch

/** A starting point offered when there are no habits yet. */
private data class HabitIdea(val name: String, val icon: String)

private val habitIdeas = listOf(
    HabitIdea("Morning walk", "activity"),
    HabitIdea("Read 20 minutes", "book"),
    HabitIdea("Meditate", "heart"),
    HabitIdea("Stretch", "zap"),
)

/**
 * The Habits side of the Goals tab: every active habit with today's check, its streak and the
 * past week, plus archived habits behind a toggle.
 *
 * @param onOpenHabit Called with a habit id to open its detail screen.
 * @param onNewHabit Called with a route for the new-habit screen (may carry a prefilled idea).
 * @param onEditHabit Called with a habit id to edit it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitsScreen(
    onOpenHabit: (String) -> Unit,
    onNewHabit: (String) -> Unit,
    onEditHabit: (String) -> Unit,
    viewModel: HabitsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView("HabitsScreen") }
    LifecycleResumeEffect(Unit) {
        viewModel.refreshDay()
        onPauseOrDispose {}
    }

    val state by viewModel.state.collectAsState()
    val items = state.items
    var showArchived by rememberSaveable { mutableStateOf(false) }
    var actionsFor by remember { mutableStateOf<HabitEntity?>(null) }
    var deleting by remember { mutableStateOf<HabitEntity?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                MomentumLargeTopBar(
                    title = "Habits",
                    subtitle = when {
                        items == null -> " "
                        items.isEmpty() && state.archived.isNotEmpty() -> "${state.archived.size} archived"
                        items.isEmpty() -> "Nothing to keep up yet"
                        else -> {
                            val due = items.filter { it.scheduled }
                            if (due.isEmpty()) "Nothing scheduled today"
                            else "${due.count { it.done }} of ${due.size} done today"
                        }
                    },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val gridState = rememberLazyStaggeredGridState()
        val habitIds = remember(items) { items.orEmpty().map { it.habit.id }.toSet() }
        val checkWidth = with(LocalDensity.current) { 88.dp.toPx() }
        // Hold a habit and drag it to rearrange the list; a hold let go in place opens its
        // menu. The check at the right keeps its own hold, for its logging shortcuts.
        val reorder = rememberReorderState(
            grid = gridState,
            canDrag = { it in habitIds },
            canStartAt = { x, width -> x < width - checkWidth },
            onMove = { from, to -> Haptics.tick(); viewModel.moveHabit(from as String, to as String) },
            onDrop = { viewModel.saveOrder() },
            onHold = { id -> actionsFor = items.orEmpty().firstOrNull { it.habit.id == id }?.habit },
        )
        LazyVerticalStaggeredGrid(
            state = gridState,
            // One column on a phone, two on a tablet or an opened foldable.
            columns = StaggeredGridCells.Fixed(LocalWindowLayout.current.columns),
            modifier = Modifier.fillMaxSize().padding(padding).fadingEdges(gridState).reorderable(reorder),
            contentPadding = PaddingValues(top = Spacing.sm, bottom = Ui.listBottom),
            verticalItemSpacing = Spacing.cardGap,
            // Cards pad themselves at the screen edge, so pull the two columns back together.
            horizontalArrangement = Arrangement.spacedBy(Spacing.md - Spacing.screen * 2),
        ) {
            if (items != null && items.isEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    Column(
                        modifier = Modifier
                            .height((LocalConfiguration.current.screenHeightDp * 0.6f).dp)
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.screen),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val allArchived = state.archived.isNotEmpty()
                        EmptyState(
                            title = if (allArchived) "All habits are archived" else "No habits yet",
                            subtitle = if (allArchived) ARCHIVED_BELOW else "Small things you want to do most days",
                            ctaText = "Create habit",
                            onCta = { onNewHabit("habit/new") },
                            icon = AppIcons.resolve(if (allArchived) "archive" else "repeat"),
                        )
                        Spacer(Modifier.height(Spacing.md))
                        Text(
                            text = "Or start from an idea",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(Spacing.md))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            habitIdeas.forEach { idea ->
                                MomentumChip(
                                    selected = false,
                                    onClick = { onNewHabit("habit/new?name=${idea.name}&icon=${idea.icon}") },
                                    label = idea.name,
                                    leadingIcon = AppIcons.resolve(idea.icon),
                                )
                            }
                        }
                    }
                }
            }

            items(items.orEmpty(), key = { it.habit.id }) { item ->
                HabitCard(
                    item = item,
                    onStep = { viewModel.step(item.habit) },
                    onSetCount = { viewModel.setCount(item.habit, it) },
                    onClick = { onOpenHabit(item.habit.id) },
                    // The menu opens when the hold ends without a drag; see the reorder state.
                    onLongClick = { Haptics.pickup() },
                    modifier = Modifier
                        .then(
                            if (reorder.draggingKey == item.habit.id) {
                                Modifier.zIndex(1f).graphicsLayer {
                                    translationX = reorder.translation.x
                                    translationY = reorder.translation.y
                                    scaleX = 1.03f
                                    scaleY = 1.03f
                                }
                            } else {
                                Modifier.animateItem()
                            },
                        )
                        .padding(horizontal = Spacing.screen),
                )
            }

            if (state.archived.isNotEmpty()) {
                // Keyed and animated like the cards, so it moves down or up with them instead of
                // jumping to its new place while they are still on the way.
                item(key = "archive_bar", span = StaggeredGridItemSpan.FullLine) {
                    ArchiveBar(
                        archivedCount = state.archived.size,
                        expanded = showArchived,
                        onToggle = { showArchived = !showArchived },
                        modifier = Modifier.animateItem().padding(horizontal = Spacing.screen, vertical = Spacing.xs),
                    )
                }
                if (showArchived) {
                    items(state.archived, key = { "archived_${it.id}" }) { habit ->
                        ArchivedHabitCard(
                            habit = habit,
                            onRestore = { viewModel.unarchive(habit.id) },
                            onDelete = { deleting = habit },
                            modifier = Modifier.padding(horizontal = Spacing.screen).animateItem(),
                        )
                    }
                }
            }
        }
    }

    actionsFor?.let { habit ->
        ActionSheet(
            visible = true,
            title = habit.name,
            onDismiss = { actionsFor = null },
            actions = listOf(
                SheetAction("Edit", AppIcons.resolve("edit-3"), color = Hue.Sky) { onEditHabit(habit.id) },
                SheetAction("Archive", AppIcons.resolve("archive"), color = Hue.Sun) {
                    Sfx.play(SoundEvent.ARCHIVED)
                    viewModel.archive(habit.id)
                    scope.launch {
                        val result = snackbar.showSnackbar("Habit archived", actionLabel = "Undo", duration = SnackbarDuration.Short)
                        if (result == SnackbarResult.ActionPerformed) viewModel.unarchive(habit.id)
                    }
                },
                SheetAction("Delete", AppIcons.resolve("trash-2"), destructive = true) { deleting = habit },
            ),
        )
    }

    deleting?.let { habit ->
        MomentumDialog(
            title = "Delete \u201C${habit.name}\u201D?",
            text = "The habit and its whole history will be removed.",
            confirmText = "Delete",
            dismissText = "Cancel",
            onConfirm = {
                Haptics.warn(); Sfx.play(SoundEvent.DELETED)
                viewModel.delete(habit.id)
                deleting = null
            },
            onDismiss = { deleting = null },
            isDanger = true,
        )
    }
}

@Composable
private fun ArchivedHabitCard(
    habit: HabitEntity,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MomentumCard(modifier = modifier, padding = Spacing.lg) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = AppIcons.resolve(habit.icon),
                color = (parseHexColor(habit.color) ?: Hue.Habits).copy(alpha = 0.5f),
            )
            Spacer(Modifier.width(Spacing.md))
            Text(
                text = habit.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRestore) { Text("Bring back", style = MaterialTheme.typography.labelLarge) }
            TextButton(onClick = onDelete) {
                Text("Delete", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
