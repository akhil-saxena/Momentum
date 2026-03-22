package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.components.OnboardingTip
import com.momentum.app.util.Analytics
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.momentumTopAppBarColors
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.HapticUtils
import kotlinx.coroutines.launch
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * Calendar tab screen showing a month-view grid with goal progress heatmap or task indicators.
 * Supports horizontal paging between months, goal selection for progress mode,
 * and tapping a day to view its detail in a bottom sheet.
 *
 * @param onNavigateToSettings called when the settings icon is tapped
 * @param onNavigateToLogHistory called with a project ID to view full log history
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onNavigateToSettings: () -> Unit = {},
    onNavigateToLogHistory: (String) -> Unit = {},
    onNavigateToTasksForDate: (String) -> Unit = {},
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView("CalendarScreen") }

    val year by viewModel.year.collectAsState()
    val month by viewModel.month.collectAsState()
    val dayData by viewModel.dayData.collectAsState()
    val selectedDay by viewModel.selectedDay.collectAsState()
    val dayDetail by viewModel.dayDetail.collectAsState()
    val calendarMode by viewModel.calendarMode.collectAsState()
    val projects by viewModel.projects.collectAsState()
    val selectedProject by viewModel.selectedProject.collectAsState()
    val tipDismissed by viewModel.tipDismissed.collectAsState()

    val scope = rememberCoroutineScope()
    val monthName = Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault())

    // Accent color: goal color in progress mode, default primary in tasks mode
    val goalAccentColor = if (calendarMode == "progress") {
        selectedProject?.color?.let {
            try { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { null }
        } ?: MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primary
    }

    val pagerState = rememberPagerState(initialPage = 100, pageCount = { 201 })
    var lastPage by remember { mutableIntStateOf(100) }

    LaunchedEffect(pagerState.currentPage) {
        val diff = pagerState.currentPage - lastPage
        if (diff != 0) {
            if (diff > 0) viewModel.nextMonth() else viewModel.prevMonth()
            lastPage = pagerState.currentPage
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = momentumTopAppBarColors(),
                title = { Text("Calendar", style = MaterialTheme.typography.headlineSmall) },
                actions = {
                    MomentumIconButton(
                        icon = FeatherIcon.resolve("settings"),
                        onClick = onNavigateToSettings,
                        contentDescription = "Settings",
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Onboarding tip
            OnboardingTip(
                text = "Switch between Goals and Tasks views to see different data",
                settingsKey = "tip_calendar_shown",
                dismissed = tipDismissed,
                onDismiss = { viewModel.dismissTip() },
            )

            // Progress / Tasks toggle — segmented button style matching GoalsScreen
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            ) {
                SegmentedButton(
                    selected = calendarMode == "progress",
                    onClick = { HapticUtils.light(context); viewModel.setMode("progress") },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text("Goals") }
                SegmentedButton(
                    selected = calendarMode == "tasks",
                    onClick = { HapticUtils.light(context); viewModel.setMode("tasks") },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text("Tasks") }
            }

            // Goal picker — only in progress mode
            if (calendarMode == "progress" && projects.isNotEmpty()) {
                val chipListState = rememberLazyListState()
                val selectedChipIndex = projects.indexOfFirst { it.id == selectedProject?.id }
                LaunchedEffect(selectedChipIndex) {
                    if (selectedChipIndex >= 0) chipListState.animateScrollToItem(selectedChipIndex)
                }
                LazyRow(
                    state = chipListState,
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    items(projects, key = { it.id }) { project ->
                        val chipColor = try {
                            androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(project.color))
                        } catch (_: Exception) { null }
                        MomentumChip(
                            selected = selectedProject?.id == project.id,
                            onClick = { HapticUtils.light(context); viewModel.selectProject(project) },
                            label = project.name,
                            leadingIcon = FeatherIcon.resolve(project.icon),
                            accentColor = chipColor,
                        )
                    }
                }
            }

            // Month navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MomentumIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    onClick = {
                        viewModel.prevMonth()
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    },
                    contentDescription = "Previous month",
                )
                Text(
                    "$monthName $year",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                MomentumIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    onClick = {
                        viewModel.nextMonth()
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    contentDescription = "Next month",
                )
            }

            Spacer(Modifier.height(Spacing.sm))

            // Calendar grid
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
            ) {
                CalendarGrid(
                    year = year,
                    month = month,
                    dayData = dayData,
                    selectedDay = selectedDay,
                    accentColor = goalAccentColor,
                    onDayClick = { HapticUtils.light(context); viewModel.selectDay(it) },
                    modifier = Modifier.padding(horizontal = Spacing.sm),
                )
            }

            // Today button — just below calendar, not pushed to bottom
            MomentumTextButton(
                text = "Today",
                onClick = {
                    viewModel.goToToday()
                    scope.launch { pagerState.scrollToPage(100) }
                    lastPage = 100
                },
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = Spacing.xs),
            )
        }
    }

    // Day detail sheet
    DayDetailSheet(
        dayDetail = dayDetail,
        selectedGoalUnit = selectedProject?.unit,
        selectedGoalColor = goalAccentColor,
        onDismiss = { viewModel.dismissDayDetail() },
        onViewTasksForDate = { date ->
            viewModel.dismissDayDetail()
            onNavigateToTasksForDate(date)
        },
    )
}
