package com.momentum.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.momentum.app.ui.theme.Elevation
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.momentum.app.ui.screens.calendar.CalendarScreen
import com.momentum.app.ui.screens.goals.AddMilestoneScreen
import com.momentum.app.ui.screens.logs.LogHistoryScreen
import com.momentum.app.ui.screens.settings.PrivacyScreen
import com.momentum.app.ui.screens.settings.SettingsScreen
import com.momentum.app.ui.screens.settings.TermsScreen
import com.momentum.app.ui.screens.goals.EditGoalScreen
import com.momentum.app.ui.screens.goals.GoalDetailScreen
import com.momentum.app.ui.screens.goals.GoalsScreen
import com.momentum.app.ui.screens.goals.NewGoalScreen
import com.momentum.app.ui.screens.onboarding.OnboardingScreen
import com.momentum.app.ui.screens.tasks.TasksScreen
import com.momentum.app.ui.animation.ScreenTransitions
import com.momentum.app.ui.theme.FeatherIcon
import kotlinx.coroutines.launch

/** Bottom navigation tabs for the main screen, each mapped to a Feather icon. */
enum class Tab(val route: String, val label: String, val iconName: String) {
    Goals("goals", "Goals", "target"),
    Tasks("tasks", "Tasks", "check-circle"),
    Calendar("calendar", "Calendar", "calendar"),
}

/**
 * Root composable hosting the app's navigation graph and bottom navigation bar.
 *
 * The three main tabs (Goals, Tasks, Calendar) are displayed in a [HorizontalPager]
 * for swipeable navigation, while detail screens (goal detail, edit, milestones,
 * log history, settings) are pushed onto the nav stack as separate destinations.
 *
 * @param deepLinkGoalId Optional goal ID from the widget deep link; navigates directly
 *   to the goal detail screen when provided.
 */
@Composable
fun MomentumApp(
    deepLinkGoalId: String? = null,
    initialTab: Int? = null,
    openNewTask: Boolean = false,
    showOnboarding: Boolean = false,
    onOnboardingComplete: () -> Unit = {},
) {
    val navController = rememberNavController()
    val pagerState = rememberPagerState(pageCount = { Tab.entries.size })
    val coroutineScope = rememberCoroutineScope()
    var pendingNewTask by remember { mutableStateOf(openNewTask) }
    var pendingInsightsGoalId by remember { mutableStateOf<String?>(null) }
    var pendingTasksGoalId by remember { mutableStateOf<String?>(null) }
    var pendingTasksDateFilter by remember { mutableStateOf<String?>(null) }
    var activeTaskCount by remember { mutableIntStateOf(0) }

    // Handle deep link from widget
    LaunchedEffect(deepLinkGoalId) {
        if (!deepLinkGoalId.isNullOrEmpty()) {
            navController.navigate("goal/$deepLinkGoalId")
        }
    }

    // Handle initial tab from widget
    LaunchedEffect(initialTab) {
        if (initialTab != null && initialTab in Tab.entries.indices) {
            pagerState.scrollToPage(initialTab)
        }
    }

    val startDestination = if (showOnboarding) "onboarding" else "home"

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute == "home" || currentRoute == null

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                Surface(shadowElevation = Elevation.sheet, tonalElevation = Elevation.none) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                    ) {
                        Tab.entries.forEachIndexed { index, tab ->
                            NavigationBarItem(
                                selected = pagerState.currentPage == index,
                                onClick = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(index) }
                                },
                                icon = {
                                    Icon(FeatherIcon.resolve(tab.iconName), contentDescription = tab.label)
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        NavHost(navController = navController, startDestination = startDestination) {
            composable("onboarding") {
                OnboardingScreen(
                    onComplete = {
                        onOnboardingComplete()
                        navController.navigate("home") {
                            popUpTo("onboarding") { inclusive = true }
                        }
                    },
                )
            }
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
                            onNavigateToNewGoal = { route -> navController.navigate(route) },
                            onNavigateToSettings = { navController.navigate("settings") },
                            pendingInsightsGoalId = pendingInsightsGoalId,
                            onInsightsGoalConsumed = { pendingInsightsGoalId = null },
                        )
                        Tab.Tasks -> TasksScreen(
                            onNavigateToSettings = { navController.navigate("settings") },
                            openNewTask = pendingNewTask,
                            onNewTaskConsumed = { pendingNewTask = false },
                            pendingGoalFilter = pendingTasksGoalId,
                            onGoalFilterConsumed = { pendingTasksGoalId = null },
                            pendingDateFilter = pendingTasksDateFilter,
                            onDateFilterConsumed = { pendingTasksDateFilter = null },
                            onActiveTaskCountChanged = { activeTaskCount = it },
                        )
                        Tab.Calendar -> CalendarScreen(
                            onNavigateToSettings = { navController.navigate("settings") },
                            onNavigateToLogHistory = { projectId -> navController.navigate("logs/$projectId") },
                            onNavigateToTasksForDate = { date ->
                                pendingTasksDateFilter = date
                                coroutineScope.launch { pagerState.animateScrollToPage(Tab.Tasks.ordinal) }
                            },
                        )
                    }
                }
            }
            composable(
                route = "goal/{id}",
                enterTransition = { ScreenTransitions.goalDetailEnter },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.goalDetailExit },
            ) {
                GoalDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToEdit = { id -> navController.navigate("goal/edit/$id") },
                    onNavigateToLogs = { id -> navController.navigate("logs/$id") },
                    onNavigateToTasks = {
                        pendingNewTask = true
                        navController.popBackStack("home", inclusive = false)
                        coroutineScope.launch { pagerState.animateScrollToPage(1) }
                    },
                    onNavigateToInsights = { goalId ->
                        pendingInsightsGoalId = goalId
                        navController.popBackStack("home", inclusive = false)
                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                    },
                    onNavigateToTasksFiltered = { goalId ->
                        pendingTasksGoalId = goalId
                        navController.popBackStack("home", inclusive = false)
                        coroutineScope.launch { pagerState.animateScrollToPage(1) }
                    },
                    onNavigateToAddMilestone = { id, unit -> navController.navigate("milestone/add/$id/$unit") },
                )
            }
            composable(
                route = "goal/new?name={name}&icon={icon}&unit={unit}&target={target}",
                enterTransition = { ScreenTransitions.goalDetailEnter },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.goalDetailExit },
                arguments = listOf(
                    navArgument("name") { type = NavType.StringType; defaultValue = "" },
                    navArgument("icon") { type = NavType.StringType; defaultValue = "" },
                    navArgument("unit") { type = NavType.StringType; defaultValue = "" },
                    navArgument("target") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { entry ->
                NewGoalScreen(
                    onNavigateBack = { navController.popBackStack() },
                    prefillName = entry.arguments?.getString("name") ?: "",
                    prefillIcon = entry.arguments?.getString("icon") ?: "",
                    prefillUnit = entry.arguments?.getString("unit") ?: "",
                    prefillTarget = entry.arguments?.getString("target") ?: "",
                )
            }
            composable(
                route = "goal/edit/{id}",
                enterTransition = { ScreenTransitions.goalDetailEnter },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.goalDetailExit },
            ) {
                EditGoalScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onGoalDeleted = { navController.popBackStack("home", inclusive = false) },
                )
            }
            composable(
                route = "milestone/add/{projectId}/{unit}",
                enterTransition = { ScreenTransitions.goalDetailEnter },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.goalDetailExit },
            ) { entry ->
                val projectId = entry.arguments?.getString("projectId") ?: ""
                val unit = entry.arguments?.getString("unit") ?: "units"
                AddMilestoneScreen(
                    projectId = projectId,
                    unit = unit,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable(
                route = "logs/{projectId}",
                enterTransition = { ScreenTransitions.slideInFromRight },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.slideOutToRight },
            ) {
                LogHistoryScreen(onNavigateBack = { navController.popBackStack() })
            }
            composable(
                route = "settings",
                enterTransition = { ScreenTransitions.slideInFromRight },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.slideOutToRight },
            ) {
                SettingsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToTerms = { navController.navigate("terms") },
                    onNavigateToPrivacy = { navController.navigate("privacy") },
                )
            }
            composable(
                route = "terms",
                enterTransition = { ScreenTransitions.slideInFromRight },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.slideOutToRight },
            ) {
                TermsScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = "privacy",
                enterTransition = { ScreenTransitions.slideInFromRight },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.slideOutToRight },
            ) {
                PrivacyScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
