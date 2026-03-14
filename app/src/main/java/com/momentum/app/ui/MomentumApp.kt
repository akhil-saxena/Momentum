package com.momentum.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FlagCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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

enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Goals("goals", "Goals", Icons.Outlined.FlagCircle),
    Tasks("tasks", "Tasks", Icons.Outlined.CheckCircle),
    Calendar("calendar", "Calendar", Icons.Outlined.CalendarMonth),
}

@Composable
fun MomentumApp() {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        }
    ) { padding ->
        NavHost(navController, startDestination = Tab.Goals.route, Modifier.padding(padding)) {
            composable(Tab.Goals.route) {
                GoalsScreen(
                    onNavigateToGoal = { id ->
                        navController.navigate("goal/$id")
                    },
                    onNavigateToNewGoal = {
                        navController.navigate("goal/new")
                    },
                    onNavigateToSettings = {
                        navController.navigate("settings")
                    },
                )
            }
            composable(Tab.Tasks.route) { TasksScreen() }
            composable(Tab.Calendar.route) { CalendarScreen() }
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
