package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.ProjectDashboardItem
import com.momentum.app.ui.components.ChipItem
import com.momentum.app.ui.components.ChipRow
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.momentumTopAppBarColors
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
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
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalsScreen(
    onNavigateToGoal: (String) -> Unit = {},
    onNavigateToNewGoal: (String) -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    viewModel: GoalsViewModel = hiltViewModel(),
) {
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
    val tags by viewModel.tags.collectAsState()
    val selectedTagId by viewModel.selectedTagId.collectAsState()
    val quote by viewModel.quote.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var projectToDelete by remember { mutableStateOf<ProjectDashboardItem?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = momentumTopAppBarColors(),
                title = {
                    Text(
                        text = DateUtils.formatDisplay(DateUtils.today()),
                        style = MaterialTheme.typography.headlineSmall,
                    )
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
            ) {
                Icon(FeatherIcon.resolve("plus"), contentDescription = "New Goal")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = {
                viewModel.refreshQuote()
                viewModel.refresh(refreshQuote = false)
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(vertical = Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                // Quote card
                if (quote != null) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.lg),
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
                            onSelect = { viewModel.selectTag(it) },
                            modifier = Modifier.animateItem(),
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
                                text = "Create Your First Goal",
                                onClick = { onNavigateToNewGoal("goal/new") },
                            )
                        }
                    }
                } else {
                    items(projects, key = { it.project.id }) { item ->
                        ProjectCard(
                            item = item,
                            onClick = { onNavigateToGoal(item.project.id) },
                            onMenuAction = { action ->
                                when (action) {
                                    ProjectAction.ARCHIVE -> {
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
                                .animateItem(),
                        )
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    if (showDeleteDialog && projectToDelete != null) {
        MomentumDialog(
            title = "Delete Goal",
            text = "Delete '${projectToDelete!!.project.name}' and all its logs? This can't be undone.",
            confirmText = "Delete",
            dismissText = "Cancel",
            onConfirm = {
                viewModel.deleteProject(projectToDelete!!.project.id)
                showDeleteDialog = false
                projectToDelete = null
            },
            onDismiss = {
                showDeleteDialog = false
                projectToDelete = null
            },
            isDanger = true,
        )
    }
}
