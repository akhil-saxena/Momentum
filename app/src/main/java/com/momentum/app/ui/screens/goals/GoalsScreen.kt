package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.ui.components.ChipItem
import com.momentum.app.ui.components.ChipRow
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    onNavigateToGoal: (String) -> Unit = {},
    onNavigateToNewGoal: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val projects by viewModel.filteredProjects.collectAsState()
    val tags by viewModel.tags.collectAsState()
    val selectedTagId by viewModel.selectedTagId.collectAsState()
    val quote by viewModel.quote.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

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
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToNewGoal,
                containerColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Goal")
            }
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Quote
                item {
                    quote?.let { q ->
                        Text(
                            text = "\u201C${q.text}\u201D — ${q.author}",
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
                        EmptyState(
                            title = "No goals yet",
                            subtitle = "Create your first goal to start tracking progress",
                            ctaText = "Create Goal",
                            onCta = onNavigateToNewGoal,
                        )
                    }
                } else {
                    items(projects, key = { it.project.id }) { item ->
                        ProjectCard(
                            item = item,
                            onClick = { onNavigateToGoal(item.project.id) },
                            onMenuAction = { action ->
                                when (action) {
                                    ProjectAction.ARCHIVE -> viewModel.archiveProject(item.project.id)
                                    ProjectAction.DELETE -> viewModel.deleteProject(item.project.id)
                                    ProjectAction.DUPLICATE -> viewModel.duplicateProject(item.project.id)
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }
}
