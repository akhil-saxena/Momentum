package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.background
import com.momentum.app.ui.components.MomentumCircleButton
import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.theme.parseHexColor
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import com.momentum.app.ui.components.rememberReorderState
import com.momentum.app.ui.components.reorderable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import com.momentum.app.ui.theme.LocalWindowLayout
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import com.momentum.app.ui.components.ARCHIVED_BELOW
import com.momentum.app.ui.components.ArchiveBar
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.Hue
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.animation.staggeredFadeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.ProjectDashboardItem
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.ui.components.ChipItem
import com.momentum.app.ui.components.ChipRow
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumLargeTopBar
import com.momentum.app.ui.components.OnboardingTip
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.Haptics
import kotlinx.coroutines.launch

private data class GoalTemplate(
    val label: String,
    val name: String,
    val icon: String,
    val unit: String,
    val target: String,
)

private val goalTemplates = listOf(
    GoalTemplate("Read 12 books", "Read 12 books", "book", "books", "12"),
    GoalTemplate("Run 100 km", "Run 100 km", "activity", "km", "100"),
    GoalTemplate("Write 50 essays", "Write 50 essays", "edit-3", "essays", "50"),
    GoalTemplate("Meditate 100 hours", "Meditate 100 hours", "sun", "hours", "100"),
)

/**
 * Main dashboard screen displaying all active goals with progress indicators.
 * Shows a daily motivational quote, tag-based filtering, and goal template suggestions
 * when no goals exist. Serves as the app's home screen.
 *
 * @param onNavigateToGoal called with a project ID when a goal card is tapped
 * @param onNavigateToNewGoal called with a route string to open the new-goal screen (may include template prefills)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun GoalsScreen(
    onNavigateToGoal: (String) -> Unit = {},
    onNavigateToNewGoal: (String) -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) { Analytics.screenView("GoalsScreen") }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val projects by viewModel.filteredProjects.collectAsState()
    val archivedProjects by viewModel.archivedProjects.collectAsState()
    val tags by viewModel.tags.collectAsState()
    val firstTagNames by viewModel.firstTagNames.collectAsState()
    val selectedTagId by viewModel.selectedTagId.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val tipDismissed by viewModel.tipDismissed.collectAsState()
    val allProjects by viewModel.projects.collectAsState()

    var showArchived by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var projectToDelete by remember { mutableStateOf<ProjectDashboardItem?>(null) }
    var archivedProjectToDelete by remember { mutableStateOf<ProjectEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        // The app shell insets for the nav bar and each header insets for the status bar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                MomentumLargeTopBar(
                    title = "Goals",
                    // The classic look says something more useful in a line of its own, below.
                    subtitle = if (AppLook.classic && allProjects.isNotEmpty()) null else when (allProjects.size) {
                        0 -> "Nothing in progress"
                        1 -> "1 goal in progress"
                        else -> "${allProjects.size} goals in progress"
                    },
                    actions = {
                        // As in the first version, the gear sits at the top of the page.
                        if (AppLook.classic) MomentumCircleButton(
                            icon = AppIcons.resolve("settings"),
                            onClick = onNavigateToSettings,
                            contentDescription = "Settings",
                        )
                    },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val gridState = rememberLazyStaggeredGridState()
        val goalIds = remember(projects) { projects.map { it.project.id }.toSet() }
        var menuFor by remember { mutableStateOf<String?>(null) }
        // Hold a goal and drag it to rearrange the list; a hold let go in place opens its menu.
        val reorder = rememberReorderState(
            grid = gridState,
            canDrag = { it in goalIds },
            onMove = { from, to -> Haptics.tick(); viewModel.moveGoal(from as String, to as String) },
            onDrop = { viewModel.saveOrder() },
            onHold = { id -> menuFor = id as String },
        )
        LazyVerticalStaggeredGrid(
            state = gridState,
            // One column on a phone, two on a tablet or an opened foldable.
            columns = StaggeredGridCells.Fixed(LocalWindowLayout.current.columns),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .fadingEdges(gridState)
                .reorderable(reorder),
            contentPadding = PaddingValues(top = Spacing.sm, bottom = Ui.listBottom),
            verticalItemSpacing = if (AppLook.classic) 10.dp else Spacing.md,
            // Cards pad themselves at the screen edge, so pull the two columns back together.
            horizontalArrangement = Arrangement.spacedBy(Spacing.md - Spacing.screen * 2),
        ) {
                        val line = if (AppLook.classic) goalsLine(allProjects) else null
                        if (line != null) {
                            item(key = "line", span = StaggeredGridItemSpan.FullLine) {
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(horizontal = Spacing.screen)
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, Ui.field)
                                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                                )
                            }
                        }

                        // Tag filter
                        if (tags.isNotEmpty()) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                ChipRow(
                                    chips = tags.map { ChipItem(it.id, it.name) },
                                    selectedId = selectedTagId,
                                    onSelect = { viewModel.selectTag(it) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }

                        // Onboarding tip
                        if (projects.isNotEmpty()) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                OnboardingTip(
                                    text = "Tap a goal to open it. Press and hold to archive or delete.",
                                    settingsKey = "tip_goals_shown",
                                    dismissed = tipDismissed,
                                    onDismiss = { viewModel.dismissTip() },
                                )
                            }
                        }

                        // Project cards
                        if (projects.isEmpty() && !isLoading) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                // Same empty state as the other tabs, plus a few starting points.
                                Column(
                                    modifier = Modifier
                                        .height((LocalConfiguration.current.screenHeightDp * 0.6f).dp)
                                        .fillMaxWidth()
                                        .padding(horizontal = Spacing.screen),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    val allArchived = allProjects.isEmpty() && archivedProjects.isNotEmpty()
                                    EmptyState(
                                        title = if (allArchived) "All goals are archived" else "No goals yet",
                                        subtitle = if (allArchived) ARCHIVED_BELOW else "Reading, running, saving: anything you can count",
                                        ctaText = "Create goal",
                                        onCta = { onNavigateToNewGoal("goal/new") },
                                        icon = AppIcons.resolve(if (allArchived) "archive" else "target"),
                                    )
                                    Spacer(modifier = Modifier.height(Spacing.md))
                                    Text(
                                        text = "Or start from an idea",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(Spacing.md))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
                                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        goalTemplates.forEach { template ->
                                            MomentumChip(
                                                selected = false,
                                                onClick = {
                                                    val route = "goal/new?name=${template.name}&icon=${template.icon}&unit=${template.unit}&target=${template.target}"
                                                    onNavigateToNewGoal(route)
                                                },
                                                label = template.label,
                                                leadingIcon = AppIcons.resolve(template.icon),
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(projects, key = { _, it -> it.project.id }) { index, item ->
                                ProjectCard(
                                    item = item,
                                    onClick = { onNavigateToGoal(item.project.id) },
                                    tagName = firstTagNames[item.project.id],
                                    menuOnHold = false,
                                    showMenu = menuFor == item.project.id,
                                    onMenuShown = { menuFor = null },
                                    onMenuAction = { action ->
                                        when (action) {
                                            ProjectAction.ARCHIVE -> {
                                                Haptics.done()
                                                viewModel.archiveProject(item.project.id)
                                                scope.launch {
                                                    val result = snackbarHostState.showSnackbar(
                                                        message = "Goal archived",
                                                        actionLabel = "Undo",
                                                        duration = SnackbarDuration.Short,
                                                    )
                                                    if (result == SnackbarResult.ActionPerformed) {
                                                        viewModel.unarchiveProject(item.project.id)
                                                    }
                                                }
                                            }
                                            ProjectAction.DELETE -> {
                                                projectToDelete = item
                                                showDeleteDialog = true
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .then(
                                            if (reorder.draggingKey == item.project.id) {
                                                Modifier.zIndex(1f).graphicsLayer {
                                                    translationX = reorder.translation.x
                                                    translationY = reorder.translation.y
                                                    scaleX = 1.02f
                                                    scaleY = 1.02f
                                                }
                                            } else {
                                                Modifier.animateItem()
                                            },
                                        )
                                        .padding(horizontal = Spacing.screen)
                                        .staggeredFadeIn(index),
                                )
                            }
                        }

                        // Foot of the list: one bar to open the archived goals, with the action that
                        // archives finished ones at its end. The archived goals follow it.
                        val completedGoals = projects.filter {
                            val target = it.project.totalTarget ?: 0.0
                            target > 0 && it.totalLogged >= target
                        }
                        if (completedGoals.isNotEmpty() || archivedProjects.isNotEmpty()) {
                            // Keyed and animated like the cards, so it moves down or up with them instead of
                            // jumping to its new place while they are still on the way.
                            item(key = "archive_bar", span = StaggeredGridItemSpan.FullLine) {
                                ArchiveBar(
                                    archivedCount = archivedProjects.size,
                                    expanded = showArchived,
                                    onToggle = { showArchived = !showArchived },
                                    modifier = Modifier.animateItem().padding(horizontal = Spacing.screen, vertical = Spacing.xs),
                                    onArchiveCompleted = if (completedGoals.isNotEmpty()) {
                                        {
                                            completedGoals.forEach { viewModel.archiveProject(it.project.id) }
                                            Toast.makeText(context, "${completedGoals.size} finished ${if (completedGoals.size == 1) "goal" else "goals"} archived", Toast.LENGTH_SHORT).show()
                                        }
                                    } else null,
                                )
                            }
                        }

                        // Archived goals, shown under the bar once it is opened
                        if (showArchived && archivedProjects.isNotEmpty()) {
                            items(archivedProjects, key = { "archived_${it.id}" }) { project ->
                                ArchivedGoalCard(
                                    project = project,
                                    onRestore = { viewModel.unarchiveProject(project.id) },
                                    onDelete = {
                                        archivedProjectToDelete = project
                                        showDeleteDialog = true
                                    },
                                    modifier = Modifier
                                        .padding(horizontal = Spacing.screen)
                                        .animateItem(),
                                )
                            }
                        }
                    }
        }

    // Delete confirmation dialog — offers archive or full delete
    if (showDeleteDialog && (projectToDelete != null || archivedProjectToDelete != null)) {
        val deleteName = projectToDelete?.project?.name ?: archivedProjectToDelete?.name ?: ""
        val deleteId = projectToDelete?.project?.id ?: archivedProjectToDelete?.id ?: ""
        val isAlreadyArchived = archivedProjectToDelete != null
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                projectToDelete = null
                archivedProjectToDelete = null
            },
            title = { Text("Delete \u201C$deleteName\u201D?") },
            text = {
                Text(if (isAlreadyArchived) {
                    "This goal is archived. Delete it along with all its logs, tasks and milestones?"
                } else {
                    "Deleting removes its logs, tasks and milestones too. Archiving puts it away and keeps them."
                })
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        Haptics.warn(); Sfx.play(SoundEvent.DELETED)
                        // The undo bar says "Goal deleted" and offers to put it back.
                        viewModel.deleteProject(deleteId)
                        showDeleteDialog = false
                        projectToDelete = null
                        archivedProjectToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showDeleteDialog = false
                        projectToDelete = null
                        archivedProjectToDelete = null
                    }) { Text("Cancel") }
                    if (!isAlreadyArchived) {
                        TextButton(onClick = {
                            viewModel.archiveProject(deleteId)
                            Toast.makeText(context, "Goal archived", Toast.LENGTH_SHORT).show()
                            showDeleteDialog = false
                            projectToDelete = null
                            archivedProjectToDelete = null
                        }) { Text("Archive instead") }
                    }
                }
            },
        )
    }

}

@Composable
private fun ArchivedGoalCard(
    project: ProjectEntity,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val projectColor = parseHexColor(project.color) ?: MaterialTheme.colorScheme.primary

    MomentumCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = AppIcons.resolve(project.icon),
                contentDescription = null,
                tint = projectColor.copy(alpha = 0.5f),
                modifier = Modifier.size(IconSize.md),
            )
            Spacer(Modifier.width(Spacing.sm))
            Text(
                text = project.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(Spacing.sm))
        Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TextButton(onClick = onRestore) {
                Text("Bring back", style = MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick = onDelete) {
                Text(
                    "Delete",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
