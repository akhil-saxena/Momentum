package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.CalendarViewMode
import com.momentum.app.ui.components.ChipItem
import com.momentum.app.ui.components.ChipRow
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.screens.goals.SmartLogModal
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.momentumTopAppBarColors
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import kotlinx.coroutines.launch
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onNavigateToSettings: () -> Unit = {},
    onNavigateToLogHistory: (String) -> Unit = {},
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val year by viewModel.year.collectAsState()
    val month by viewModel.month.collectAsState()
    val viewMode by viewModel.viewMode.collectAsState()
    val projects by viewModel.projects.collectAsState()
    val selectedProject by viewModel.selectedProject.collectAsState()
    val dayData by viewModel.dayData.collectAsState()
    val selectedDay by viewModel.selectedDay.collectAsState()
    val dayDetail by viewModel.dayDetail.collectAsState()

    var showLogModal by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val projectColor = selectedProject?.color?.let {
        try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { null }
    } ?: MaterialTheme.colorScheme.primary

    val monthName = Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault())

    // Pager for swipe between months (center = current, 100 pages each direction)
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
                title = {
                    Text("Calendar", style = MaterialTheme.typography.headlineSmall)
                },
                actions = {
                    // Today button
                    MomentumTextButton(
                        text = "Today",
                        onClick = {
                            viewModel.goToToday()
                            scope.launch { pagerState.scrollToPage(100) }
                            lastPage = 100
                        },
                    )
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
            // Project / Tasks chip row
            val chips = buildList {
                add(ChipItem("__tasks__", "Tasks"))
                projects.forEach { add(ChipItem(it.id, it.name)) }
            }
            ChipRow(
                chips = chips,
                selectedId = when (viewMode) {
                    CalendarViewMode.TASKS -> "__tasks__"
                    CalendarViewMode.PROJECT -> selectedProject?.id
                },
                onSelect = { id ->
                    when (id) {
                        null, "__tasks__" -> viewModel.switchToTasksMode()
                        else -> viewModel.selectProject(projects.find { it.id == id })
                    }
                },
            )

            Spacer(Modifier.height(Spacing.sm))

            // Month navigation — prominent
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
                        scope.launch { pagerState.scrollToPage(pagerState.currentPage - 1) }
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
                        scope.launch { pagerState.scrollToPage(pagerState.currentPage + 1) }
                    },
                    contentDescription = "Next month",
                )
            }

            Spacer(Modifier.height(Spacing.sm))

            // Swipeable calendar grid
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
            ) {
                CalendarGrid(
                    year = year,
                    month = month,
                    dayData = dayData,
                    selectedDay = selectedDay,
                    viewMode = viewMode,
                    projectColor = projectColor,
                    onDayClick = { viewModel.selectDay(it) },
                    modifier = Modifier.padding(horizontal = Spacing.sm),
                )
            }
        }
    }

    // Day detail sheet
    DayDetailSheet(
        dayDetail = dayDetail,
        unit = selectedProject?.unit ?: "units",
        projectColor = projectColor,
        viewMode = viewMode,
        onDismiss = { viewModel.dismissDayDetail() },
        onLogProgress = { showLogModal = true },
        onNavigateToLogHistory = {
            selectedProject?.id?.let { onNavigateToLogHistory(it) }
        },
    )

    // Log modal
    if (showLogModal && selectedDay != null && selectedProject != null) {
        SmartLogModal(
            visible = true,
            onDismiss = { showLogModal = false },
            onSubmit = { amount, note -> viewModel.logProgress(selectedDay!!, amount, note) },
            unit = selectedProject!!.unit,
            projectName = selectedProject!!.name,
            required = dayDetail?.required ?: 0.0,
            logged = dayDetail?.logged ?: 0.0,
            accentColor = projectColor,
        )
    }
}
