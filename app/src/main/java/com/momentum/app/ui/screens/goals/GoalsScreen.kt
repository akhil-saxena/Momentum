package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.ProjectDashboardItem
import com.momentum.app.ui.components.ChipItem
import com.momentum.app.ui.components.ChipRow
import com.momentum.app.ui.theme.FeatherIcon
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalsScreen(
    onNavigateToGoal: (String) -> Unit = {},
    onNavigateToNewGoal: (String) -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    viewModel: GoalsViewModel = hiltViewModel(),
) {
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
                title = {
                    Text(
                        text = DateUtils.formatDisplay(DateUtils.today()),
                        style = MaterialTheme.typography.headlineLarge,
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(FeatherIcon.resolve("settings"), contentDescription = "Settings")
                    }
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
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Quote
                item {
                    quote?.let { q ->
                        Text(
                            text = "\u201C${q.text}\u201D \u2014 ${q.author}",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                // Tag filter
                if (tags.isNotEmpty()) {
                    item {
                        ChipRow(
                            chips = tags.map { ChipItem(it.id, it.name) },
                            selectedId = selectedTagId,
                            onSelect = { viewModel.selectTag(it) },
                        )
                    }
                }

                // Project cards
                if (projects.isEmpty() && !isLoading) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = FeatherIcon.resolve("target"),
                                contentDescription = null,
                                modifier = Modifier.size(32.dp),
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

                            Spacer(modifier = Modifier.height(12.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                goalTemplates.forEach { template ->
                                    SuggestionChip(
                                        onClick = {
                                            val route = "goal/new?name=${template.name}&icon=${template.icon}&unit=${template.unit}&target=${template.target}"
                                            onNavigateToNewGoal(route)
                                        },
                                        label = { Text(template.label) },
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = { onNavigateToNewGoal("goal/new") },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                            ) {
                                Text("Create Your First Goal", fontWeight = FontWeight.SemiBold)
                            }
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
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    if (showDeleteDialog && projectToDelete != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                projectToDelete = null
            },
            title = { Text("Delete Goal") },
            text = { Text("Delete '${projectToDelete!!.project.name}' and all its logs? This can't be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteProject(projectToDelete!!.project.id)
                        showDeleteDialog = false
                        projectToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    projectToDelete = null
                }) { Text("Cancel") }
            },
        )
    }
}
