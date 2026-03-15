package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.CalendarViewMode
import com.momentum.app.ui.components.ChipItem
import com.momentum.app.ui.components.ChipRow
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.screens.goals.SmartLogModal
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.momentumTopAppBarColors
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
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

    val projectColor = selectedProject?.color?.let {
        try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { null }
    } ?: MaterialTheme.colorScheme.primary

    val monthName = Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault())

    Scaffold(
        topBar = {
            TopAppBar(
                colors = momentumTopAppBarColors(),
                title = {
                    Text(
                        text = DateUtils.formatDisplay(DateUtils.today()),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                },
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
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = Spacing.sm),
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

            Spacer(Modifier.height(Spacing.lg))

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
                    onClick = { viewModel.prevMonth() },
                    contentDescription = "Previous month",
                )
                Text("$monthName $year", style = MaterialTheme.typography.titleMedium)
                MomentumIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    onClick = { viewModel.nextMonth() },
                    contentDescription = "Next month",
                )
            }

            Spacer(Modifier.height(Spacing.sm))

            // Calendar grid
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

            Spacer(Modifier.height(Spacing.lg))

            // Legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                when (viewMode) {
                    CalendarViewMode.PROJECT -> {
                        LegendItem(color = projectColor.copy(alpha = 0.3f), label = "Partial")
                        LegendItem(color = projectColor, label = "Met target")
                    }
                    CalendarViewMode.TASKS -> {
                        LegendItem(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), label = "Has tasks")
                        LegendItem(color = MaterialTheme.colorScheme.primary, label = "All done")
                    }
                }
            }
        }
    }

    // Day detail sheet
    DayDetailSheet(
        dayDetail = dayDetail,
        unit = selectedProject?.unit ?: "units",
        projectColor = projectColor,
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

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(Spacing.sm)) { drawCircle(color) }
        Spacer(Modifier.width(Spacing.xs))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
