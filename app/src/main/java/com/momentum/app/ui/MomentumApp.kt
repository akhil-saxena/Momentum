package com.momentum.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.momentum.app.ui.screens.calendar.CalendarScreen
import com.momentum.app.ui.screens.goals.AddMilestoneScreen
import com.momentum.app.ui.screens.logs.LogHistoryScreen
import com.momentum.app.ui.screens.settings.SettingsScreen
import com.momentum.app.ui.screens.goals.EditGoalScreen
import com.momentum.app.ui.screens.goals.GoalDetailScreen
import com.momentum.app.ui.screens.goals.GoalsScreen
import com.momentum.app.ui.screens.goals.NewGoalScreen
import com.momentum.app.ui.screens.tasks.TasksScreen
import com.momentum.app.ui.theme.FeatherIcon
import kotlinx.coroutines.launch

enum class Tab(val route: String, val label: String, val iconName: String) {
    Goals("goals", "Goals", "target"),
    Tasks("tasks", "Tasks", "check-circle"),
    Calendar("calendar", "Calendar", "calendar"),
}

@Composable
fun MomentumApp() {
    val navController = rememberNavController()
    val pagerState = rememberPagerState(pageCount = { Tab.entries.size })
    val coroutineScope = rememberCoroutineScope()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute == "home" || currentRoute == null

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    Tab.entries.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = pagerState.currentPage == index,
                            onClick = {
                                coroutineScope.launch { pagerState.animateScrollToPage(index) }
                            },
                            icon = { Icon(FeatherIcon.resolve(tab.iconName), contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(navController = navController, startDestination = "home") {
            composable("home") {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) { page ->
                    when (Tab.entries[page]) {
                        Tab.Goals -> GoalsScreen(
                            onNavigateToGoal = { id -> navController.navigate("goal/$id") },
                            onNavigateToNewGoal = { navController.navigate("goal/new") },
                            onNavigateToSettings = { navController.navigate("settings") },
                        )
                        Tab.Tasks -> TasksScreen(
                            onNavigateToSettings = { navController.navigate("settings") },
                        )
                        Tab.Calendar -> CalendarScreen(
                            onNavigateToSettings = { navController.navigate("settings") },
                        )
                    }
                }
            }
            composable("goal/{id}") {
                GoalDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToEdit = { id -> navController.navigate("goal/edit/$id") },
                )
            }
            composable("goal/new") {
                NewGoalScreen(onNavigateBack = { navController.popBackStack() })
            }
            composable("goal/edit/{id}") {
                EditGoalScreen(onNavigateBack = { navController.popBackStack() })
            }
            composable("milestone/add/{projectId}") { entry ->
                val projectId = entry.arguments?.getString("projectId") ?: ""
                AddMilestoneScreen(
                    projectId = projectId,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable("logs/{projectId}") {
                LogHistoryScreen(onNavigateBack = { navController.popBackStack() })
            }
            composable("settings") {
                SettingsScreen(onNavigateBack = { navController.popBackStack() })
            }
        }
    }
}
