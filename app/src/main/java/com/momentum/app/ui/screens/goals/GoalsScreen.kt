package com.momentum.app.ui.screens.goals

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.animation.staggeredFadeIn
import com.momentum.app.ui.animation.bounceOnClick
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.ProjectDashboardItem
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.ui.components.ChipItem
import com.momentum.app.ui.components.ChipRow
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.OnboardingTip
import com.momentum.app.ui.components.WeeklyDigestCard
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.momentumTopAppBarColors
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.HapticUtils
import com.momentum.app.util.TimeOfDay
import kotlinx.coroutines.launch

private data class GoalTemplate(
    val label: String,
    val name: String,
    val icon: String,
    val unit: String,
    val target: String,
)

private val goalTemplates = listOf(
    GoalTemplate("\uD83D\uDCDA Read 12 Books", "Read 12 Books", "book", "books", "12"),
    GoalTemplate("\uD83C\uDFC3 Run 100km", "Run 100km", "activity", "km", "100"),
    GoalTemplate("\u270D\uFE0F Write 50 Essays", "Write 50 Essays", "edit-3", "essays", "50"),
    GoalTemplate("\uD83E\uDDD8 Meditate 100 Hours", "Meditate 100 Hours", "sun", "hours", "100"),
)

/**
 * Main dashboard screen displaying all active goals with progress indicators.
 * Shows a daily motivational quote, tag-based filtering, and goal template suggestions
 * when no goals exist. Serves as the app's home screen.
 *
 * @param onNavigateToGoal called with a project ID when a goal card is tapped
 * @param onNavigateToNewGoal called with a route string to open the new-goal screen (may include template prefills)
 * @param onNavigateToSettings called when the settings icon is tapped
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun GoalsScreen(
    onNavigateToGoal: (String) -> Unit = {},
    onNavigateToNewGoal: (String) -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    pendingInsightsGoalId: String? = null,
    onInsightsGoalConsumed: () -> Unit = {},
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current

    // Handle deep-link to Insights for a specific goal
    LaunchedEffect(pendingInsightsGoalId) {
        val goalId = pendingInsightsGoalId ?: return@LaunchedEffect
        viewModel.setInsightsMode(true)
        // Find the matching goal and select it
        val goal = viewModel.projects.value.find { it.project.id == goalId }
        if (goal != null) viewModel.selectInsightGoal(goal)
        onInsightsGoalConsumed()
    }
    LaunchedEffect(Unit) { Analytics.screenView("GoalsScreen") }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.refresh(refreshQuote = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val projects by viewModel.filteredProjects.collectAsState()
    val archivedProjects by viewModel.archivedProjects.collectAsState()
    val tags by viewModel.tags.collectAsState()
    val selectedTagId by viewModel.selectedTagId.collectAsState()
    val quote by viewModel.quote.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val insightsMode by viewModel.insightsMode.collectAsState()
    val productivityScore by viewModel.productivityScore.collectAsState()
    val weeklyTrend by viewModel.weeklyTrend.collectAsState()
    val goalDistribution by viewModel.goalDistribution.collectAsState()
    val dayOfWeek by viewModel.dayOfWeek.collectAsState()
    val topStreaks by viewModel.topStreaks.collectAsState()
    val tipDismissed by viewModel.tipDismissed.collectAsState()
    val weeklyDigest by viewModel.weeklyDigest.collectAsState()
    val showDigest by viewModel.showDigest.collectAsState()
    val smartInsights by viewModel.smartInsights.collectAsState()
    val completionRate by viewModel.completionRate.collectAsState()
    val goalStrength by viewModel.goalStrength.collectAsState()
    val selectedInsightGoal by viewModel.selectedInsightGoal.collectAsState()
    val goalTrendData by viewModel.goalTrendData.collectAsState()
    val goalHeatmapData by viewModel.goalHeatmapData.collectAsState()
    val goalStats by viewModel.goalStats.collectAsState()
    val allProjects by viewModel.projects.collectAsState()

    var showArchived by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var projectToDelete by remember { mutableStateOf<ProjectDashboardItem?>(null) }
    var archivedProjectToDelete by remember { mutableStateOf<ProjectEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = momentumTopAppBarColors(),
                title = {
                    val today = remember {
                        java.time.LocalDate.now().format(
                            java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM", java.util.Locale.getDefault())
                        )
                    }
                    Column {
                        Text(
                            text = today,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
                actions = {
                    MomentumIconButton(
                        icon = FeatherIcon.resolve("settings"),
                        onClick = onNavigateToSettings,
                        contentDescription = "Settings",
                    )
                },
            )
        },
        floatingActionButton = {
                FloatingActionButton(
                    onClick = { onNavigateToNewGoal("goal/new") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.bounceOnClick(),
                ) {
                    Icon(FeatherIcon.resolve("plus"), contentDescription = "New Goal")
                }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .fadingEdges(),
            contentPadding = PaddingValues(top = Spacing.sm, bottom = 72.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
                    // Weekly digest card
                    if (weeklyDigest != null) {
                        item {
                            WeeklyDigestCard(
                                data = weeklyDigest!!,
                                visible = showDigest,
                                onDismiss = { viewModel.dismissDigest() },
                                modifier = Modifier.padding(horizontal = Spacing.lg),
                            )
                        }
                    }

                        // Quote card
                        if (quote != null) {
                            item {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Spacing.lg)
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = {
                                                HapticUtils.light(context)
                                                viewModel.refreshQuote()
                                            },
                                        ),
                                    shape = RoundedCornerShape(Radius.md),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                ) {
                                    Text(
                                        text = "\u201C${quote!!.text}\u201D \u2014 ${quote!!.author}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontStyle = FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
                                    )
                                }
                            }
                        }

                        // Tag filter
                        if (tags.isNotEmpty()) {
                            item {
                                ChipRow(
                                    chips = tags.map { ChipItem(it.id, it.name) },
                                    selectedId = selectedTagId,
                                    onSelect = { HapticUtils.light(context); viewModel.selectTag(it) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }

                        // Onboarding tip
                        if (projects.isNotEmpty()) {
                            item {
                                OnboardingTip(
                                    text = "Tap a goal to log progress and see detailed analytics",
                                    settingsKey = "tip_goals_shown",
                                    dismissed = tipDismissed,
                                    onDismiss = { viewModel.dismissTip() },
                                )
                            }
                        }

                        // Project cards
                        if (projects.isEmpty() && !isLoading) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Spacing.lg),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                                ) {
                                    Icon(
                                        imageVector = FeatherIcon.resolve("target"),
                                        contentDescription = null,
                                        modifier = Modifier.size(IconSize.xxl),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "What do you want to achieve?",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "Track reading, fitness, learning \u2014 anything with measurable progress",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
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
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(Spacing.sm))

                                    MomentumButton(
                                        text = "Create a Goal",
                                        onClick = { onNavigateToNewGoal("goal/new") },
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(projects, key = { _, it -> it.project.id }) { index, item ->
                                ProjectCard(
                                    item = item,
                                    onClick = { onNavigateToGoal(item.project.id) },
                                    onMenuAction = { action ->
                                        when (action) {
                                            ProjectAction.ARCHIVE -> {
                                                HapticUtils.medium(context)
                                                viewModel.archiveProject(item.project.id)
                                                scope.launch {
                                                    val result = snackbarHostState.showSnackbar(
                                                        message = "Goal archived",
                                                        actionLabel = "UNDO",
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
                                        .padding(horizontal = Spacing.lg)
                                        .staggeredFadeIn(index)
                                        .animateItem(),
                                )
                            }
                        }

                        // Archived goals expanded list (inside scroll)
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
                                        .padding(horizontal = Spacing.lg)
                                        .animateItem(),
                                )
                            }
                        }

                        // Single row: Archive completed (left) + Archived count/toggle (right)
                        val completedGoals = projects.filter {
                            val target = it.project.totalTarget ?: 0.0
                            target > 0 && it.totalLogged >= target
                        }
                        if (completedGoals.isNotEmpty() || archivedProjects.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (completedGoals.isNotEmpty()) {
                                        TextButton(onClick = {
                                            completedGoals.forEach { viewModel.archiveProject(it.project.id) }
                                            Toast.makeText(context, "${completedGoals.size} completed ${if (completedGoals.size == 1) "goal" else "goals"} archived", Toast.LENGTH_SHORT).show()
                                        }) {
                                            Text("Archive completed", style = MaterialTheme.typography.labelSmall)
                                        }
                                    } else {
                                        Spacer(Modifier)
                                    }
                                    if (archivedProjects.isNotEmpty()) {
                                        TextButton(onClick = { showArchived = !showArchived }) {
                                            Text(
                                                if (showArchived) "Hide archived (${archivedProjects.size})" else "Archived (${archivedProjects.size})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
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
            title = { Text("Remove '$deleteName'?") },
            text = {
                Text(if (isAlreadyArchived) {
                    "This goal is archived. Delete it permanently along with all logs, tasks, and milestones?"
                } else {
                    "Choose what to do with this goal and its data."
                })
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        HapticUtils.error(context)
                        viewModel.deleteProject(deleteId)
                        Toast.makeText(context, "Goal deleted permanently", Toast.LENGTH_SHORT).show()
                        showDeleteDialog = false
                        projectToDelete = null
                        archivedProjectToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete Everything") }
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
                        }) { Text("Archive Instead") }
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
    val projectColor = try {
        Color(android.graphics.Color.parseColor(project.color))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    MomentumCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = FeatherIcon.resolve(project.icon),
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
                Text("Restore", style = MaterialTheme.typography.labelSmall)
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
