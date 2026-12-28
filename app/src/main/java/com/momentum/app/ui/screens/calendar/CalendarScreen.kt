package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import com.momentum.app.ui.theme.LocalWindowLayout
import com.momentum.app.ui.theme.readingWidth
import com.momentum.app.util.DateUtils
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumCircleButton
import com.momentum.app.ui.components.MomentumLargeTopBar
import com.momentum.app.ui.components.OnboardingTip
import com.momentum.app.util.Analytics
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.HapticUtils
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Calendar tab screen showing a month-view grid with goal progress heatmap or task indicators.
 * Supports horizontal paging between months, goal selection for progress mode,
 * and tapping a day to view its detail in a bottom sheet.
 *
 * @param onNavigateToLogHistory called with a project ID to view full log history
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onNavigateToLogHistory: (String) -> Unit = {},
    onNavigateToTasksForDate: (String) -> Unit = {},
    onNavigateToJournal: (String) -> Unit = {},
    onNavigateToReview: () -> Unit = {},
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView("CalendarScreen") }

    val dayData by viewModel.dayData.collectAsState()
    val selectedDay by viewModel.selectedDay.collectAsState()
    val dayDetail by viewModel.dayDetail.collectAsState()
    val dayJournal by viewModel.dayJournal.collectAsState()
    val dayHabits by viewModel.dayHabits.collectAsState()
    val projects by viewModel.projects.collectAsState()
    val selectedProject by viewModel.selectedProject.collectAsState()

    val scope = rememberCoroutineScope()

    // Accent color: selected goal color or default primary
    val goalAccentColor = selectedProject?.color?.let {
        try { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { null }
    } ?: MaterialTheme.colorScheme.primary

    // Each page is a month, counted from the month the screen was opened in, so a page
    // always draws its own month, including the one sliding in during a swipe.
    val baseMonth = remember { YearMonth.now() }
    val pagerState = rememberPagerState(initialPage = TODAY_PAGE, pageCount = { TODAY_PAGE * 2 + 1 })
    fun monthOf(page: Int): YearMonth = baseMonth.plusMonths((page - TODAY_PAGE).toLong())

    val shownMonth = monthOf(pagerState.currentPage)
    val monthName = shownMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
    LaunchedEffect(shownMonth) { viewModel.setMonth(shownMonth.year, shownMonth.monthValue) }

    val layout = LocalWindowLayout.current
    // The chosen day: a bottom sheet on a phone, a panel beside the month in two panes.
    val dayDetailView: @Composable (Boolean) -> Unit = { inline ->
    DayDetailSheet(
        inline = inline,
        dayDetail = dayDetail,
        selectedGoalUnit = selectedProject?.unit,
        selectedGoalColor = goalAccentColor,
        selectedGoalId = selectedProject?.id,
        goalColorMap = projects.associate { it.id to it.color },
        onDismiss = { viewModel.dismissDayDetail() },
        onViewTasksForDate = { date ->
            viewModel.dismissDayDetail()
            onNavigateToTasksForDate(date)
        },
        onToggleTask = { taskId -> viewModel.toggleTask(taskId) },
        journal = dayJournal,
        habits = dayHabits,
        onStepHabit = { viewModel.stepHabit(it) },
        onOpenJournal = { date ->
            viewModel.dismissDayDetail()
            onNavigateToJournal(date)
        },
    )
    }

    Scaffold(
        modifier = if (layout.wide && !layout.twoPane) Modifier.readingWidth() else Modifier,
        // The app shell insets for the nav bar and each header insets for the status bar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            MomentumLargeTopBar(
                title = "Calendar",
                actions = {
                    MomentumCircleButton(
                        icon = AppIcons.resolve("bar-chart-2"),
                        onClick = onNavigateToReview,
                        contentDescription = "Week in review",
                    )
                },
            )
        },
    ) { padding ->
      Row(modifier = Modifier.fillMaxSize().padding(padding)) {
        // A short window cannot hold the whole month under its header, so that side scrolls.
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight()
                .then(if (layout.compactHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier),
        ) {
            // Goal filter chips
            if (projects.isNotEmpty()) {
                val chipListState = rememberLazyListState()
                val selectedChipIndex = if (selectedProject == null) 0
                    else projects.indexOfFirst { it.id == selectedProject?.id } + 1
                LaunchedEffect(selectedChipIndex) {
                    chipListState.animateScrollToItem(selectedChipIndex.coerceAtLeast(0))
                }
                LazyRow(
                    state = chipListState,
                    modifier = Modifier.padding(horizontal = Spacing.screen),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    item {
                        MomentumChip(
                            selected = selectedProject == null,
                            onClick = { viewModel.selectProject(null) },
                            label = "All",
                        )
                    }
                    items(projects, key = { it.id }) { project ->
                        val chipColor = try {
                            androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(project.color))
                        } catch (_: Exception) { null }
                        MomentumChip(
                            selected = selectedProject?.id == project.id,
                            onClick = { viewModel.selectProject(project) },
                            label = project.name,
                            leadingIcon = AppIcons.resolve(project.icon),
                            accentColor = chipColor,
                        )
                    }
                }
            }

            // Month navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screen, vertical = Spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MomentumCircleButton(
                    size = 40.dp,
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                    contentDescription = "Previous month",
                )
                Text(
                    "$monthName ${shownMonth.year}",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.clickable(onClickLabel = "Go to this month") {
                        scope.launch { pagerState.animateScrollToPage(TODAY_PAGE) }
                    },
                )
                MomentumCircleButton(
                    size = 40.dp,
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                    contentDescription = "Next month",
                )
            }

            // Calendar grid
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                val pageMonth = monthOf(page)
                // Vertical padding keeps the card's shadow from being clipped by the pager.
                MomentumCard(
                    modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.sm),
                    padding = Spacing.md,
                ) {
                    CalendarGrid(
                        year = pageMonth.year,
                        month = pageMonth.monthValue,
                        dayData = dayData,
                        selectedDay = selectedDay,
                        accentColor = goalAccentColor,
                        onDayClick = { HapticUtils.light(context); Sfx.play(SoundEvent.DAY_SELECT); viewModel.selectDay(it) },
                    )
                    Spacer(Modifier.height(Spacing.md))
                    CalendarLegend()
                }
            }

        }
        if (layout.twoPane) {
            // In two panes a day is always open; with none chosen, today is.
            LaunchedEffect(dayDetail == null) {
                if (dayDetail == null) viewModel.selectDay(DateUtils.today())
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(end = Spacing.screen, top = Spacing.xl, bottom = Spacing.sm),
            ) {
                MomentumCard(padding = 0.dp) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(top = Spacing.lg)) {
                        dayDetailView(true)
                    }
                }
            }
        }
      }
    }

    if (!layout.twoPane) dayDetailView(false)
}

/** The pager page that shows the month the screen was opened in. */
private const val TODAY_PAGE = 600
