package com.momentum.app.ui

import com.momentum.app.ui.theme.ThemeMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.momentum.app.ui.components.AddButtonScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.momentum.app.ui.components.ActionSheet
import com.momentum.app.ui.components.Create
import com.momentum.app.ui.components.Dest
import com.momentum.app.ui.components.Dock
import com.momentum.app.ui.components.DockCollapsedHeight
import com.momentum.app.ui.components.DockRail
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.ui.screens.dock.DockArrangeScreen
import com.momentum.app.ui.screens.dock.DockViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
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
import com.momentum.app.ui.screens.journal.JournalInsightsScreen
import com.momentum.app.ui.screens.journal.JournalScreen
import com.momentum.app.ui.screens.notes.NoteEditScreen
import com.momentum.app.ui.screens.notes.NotesScreen
import com.momentum.app.ui.screens.review.ReviewScreen
import com.momentum.app.ui.screens.search.SearchScreen
import com.momentum.app.ui.theme.Spacing
import androidx.compose.runtime.saveable.rememberSaveable
import com.momentum.app.ui.screens.onboarding.OnboardingScreen
import com.momentum.app.ui.screens.tasks.TasksScreen
import com.momentum.app.ui.screens.today.TodayScreen
import com.momentum.app.ui.animation.ScreenTransitions
import com.momentum.app.ui.theme.AppIcons
import kotlinx.coroutines.launch

/** The four tabs the app once had, in their old order; widgets still ask for them by number. */
private val LegacyTabs = listOf(Dest.Today, Dest.Tasks, Dest.Goals, Dest.Calendar)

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
    themeMode: String = ThemeMode.SYSTEM,
    onThemeChange: (String) -> Unit = {},
    onOnboardingComplete: () -> Unit = {},
) {
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val dockViewModel: DockViewModel = hiltViewModel()
    val order by dockViewModel.order.collectAsStateWithLifecycle()
    // The home pages, side by side in the order they have in the dock.
    val pages = remember(order) { order.filter { it.isPage } }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    // The page being shown, by name: rearranging the dock moves pages but must not change it.
    var lastDest by remember { mutableStateOf(Dest.Today) }
    LaunchedEffect(pages) {
        val target = pages.indexOf(lastDest)
        if (target != pagerState.currentPage) pagerState.scrollToPage(target)
        snapshotFlow { pagerState.currentPage }.collect { lastDest = pages[it] }
    }
    val currentDest = pages[pagerState.currentPage.coerceIn(pages.indices)]
    val goTo: (Dest) -> Unit = { dest ->
        coroutineScope.launch { pagerState.animateScrollToPage(pages.indexOf(dest)) }
    }
    var pendingNewTask by remember { mutableStateOf(openNewTask) }
    var pendingTodayTask by remember { mutableStateOf(false) }
    var pendingTasksGoalId by remember { mutableStateOf<String?>(null) }
    var pendingTasksDateFilter by remember { mutableStateOf<String?>(null) }
    var showRailCreate by remember { mutableStateOf(false) }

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
            lastDest = Dest.Notes
            pagerState.scrollToPage(pages.indexOf(Dest.Notes))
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

    // Widgets ask for a page by the number it had when there were four tabs.
    LaunchedEffect(initialTab, navigationNonce) {
        val dest = initialTab?.let { LegacyTabs.getOrNull(it) }
        if (dest != null) {
            // Pop any detail screen so the requested page is actually visible.
            navController.popBackStack("home", inclusive = false)
            lastDest = dest
            pagerState.scrollToPage(pages.indexOf(dest))
        }
    }

    // The Habits widget opens the Habits page.
    LaunchedEffect(openHabits, navigationNonce) {
        if (openHabits) {
            lastDest = Dest.Habits
            pagerState.scrollToPage(pages.indexOf(Dest.Habits))
        }
    }

    // Handle "new task" requests arriving after first composition (widget tap while running).
    LaunchedEffect(openNewTask, navigationNonce) {
        if (openNewTask) pendingNewTask = true
    }

    val startDestination = if (showOnboarding) "onboarding" else "home"

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute == "home" || currentRoute == null

    val layout = LocalWindowLayout.current
    val dockShowing = showBottomBar && !layout.compactHeight
    androidx.compose.runtime.SideEffect { com.momentum.app.ui.components.UndoBar.dockShowing = dockShowing }
    // What is open beside the Goals, Habits and Notes lists on wide windows.
    val goalPane = rememberDetailPane()
    val habitPane = rememberDetailPane()
    val notePane = rememberDetailPane()

    val density = LocalDensity.current
    val addScroll = remember(density) { AddButtonScroll(with(density) { 12.dp.toPx() }) }
    LaunchedEffect(currentDest, currentRoute) { addScroll.reset() }

    val onDockSelect: (Dest) -> Unit = { dest ->
        val route = dest.route
        if (route != null) navController.navigate(route) else goTo(dest)
    }
    val onCreate: (Create) -> Unit = { what ->
        when (what) {
            // A task started from Today belongs to the day being looked at.
            Create.Task -> if (currentDest == Dest.Today) pendingTodayTask = true else {
                pendingNewTask = true
                goTo(Dest.Tasks)
            }
            Create.Habit -> navController.navigate("habit/new")
            Create.Goal -> navController.navigate("goal/new")
            Create.Note -> navController.navigate("note/new")
            Create.Journal -> navController.navigate("journal/${java.time.LocalDate.now()}")
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        bottomBar = {
            // The dock floats over the page; this keeps the page's content clear of it.
            if (showBottomBar && !layout.compactHeight) {
                Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars).height(DockCollapsedHeight))
            }
        }
    ) { padding ->
      Row(modifier = Modifier.fillMaxSize()) {
       Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
        NavHost(navController = navController, startDestination = startDestination) {
            page("onboarding") {
                OnboardingScreen(
                    themeMode = themeMode,
                    onThemeChange = onThemeChange,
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
                    key = { pages[it] },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .nestedScroll(addScroll),
                ) { page ->
                    when (pages[page]) {
                        Dest.Today -> TodayScreen(
                            onNavigateToGoal = { id -> navController.navigate("goal/$id") },
                            onNavigateToHabit = { id -> navController.navigate("habit/$id") },
                            onNavigateToJournal = { date -> navController.navigate("journal/$date") },
                            onNavigateToSettings = { navController.navigate("settings") },
                            openNewTask = pendingTodayTask,
                            onNewTaskConsumed = { pendingTodayTask = false },
                        )
                        Dest.Goals -> ListDetail(
                            enabled = layout.listDetail,
                            pane = goalPane,
                            hint = "Pick a goal to see it here",
                            detail = {
                                composable("goal/{id}") {
                                    GoalDetailScreen(
                                        onNavigateBack = { goalPane.close() },
                                        onNavigateToEdit = { id -> navController.navigate("goal/edit/$id") },
                                        onNavigateToLogs = { id -> navController.navigate("logs/$id") },
                                        onNavigateToTasksFiltered = { goalId ->
                                            pendingTasksGoalId = goalId
                                            goTo(Dest.Tasks)
                                        },
                                        onNavigateToAddMilestone = { id, unit -> navController.navigate("milestone/add/$id/$unit") },
                                    )
                                }
                            },
                        ) {
                            GoalsScreen(
                                // Wide enough: the list stays put and the chosen goal opens beside it.
                                onNavigateToGoal = { id ->
                                    if (layout.listDetail) goalPane.open("goal/$id") else navController.navigate("goal/$id")
                                },
                                onNavigateToNewGoal = { route -> navController.navigate(route) },
                                onNavigateToSettings = { navController.navigate("settings") },
                            )
                        }
                        Dest.Habits -> ListDetail(
                            enabled = layout.listDetail,
                            pane = habitPane,
                            hint = "Pick a habit to see it here",
                            detail = {
                                composable("habit/{id}") {
                                    HabitDetailScreen(
                                        onNavigateBack = { habitPane.close() },
                                        onNavigateToEdit = { id -> navController.navigate("habit/edit/$id") },
                                    )
                                }
                            },
                        ) {
                            HabitsScreen(
                                onOpenHabit = { id ->
                                    if (layout.listDetail) habitPane.open("habit/$id") else navController.navigate("habit/$id")
                                },
                                onNewHabit = { route -> navController.navigate(route) },
                                onEditHabit = { id -> navController.navigate("habit/edit/$id") },
                            )
                        }
                        Dest.Notes -> ListDetail(
                            enabled = layout.listDetail,
                            pane = notePane,
                            hint = "Pick a note to read or edit it here",
                            detail = {
                                composable("note/{id}") { NoteEditScreen(onNavigateBack = { notePane.close() }) }
                            },
                        ) {
                            NotesScreen(
                                onOpenNote = { id ->
                                    if (layout.listDetail) notePane.open("note/$id") else navController.navigate("note/$id")
                                },
                                onNewNote = { navController.navigate("note/new") },
                            )
                        }
                        Dest.Tasks -> TasksScreen(
                            openNewTask = pendingNewTask,
                            onNewTaskConsumed = { pendingNewTask = false },
                            pendingGoalFilter = pendingTasksGoalId,
                            onGoalFilterConsumed = { pendingTasksGoalId = null },
                            pendingDateFilter = pendingTasksDateFilter,
                            onDateFilterConsumed = { pendingTasksDateFilter = null },
                        )
                        // A locked journal asks to be unlocked only once it is the page in view,
                        // not while it is merely the neighbour being swiped past.
                        Dest.Journal -> JournalGate(onNavigateBack = null, ask = currentDest == Dest.Journal) {
                            JournalScreen(
                                onNavigateBack = null,
                                onOpenEntry = { date -> navController.navigate("journal/$date") },
                                onOpenInsights = { navController.navigate("journal/insights") },
                            )
                        }
                        Dest.Calendar -> CalendarScreen(
                            onNavigateToLogHistory = { projectId -> navController.navigate("logs/$projectId") },
                            onNavigateToJournal = { date -> navController.navigate("journal/$date") },
                            onNavigateToReview = { navController.navigate("review") },
                            onNavigateToTasksForDate = { date ->
                                pendingTasksDateFilter = date
                                goTo(Dest.Tasks)
                            },
                        )
                        // Search and Settings open over the pages; they are never one of them.
                        else -> Unit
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
                        goTo(Dest.Tasks)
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
                        navController.popBackStack("home", inclusive = false)
                        goTo(Dest.Tasks)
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
                        onOpenInsights = { navController.navigate("journal/insights") },
                    )
                }
            }
            // Declared before the dated route so "insights" is not read as a date.
            page(
                route = "journal/insights",
                enterTransition = { ScreenTransitions.slideInFromRight },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.slideOutToRight },
            ) {
                JournalGate(onNavigateBack = { navController.popBackStack() }) {
                    JournalInsightsScreen(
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
                    onNavigateToDock = { navController.navigate("settings/dock") },
                )
            }
            page(
                route = "settings/dock",
                enterTransition = { ScreenTransitions.slideInFromRight },
                exitTransition = { ScreenTransitions.fadeExit },
                popEnterTransition = { ScreenTransitions.fadeEnter },
                popExitTransition = { ScreenTransitions.slideOutToRight },
            ) {
                DockArrangeScreen(onBack = { navController.popBackStack() })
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
       if (showBottomBar && layout.compactHeight) {
           DockRail(order = order, current = currentDest, onSelect = onDockSelect, onAdd = { showRailCreate = true })
       }
      }
    }
    if (showBottomBar && !layout.compactHeight) {
        Dock(order = order, current = currentDest, onSelect = onDockSelect, onCreate = onCreate, addAside = addScroll.aside)
    }
    }
    // Beside a rail there is no room for the arc, so the same choices come as a sheet.
    ActionSheet(
        visible = showRailCreate,
        title = "Create",
        onDismiss = { showRailCreate = false },
        actions = Create.entries.map { what ->
            SheetAction(label = what.label, icon = AppIcons.resolveOutlined(what.iconName), onClick = { onCreate(what) })
        },
    )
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
