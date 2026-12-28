package com.momentum.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.momentum.app.ui.components.BottomBarItem
import com.momentum.app.ui.components.MomentumBottomBar
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import com.momentum.app.ui.theme.LocalWindowLayout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.navigation.NavGraphBuilder
import com.momentum.app.ui.theme.ReadingWidth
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
import com.momentum.app.ui.screens.habits.HabitDetailScreen
import com.momentum.app.ui.screens.habits.HabitEditScreen
import com.momentum.app.ui.screens.habits.HabitsScreen
import com.momentum.app.ui.screens.journal.JournalEditScreen
import com.momentum.app.ui.screens.journal.JournalGate
import com.momentum.app.ui.screens.journal.JournalScreen
import com.momentum.app.ui.screens.notes.NoteEditScreen
import com.momentum.app.ui.screens.notes.NotesScreen
import com.momentum.app.ui.screens.review.ReviewScreen
import com.momentum.app.ui.screens.search.SearchScreen
import com.momentum.app.ui.components.MomentumSegmented
import com.momentum.app.ui.theme.Spacing
import androidx.compose.runtime.saveable.rememberSaveable
import com.momentum.app.ui.screens.onboarding.OnboardingScreen
import com.momentum.app.ui.screens.tasks.TasksScreen
import com.momentum.app.ui.screens.today.TodayScreen
import com.momentum.app.ui.animation.ScreenTransitions
import com.momentum.app.ui.theme.AppIcons
import kotlinx.coroutines.launch

/** Bottom navigation tabs for the main screen, each mapped to an icon name. */
enum class Tab(val route: String, val label: String, val iconName: String) {
    Today("today", "Today", "home"),
    // Widgets open the Tasks tab by index (open_tab = 1), so Tasks must stay second.
    Tasks("tasks", "Tasks", "check-circle"),
    Goals("goals", "Goals", "target"),
    Calendar("calendar", "Calendar", "calendar"),
}

/**
 * Root composable hosting the app's navigation graph and bottom navigation bar.
 *
 * The four main tabs (Today, Tasks, Goals, Calendar) are displayed in a [HorizontalPager]
 * for swipeable navigation, while detail screens (goal detail, edit, milestones,
 * log history, settings) are pushed onto the nav stack as separate destinations.
 *
 * @param deepLinkGoalId Optional goal ID from the widget deep link; navigates directly
 *   to the goal detail screen when provided.
 * @param navigationNonce Increments on every incoming intent. Keying the deep-link effects on
 *   it means tapping the same widget twice navigates twice, rather than the second tap being
 *   ignored because the goal ID and tab are unchanged.
 */
@Composable
fun MomentumApp(
    deepLinkGoalId: String? = null,
    deepLinkHabitId: String? = null,
    initialTab: Int? = null,
    openNewTask: Boolean = false,
    openHabits: Boolean = false,
    openJournal: Boolean = false,
    deepLinkNoteId: String? = null,
    openNewNote: Boolean = false,
    openNotes: Boolean = false,
    navigationNonce: Long = 0L,
    showOnboarding: Boolean = false,
    onOnboardingComplete: () -> Unit = {},
) {
    val navController = rememberNavController()
    val pagerState = rememberPagerState(pageCount = { Tab.entries.size })
    val coroutineScope = rememberCoroutineScope()
    var pendingNewTask by remember { mutableStateOf(openNewTask) }
    var pendingTodayTask by remember { mutableStateOf(false) }
    var pendingTasksGoalId by remember { mutableStateOf<String?>(null) }
    var pendingTasksDateFilter by remember { mutableStateOf<String?>(null) }
    // The Goals tab holds goals and habits; this is which of the two it is showing.
    var showHabits by rememberSaveable { mutableStateOf(false) }
    // Likewise the Tasks tab holds tasks and notes.
    var showNotes by rememberSaveable { mutableStateOf(false) }

    // Handle deep link from widget
    LaunchedEffect(deepLinkGoalId, navigationNonce) {
        if (!deepLinkGoalId.isNullOrEmpty()) {
            navController.navigate("goal/$deepLinkGoalId")
        }
    }

    // A tap on the journal reminder opens today's entry
    LaunchedEffect(openJournal, navigationNonce) {
        if (openJournal) {
            navController.popBackStack("home", inclusive = false)
            navController.navigate("journal/${java.time.LocalDate.now()}")
        }
    }

    // The Notes widget: a row opens its note, the plus a new one, the header the Notes list
    LaunchedEffect(deepLinkNoteId, openNewNote, openNotes, navigationNonce) {
        if (!deepLinkNoteId.isNullOrEmpty() || openNewNote || openNotes) {
            navController.popBackStack("home", inclusive = false)
            showNotes = true
            pagerState.scrollToPage(Tab.Tasks.ordinal)
            when {
                !deepLinkNoteId.isNullOrEmpty() -> navController.navigate("note/$deepLinkNoteId")
                openNewNote -> navController.navigate("note/new")
            }
        }
    }

    // A tap on a habit reminder opens that habit
    LaunchedEffect(deepLinkHabitId, navigationNonce) {
        if (!deepLinkHabitId.isNullOrEmpty()) {
            navController.popBackStack("home", inclusive = false)
            navController.navigate("habit/$deepLinkHabitId")
        }
    }

    // Handle initial tab from widget
    LaunchedEffect(initialTab, navigationNonce) {
        if (initialTab != null && initialTab in Tab.entries.indices) {
            // Pop any detail screen so the requested tab is actually visible.
            navController.popBackStack("home", inclusive = false)
            pagerState.scrollToPage(initialTab)
        }
    }

    // The Habits widget opens the Goals tab on its Habits side.
    LaunchedEffect(openHabits, navigationNonce) {
        if (openHabits) showHabits = true
    }

    // Handle "new task" requests arriving after first composition (widget tap while running).
    LaunchedEffect(openNewTask, navigationNonce) {
        if (openNewTask) { pendingNewTask = true; showNotes = false }
    }

    // Anything that sends the user to the Tasks tab to see tasks shows its tasks side.
    LaunchedEffect(pendingNewTask, pendingTasksGoalId, pendingTasksDateFilter) {
        if (pendingNewTask || pendingTasksGoalId != null || pendingTasksDateFilter != null) showNotes = false
    }

    val startDestination = if (showOnboarding) "onboarding" else "home"

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute == "home" || currentRoute == null

    val layout = LocalWindowLayout.current
    // What is open beside the Goals and Habits lists, and beside the Notes list, on wide windows.
    val goalPane = rememberDetailPane()
    val notePane = rememberDetailPane()
    // Along the bottom normally; a rail down the right side when the window is short.
    val navBar: @Composable (Boolean) -> Unit = { vertical ->
                MomentumBottomBar(
                    vertical = vertical,
                    // On a wide window the bar stays a thumb's reach wide instead of stretching.
                    modifier = if (vertical) Modifier else Modifier.widthIn(max = 480.dp),
                    items = Tab.entries.mapIndexed { index, tab ->
                        BottomBarItem(
                            label = tab.label,
                            icon = AppIcons.resolveOutlined(tab.iconName),
                            selectedIcon = AppIcons.resolve(tab.iconName),
                            selected = pagerState.currentPage == index,
                            onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                        )
                    },
                    // The add button creates whatever the current tab is about: a goal or a
                    // habit on Goals, a task or a note on Tasks, a task for the selected day
                    // on Today, otherwise a task.
                    onAdd = {
                        when (pagerState.currentPage) {
                            Tab.Goals.ordinal -> navController.navigate(if (showHabits) "habit/new" else "goal/new")
                            Tab.Today.ordinal -> pendingTodayTask = true
                            Tab.Tasks.ordinal -> if (showNotes) navController.navigate("note/new") else pendingNewTask = true
                            else -> {
                                showNotes = false
                                pendingNewTask = true
                                if (pagerState.currentPage != Tab.Tasks.ordinal) {
                                    coroutineScope.launch { pagerState.animateScrollToPage(Tab.Tasks.ordinal) }
                                }
                            }
                        }
                    },
                    addLabel = when (pagerState.currentPage) {
                        Tab.Goals.ordinal -> if (showHabits) "New habit" else "New goal"
                        Tab.Tasks.ordinal -> if (showNotes) "New note" else "New task"
                        else -> "New task"
                    },
                )
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar && !layout.compactHeight) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { navBar(false) }
            }
        }
    ) { padding ->
      Row(modifier = Modifier.fillMaxSize()) {
       Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
        NavHost(navController = navController, startDestination = startDestination) {
            page("onboarding") {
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
                        Tab.Today -> TodayScreen(
                            onNavigateToGoal = { id -> navController.navigate("goal/$id") },
                            onNavigateToHabit = { id -> navController.navigate("habit/$id") },
                            onNavigateToJournal = { date -> navController.navigate("journal/$date") },
                            onNavigateToSettings = { navController.navigate("settings") },
                            onNavigateToSearch = { navController.navigate("search") },
                            openNewTask = pendingTodayTask,
                            onNewTaskConsumed = { pendingTodayTask = false },
                        )
                        Tab.Goals -> {
                            val hubSwitch: @Composable () -> Unit = {
                                MomentumSegmented(
                                    options = listOf(false to "Goals", true to "Habits"),
                                    selected = showHabits,
                                    onSelect = { showHabits = it },
                                    modifier = Modifier.padding(
                                        start = Spacing.screen, end = Spacing.screen, bottom = Spacing.sm,
                                    ),
                                )
                            }
                            // Wide enough: the list stays put and the chosen goal or habit
                            // opens beside it instead of over it.
                            val openGoal: (String) -> Unit =
                                if (layout.listDetail) { id -> goalPane.open("goal/$id") }
                                else { id -> navController.navigate("goal/$id") }
                            val openHabit: (String) -> Unit =
                                if (layout.listDetail) { id -> goalPane.open("habit/$id") }
                                else { id -> navController.navigate("habit/$id") }
                            LaunchedEffect(showHabits) { goalPane.close() }
                            ListDetail(
                                enabled = layout.listDetail,
                                pane = goalPane,
                                hint = if (showHabits) "Pick a habit to see it here" else "Pick a goal to see it here",
                                detail = {
                                    composable("goal/{id}") {
                                        GoalDetailScreen(
                                            onNavigateBack = { goalPane.close() },
                                            onNavigateToEdit = { id -> navController.navigate("goal/edit/$id") },
                                            onNavigateToLogs = { id -> navController.navigate("logs/$id") },
                                            onNavigateToTasksFiltered = { goalId ->
                                                pendingTasksGoalId = goalId
                                                coroutineScope.launch { pagerState.animateScrollToPage(Tab.Tasks.ordinal) }
                                            },
                                            onNavigateToAddMilestone = { id, unit -> navController.navigate("milestone/add/$id/$unit") },
                                        )
                                    }
                                    composable("habit/{id}") {
                                        HabitDetailScreen(
                                            onNavigateBack = { goalPane.close() },
                                            onNavigateToEdit = { id -> navController.navigate("habit/edit/$id") },
                                        )
                                    }
                                },
                            ) {
                                if (showHabits) {
                                    HabitsScreen(
                                        hubSwitch = hubSwitch,
                                        onOpenHabit = openHabit,
                                        onNewHabit = { route -> navController.navigate(route) },
                                        onEditHabit = { id -> navController.navigate("habit/edit/$id") },
                                    )
                                } else {
                                    GoalsScreen(
                                        onNavigateToGoal = openGoal,
                                        onNavigateToNewGoal = { route -> navController.navigate(route) },
                                        hubSwitch = hubSwitch,
                                    )
                                }
                            }
                        }
                        Tab.Tasks -> {
                            val hubSwitch: @Composable () -> Unit = {
                                MomentumSegmented(
                                    options = listOf(false to "Tasks", true to "Notes"),
                                    selected = showNotes,
                                    onSelect = { showNotes = it },
                                    modifier = Modifier.padding(
                                        start = Spacing.screen, end = Spacing.screen, bottom = Spacing.sm,
                                    ),
                                )
                            }
                            if (showNotes) {
                                ListDetail(
                                    enabled = layout.listDetail,
                                    pane = notePane,
                                    hint = "Pick a note to read or edit it here",
                                    detail = {
                                        composable("note/{id}") { NoteEditScreen(onNavigateBack = { notePane.close() }) }
                                    },
                                ) {
                                    NotesScreen(
                                        hubSwitch = hubSwitch,
                                        onOpenNote = { id ->
                                            if (layout.listDetail) notePane.open("note/$id") else navController.navigate("note/$id")
                                        },
                                        onNewNote = { navController.navigate("note/new") },
                                    )
                                }
                            } else {
                                TasksScreen(
                                    openNewTask = pendingNewTask,
                                    onNewTaskConsumed = { pendingNewTask = false },
                                    pendingGoalFilter = pendingTasksGoalId,
                                    onGoalFilterConsumed = { pendingTasksGoalId = null },
                                    pendingDateFilter = pendingTasksDateFilter,
                                    onDateFilterConsumed = { pendingTasksDateFilter = null },
                                    hubSwitch = hubSwitch,
                                )
                            }
                        }
                        Tab.Calendar -> CalendarScreen(
                            onNavigateToLogHistory = { projectId -> navController.navigate("logs/$projectId") },
                            onNavigateToJournal = { date -> navController.navigate("journal/$date") },
                            onNavigateToReview = { navController.navigate("review") },
                            onNavigateToTasksForDate = { date ->
                                pendingTasksDateFilter = date
                                coroutineScope.launch { pagerState.animateScrollToPage(Tab.Tasks.ordinal) }
                            },
                        )
                    }
                }
            }
            page(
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
                    onNavigateToTasksFiltered = { goalId ->
                        pendingTasksGoalId = goalId
                        navController.popBackStack("home", inclusive = false)
                        coroutineScope.launch { pagerState.animateScrollToPage(Tab.Tasks.ordinal) }
                    },
                    onNavigateToAddMilestone = { id, unit -> navController.navigate("milestone/add/$id/$unit") },
                )
            }
            page(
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
            page(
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
            page(
                route = "search",
                enterTransition = { ScreenTransitions.fadeEnter },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.fadeExit },
            ) {
                SearchScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenTask = { dueDate ->
                        // Tasks have no screen of their own: show the task's day on the Tasks tab.
                        pendingTasksDateFilter = dueDate
                        showNotes = false
                        navController.popBackStack("home", inclusive = false)
                        coroutineScope.launch { pagerState.animateScrollToPage(Tab.Tasks.ordinal) }
                    },
                    onOpenGoal = { id -> navController.navigate("goal/$id") },
                    onOpenHabit = { id -> navController.navigate("habit/$id") },
                    onOpenNote = { id -> navController.navigate("note/$id") },
                    onOpenJournal = { date -> navController.navigate("journal/$date") },
                )
            }
            page(
                route = "review",
                enterTransition = { ScreenTransitions.slideInFromRight },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.slideOutToRight },
            ) {
                ReviewScreen(onNavigateBack = { navController.popBackStack() })
            }
            page(
                route = "note/new",
                enterTransition = { ScreenTransitions.goalDetailEnter },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.goalDetailExit },
            ) {
                NoteEditScreen(onNavigateBack = { navController.popBackStack() })
            }
            page(
                route = "note/{id}",
                enterTransition = { ScreenTransitions.goalDetailEnter },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.goalDetailExit },
            ) {
                NoteEditScreen(onNavigateBack = { navController.popBackStack() })
            }
            page(
                route = "journal",
                enterTransition = { ScreenTransitions.slideInFromRight },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.slideOutToRight },
            ) {
                JournalGate(onNavigateBack = { navController.popBackStack() }) {
                    JournalScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onOpenEntry = { date -> navController.navigate("journal/$date") },
                    )
                }
            }
            page(
                route = "journal/{date}",
                enterTransition = { ScreenTransitions.goalDetailEnter },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.goalDetailExit },
            ) {
                JournalGate(onNavigateBack = { navController.popBackStack() }) {
                    JournalEditScreen(
                        onNavigateBack = { navController.popBackStack() },
                        // From the list, "all entries" goes back to it instead of stacking a second one.
                        onOpenAll = {
                            if (!navController.popBackStack("journal", inclusive = false)) navController.navigate("journal")
                        },
                        onOpenEntry = { date -> navController.navigate("journal/$date") },
                    )
                }
            }
            page(
                route = "habit/{id}",
                enterTransition = { ScreenTransitions.goalDetailEnter },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.goalDetailExit },
            ) {
                HabitDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToEdit = { id -> navController.navigate("habit/edit/$id") },
                )
            }
            page(
                route = "habit/new?name={name}&icon={icon}",
                enterTransition = { ScreenTransitions.goalDetailEnter },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.goalDetailExit },
                arguments = listOf(
                    navArgument("name") { type = NavType.StringType; defaultValue = "" },
                    navArgument("icon") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { entry ->
                HabitEditScreen(
                    onClosed = { navController.popBackStack() },
                    onRemoved = { navController.popBackStack("home", inclusive = false) },
                    prefillName = entry.arguments?.getString("name") ?: "",
                    prefillIcon = entry.arguments?.getString("icon") ?: "",
                )
            }
            page(
                route = "habit/edit/{id}",
                enterTransition = { ScreenTransitions.goalDetailEnter },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.goalDetailExit },
            ) {
                HabitEditScreen(
                    onClosed = { navController.popBackStack() },
                    onRemoved = { navController.popBackStack("home", inclusive = false) },
                )
            }
            page(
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
            page(
                route = "logs/{projectId}",
                enterTransition = { ScreenTransitions.slideInFromRight },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.slideOutToRight },
            ) {
                LogHistoryScreen(onNavigateBack = { navController.popBackStack() })
            }
            page(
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
            page(
                route = "terms",
                enterTransition = { ScreenTransitions.slideInFromRight },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.slideOutToRight },
            ) {
                TermsScreen(onBack = { navController.popBackStack() })
            }
            page(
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
       if (showBottomBar && layout.compactHeight) navBar(true)
      }
    }
}

/**
 * A pushed screen: a destination kept at phone width in the middle of a wide window, where
 * the home tabs spread out instead.
 */
private fun NavGraphBuilder.page(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    enterTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition?)? = null,
    exitTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition?)? = null,
    popEnterTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition?)? = enterTransition,
    popExitTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition?)? = exitTransition,
    content: @Composable (NavBackStackEntry) -> Unit,
) = composable(
    route = route,
    arguments = arguments,
    enterTransition = enterTransition,
    exitTransition = exitTransition,
    popEnterTransition = popEnterTransition,
    popExitTransition = popExitTransition,
) { entry -> ReadingWidth { content(entry) } }

/** The side of a list-and-detail layout that shows the chosen item, with its own back stack. */
private class DetailPane(val nav: NavHostController) {
    /** Shows [route] in the pane, replacing whatever was open. */
    fun open(route: String) {
        nav.navigate(route) {
            popUpTo(EMPTY)
            launchSingleTop = true
        }
    }

    /** Back to nothing chosen. */
    fun close() {
        nav.popBackStack(EMPTY, inclusive = false)
    }

    companion object {
        const val EMPTY = "empty"
    }
}

@Composable
private fun rememberDetailPane(): DetailPane {
    val nav = rememberNavController()
    return remember(nav) { DetailPane(nav) }
}

/**
 * A list with the chosen item beside it. When not [enabled] it is just the list, and items
 * open as full screens through the app's own navigation.
 *
 * The list side is told it is a narrow window, so it lays its cards out in one column. The
 * detail side is a small navigation graph of its own: each item screen finds its id there
 * exactly as it does when opened full screen.
 *
 * @param hint shown in the detail side while nothing is chosen
 * @param detail the screens the detail side can show, by route
 */
@Composable
private fun ListDetail(
    enabled: Boolean,
    pane: DetailPane,
    hint: String,
    detail: NavGraphBuilder.() -> Unit,
    list: @Composable () -> Unit,
) {
    if (!enabled) {
        list()
        return
    }
    val layout = LocalWindowLayout.current
    Row(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(0.42f).fillMaxHeight()) {
            CompositionLocalProvider(LocalWindowLayout provides layout.copy(wide = false, twoPane = false, listDetail = false)) {
                list()
            }
        }
        Box(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
            NavHost(navController = pane.nav, startDestination = DetailPane.EMPTY) {
                composable(DetailPane.EMPTY) {
                    Box(modifier = Modifier.fillMaxSize().padding(Spacing.xl), contentAlignment = Alignment.Center) {
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                detail()
            }
        }
    }
}
