package com.momentum.app.ui.screens.today

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import com.momentum.app.ui.screens.habits.HabitCount
import com.momentum.app.ui.screens.habits.HabitLine
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.PixelCelebration
import com.momentum.app.ui.components.stripeAlpha
import com.momentum.app.ui.components.stripes
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.theme.onAccentFill
import com.momentum.app.ui.theme.accentFill
import com.momentum.app.ui.theme.AppLook
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import java.time.temporal.ChronoUnit
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.momentum.app.ui.components.AnimatedProgressBar
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import com.momentum.app.ui.theme.LocalWindowLayout
import com.momentum.app.ui.theme.readingWidth
import com.momentum.app.util.Checklist
import com.momentum.app.ui.screens.journal.JournalRow
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableIntStateOf
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import com.momentum.app.ui.screens.habits.StreakLabel
import com.momentum.app.ui.screens.habits.HabitCheck
import com.momentum.app.ui.screens.habits.HabitItem
import com.momentum.app.util.formatAmount
import com.momentum.app.ui.theme.LocalWeekStart
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.saveable.rememberSaveable
import com.momentum.app.ui.components.IconLabel
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.components.IconBadge
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import java.time.temporal.TemporalAdjusters
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import com.momentum.app.ui.theme.DesignPreview
import com.momentum.app.ui.theme.Ui
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import com.momentum.app.ui.components.sceneIsDark
import com.momentum.app.ui.components.PixelScene
import com.momentum.app.ui.theme.cardBorder
import com.momentum.app.ui.theme.Hue
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.animation.staggeredFadeIn
import com.momentum.app.ui.theme.raised
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.ProjectDashboardItem
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumCircleButton
import com.momentum.app.ui.components.TaskCard
import com.momentum.app.ui.components.TaskDisplayData
import com.momentum.app.ui.screens.goals.SmartLogModal
import com.momentum.app.ui.screens.tasks.QuickTaskSheet
import com.momentum.app.ui.screens.tasks.TaskDetailSheet
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import com.momentum.app.util.Haptics
import com.momentum.app.util.TaskReschedule
import com.momentum.app.ui.screens.journal.LocalJournalLocked
import com.momentum.app.ui.components.OverdueRow
import com.momentum.app.ui.components.ActionSheet
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.util.TimeOfDay
import com.momentum.app.util.formatNum
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Home tab: a greeting, a scrollable strip of days, and one list that merges the selected
 * day's tasks with the goals that want progress that day.
 *
 * @param onNavigateToGoal called with a project ID when a goal row is tapped
 * @param openNewTask when true, opens the new-task sheet prefilled with the selected day
 * @param onNewTaskConsumed called once [openNewTask] has been handled
 */
@Composable
fun TodayScreen(
    onNavigateToGoal: (String) -> Unit = {},
    onNavigateToHabit: (String) -> Unit = {},
    onNavigateToJournal: (String) -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    openNewTask: Boolean = false,
    onNewTaskConsumed: () -> Unit = {},
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val selectedDate by viewModel.selectedDate.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val journalEntry by viewModel.journalEntry.collectAsState()
    val activeGoals by viewModel.activeGoals.collectAsState()
    val loaded by viewModel.loaded.collectAsState()
    val dayColors by viewModel.dayColors.collectAsState()

    // Saveable so the filters survive leaving the tab.
    var showTasks by rememberSaveable { mutableStateOf(true) }
    var showGoals by rememberSaveable { mutableStateOf(true) }
    var showHabits by rememberSaveable { mutableStateOf(true) }
    var showQuickTask by remember { mutableStateOf(false) }
    // The scene can be folded down to a strip to give the day more room; it stays how it was left.
    val prefs = remember { context.getSharedPreferences("today", android.content.Context.MODE_PRIVATE) }
    var headerFolded by remember { mutableStateOf(prefs.getBoolean(HEADER_FOLDED, false)) }
    val listState = rememberLazyListState()
    // A day's tasks, habits and goals arrive one after another. A list keeps hold of the card
    // it was showing, so without this the first to arrive stays on top and the rest load
    // above it, out of sight. Until the list is dragged, it is kept at its start.
    LaunchedEffect(selectedDate) {
        var dragged = false
        launch {
            listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) dragged = true }
        }
        snapshotFlow { listState.layoutInfo.totalItemsCount }.collect { if (!dragged) listState.scrollToItem(0) }
    }
    var selectedTask by remember { mutableStateOf<TaskEntity?>(null) }
    var longPressedTask by remember { mutableStateOf<TaskEntity?>(null) }
    var longPressedHabit by remember { mutableStateOf<HabitItem?>(null) }
    var longPressedGoal by remember { mutableStateOf<ProjectDashboardItem?>(null) }
    var journalMenu by remember { mutableStateOf(false) }
    var loggingGoal by remember { mutableStateOf<ProjectDashboardItem?>(null) }

    LaunchedEffect(openNewTask) {
        if (openNewTask) { showQuickTask = true; onNewTaskConsumed() }
    }

    // Other tabs change the same data, so reload whenever this screen comes back.
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val today by viewModel.today.collectAsState()
    val currentTimeOfDay by viewModel.timeOfDay.collectAsState()
    val weekPager = rememberPagerState(initialPage = WEEKS_EACH_WAY) { WEEKS_EACH_WAY * 2 + 1 }
    val scope = rememberCoroutineScope()
    val isToday = selectedDate == today
    val visibleTasks = if (showTasks) tasks else emptyList()
    val overdueIds = remember(visibleTasks, today) {
        TaskReschedule.overdue(visibleTasks.map { it.task }, today).map { it.id }
    }
    val visibleGoals = if (showGoals) goals else emptyList()
    val visibleHabits = if (showHabits) habits else emptyList()
    val isFuture = DateUtils.isAfter(selectedDate, today)

    // What "done" means for the day: completed tasks, habits that reached their count,
    // and goals that met their target.
    // Goal targets are only known for the current day: for a past day the engine
    // would count progress logged since, so those days count tasks alone.
    val goalsWithTarget = if (isToday) goals.filter { it.requiredToday > 0 } else emptyList()
    val total = tasks.size + habits.size + goalsWithTarget.size
    val done = tasks.count { it.task.completedAt != null } + habits.count { it.done } +
        goalsWithTarget.count { it.loggedToday >= it.requiredToday }

    // Clearing the last open item of today sets off fireworks in the header. Only a change
    // seen on this screen counts: opening the app with everything already done stays quiet.
    var celebrate by remember { mutableIntStateOf(0) }
    var lastProgress by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    // Debug builds can set the celebration off on opening (`--ez celebrate true`), to see it
    // without clearing a whole day's list.
    LaunchedEffect(Unit) {
        if (DesignPreview.celebrateOnOpen) {
            DesignPreview.celebrateOnOpen = false
            delay(2600)
            celebrate++
        }
    }
    LaunchedEffect(selectedDate, done, total, loaded) {
        if (!loaded) return@LaunchedEffect
        val previous = lastProgress
        lastProgress = Triple(selectedDate, done, total)
        val wasOpen = previous != null && previous.first == selectedDate && previous.second < previous.third
        if (isToday && wasOpen && total > 0 && done >= total) {
            celebrate++
            // A beat after the tick's own sound, so the two do not land on top of each other.
            delay(280)
            Sfx.play(SoundEvent.MILESTONE_HIT)
        }
    }

    val layout = LocalWindowLayout.current
    val goToToday = {
        viewModel.selectDate(today)
        scope.launch { weekPager.animateScrollToPage(WEEKS_EACH_WAY) }
        Unit
    }
    val progressText = when {
        !loaded -> " "
        total == 0 -> "Nothing planned"
        done >= total -> "All $total done"
        else -> "$done of $total done"
    }
    val sceneHeader: @Composable () -> Unit = {
        if (AppLook.classic) {
            ClassicHeader(
                date = selectedDate,
                line = progressText,
                finished = total > 0 && done >= total,
                onToday = goToToday.takeIf { !isToday },
                onSettings = onNavigateToSettings,
            )
        } else {
            val timeOfDay = DesignPreview.sceneTime ?: currentTimeOfDay
            SceneHeader(
                timeOfDay = timeOfDay,
                celebrate = celebrate,
                folded = headerFolded,
                onFoldedChange = {
                    headerFolded = it
                    prefs.edit().putBoolean(HEADER_FOLDED, it).apply()
                },
            )
        }
    }

    Scaffold(
        // A tall tablet keeps the phone's single column; the window is too narrow for two panes.
        modifier = if (layout.wide && !layout.twoPane) Modifier.readingWidth() else Modifier,
        // The app shell insets for the nav bar and each header insets for the status bar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        // On a phone the scene sits above the page; in two panes it heads the left one.
        topBar = { if (!layout.twoPane) sceneHeader() },
    ) { padding ->
        val weekRow: @Composable () -> Unit = {
            WeekRow(
                pagerState = weekPager,
                today = today,
                selectedDate = selectedDate,
                onSelect = { Haptics.tick(); Sfx.play(SoundEvent.DAY_SELECT); viewModel.selectDate(it) },
                dayColors = dayColors,
            )
        }
        // A sideways swipe on the day's list moves to the day before or after, and the week
        // row follows. It is claimed here, so on this page it does not turn to the next page.
        val weekStart = LocalWeekStart.current
        val shiftDay: (Long) -> Unit = { by ->
            val target = LocalDate.parse(selectedDate).plusDays(by)
            val thisWeek = LocalDate.parse(today).with(TemporalAdjusters.previousOrSame(weekStart))
            val weeks = ChronoUnit.WEEKS.between(thisWeek, target.with(TemporalAdjusters.previousOrSame(weekStart))).toInt()
            if (weeks in -WEEKS_EACH_WAY..WEEKS_EACH_WAY) {
                Haptics.tick(); Sfx.play(SoundEvent.DAY_SELECT)
                viewModel.selectDate(target.toString())
                scope.launch { weekPager.animateScrollToPage(WEEKS_EACH_WAY + weeks) }
            }
        }
        val daySwipe = Modifier.pointerInput(selectedDate, today, weekStart) {
            var moved = 0f
            detectHorizontalDragGestures(
                onDragStart = { moved = 0f },
                onHorizontalDrag = { change, amount -> change.consume(); moved += amount },
                onDragEnd = {
                    val enough = 56.dp.toPx()
                    if (moved <= -enough) shiftDay(1) else if (moved >= enough) shiftDay(-1)
                },
            )
        }
        // The chosen day: its title and filters, then everything planned for it.
        val dayPlan: @Composable ColumnScope.() -> Unit = {
            if (AppLook.classic) {
                ClassicFilters(
                    tasks = tasks.size.takeIf { loaded }, habits = habits.size.takeIf { loaded }, goals = goals.size.takeIf { loaded },
                    showTasks = showTasks, showHabits = showHabits, showGoals = showGoals,
                    onShow = { t, h, g -> showTasks = t; showHabits = h; showGoals = g },
                )
            }
            // The day on the left, how far along it is on the right, on one line.
            if (!AppLook.classic) Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.screen, end = Spacing.screen, top = Spacing.lg, bottom = Spacing.sm)
                    // As tall as the "Today" button, so the row does not grow when it appears.
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = DateUtils.formatFriendly(selectedDate),
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!isToday) {
                    MomentumTextButton(
                        text = "Today",
                        onClick = goToToday,
                    )
                    Spacer(Modifier.width(Spacing.xs))
                }
                Text(
                    text = progressText,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (total > 0 && done >= total) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            // What the day's list is showing. Each says what it is and how many there are.
            if (!AppLook.classic) Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.screen, end = Spacing.screen, bottom = Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                FilterChip("Tasks", tasks.size.takeIf { loaded }, AppIcons.resolve("check-circle"), Hue.Tasks, showTasks) { showTasks = !showTasks }
                FilterChip("Habits", habits.size.takeIf { loaded }, AppIcons.resolve("repeat"), Hue.Habits, showHabits) { showHabits = !showHabits }
                FilterChip("Goals", goals.size.takeIf { loaded }, AppIcons.resolve("target"), Hue.Goals, showGoals) { showGoals = !showGoals }
            }

            val nothingPlanned = tasks.isEmpty() && goals.isEmpty() && habits.isEmpty()
            if (loaded && visibleTasks.isEmpty() && visibleGoals.isEmpty() && visibleHabits.isEmpty()) {
                Column(modifier = Modifier.fillMaxSize().then(daySwipe).padding(horizontal = Spacing.screen)) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (nothingPlanned) {
                            EmptyState(
                                title = if (isToday) "Nothing planned for today" else "Nothing planned",
                                subtitle = "Add a task for this day, or set a goal to work towards",
                                ctaText = "Add task",
                                onCta = { showQuickTask = true },
                                icon = AppIcons.resolve("sun"),
                            )
                        } else {
                            // There are items; the toggles above are hiding them.
                            EmptyState(
                                title = "Everything is hidden",
                                subtitle = "Turn Goals, Habits or Tasks back on to see this day's items",
                                ctaText = "Show all",
                                onCta = { showTasks = true; showGoals = true; showHabits = true },
                                icon = AppIcons.resolve("check-square"),
                            )
                        }
                    }
                    // The journal belongs to the day whether or not anything was planned.
                    if (!isFuture) {
                        JournalRow(
                            entry = journalEntry,
                            prompt = if (isToday) "How was today?" else "How was the day?",
                            onClick = { onNavigateToJournal(selectedDate) },
                            modifier = Modifier.padding(bottom = Spacing.lg),
                            onLongClick = { Haptics.pickup(); journalMenu = true },
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    // Nothing is above the first card until the list has moved, so it only
                    // fades at the top once there is something to fade into.
                    modifier = Modifier.fillMaxSize()
                        .then(daySwipe)
                        .fadingEdges(listState),
                    contentPadding = PaddingValues(
                        start = Spacing.screen, end = Spacing.screen, top = Spacing.xs, bottom = Ui.listBottom,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.cardGap),
                ) {
                    // Late tasks ride along on today's list; one tap brings them all to today.
                    if (isToday && overdueIds.isNotEmpty()) {
                        item(key = "overdue_row") {
                            OverdueRow(
                                count = overdueIds.size,
                                onMoveToToday = {
                                    Haptics.done(); Sfx.play(SoundEvent.TAP)
                                    viewModel.rescheduleTasks(overdueIds)
                                },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                    itemsIndexed(visibleTasks, key = { _, it -> "task_${it.task.id}" }) { index, twg ->
                        val task = twg.task
                        val overdue = task.completedAt == null && task.dueDate != null &&
                            DateUtils.isBefore(task.dueDate, today)
                        TaskCard(
                            task = TaskDisplayData(
                                id = task.id,
                                title = task.title,
                                isCompleted = task.completedAt != null,
                                // The day is already on screen; only say it when the task is late.
                                dueDate = if (overdue) DateUtils.formatFriendly(task.dueDate!!) else task.dueTime?.let { "" },
                                dueTime = task.dueTime,
                                goalName = twg.goalName,
                                goalColor = twg.goalColor,
                                recurring = task.recurring,
                                important = task.priority > 0,
                                checklistDone = Checklist.parse(task.checklist).count { it.done },
                                checklistTotal = Checklist.parse(task.checklist).size,
                                isOverdue = overdue,
                            ),
                            onToggle = {
                                viewModel.toggleTask(task.id) { completed ->
                                    if (completed) {
                                        Haptics.done(); Sfx.play(SoundEvent.TASK_COMPLETE)
                                    } else {
                                        Haptics.tick(); Sfx.play(SoundEvent.TASK_UNDO)
                                    }
                                }
                            },
                            onClick = { selectedTask = task },
                            onLongPress = { Haptics.pickup(); longPressedTask = task },
                            modifier = Modifier.staggeredFadeIn(index).animateItem(),
                        )
                    }
                    // The classic look heads each kind of thing when it is showing them all.
                    val headed = AppLook.classic && showTasks && showHabits && showGoals
                    if (headed && visibleHabits.isNotEmpty() && visibleTasks.isNotEmpty()) {
                        item(key = "habits_title") { ListTitle("Habits", Modifier.animateItem()) }
                    }
                    itemsIndexed(visibleHabits, key = { _, it -> "habit_${it.habit.id}" }) { index, item ->
                        HabitTodayRow(
                            item = item,
                            // A day that has not happened yet shows its habits but cannot be ticked.
                            enabled = !isFuture,
                            onStep = { viewModel.stepHabit(item.habit) },
                            onSetCount = { viewModel.setHabitCount(item.habit, it) },
                            onClick = { onNavigateToHabit(item.habit.id) },
                            onLongClick = { Haptics.pickup(); longPressedHabit = item },
                            modifier = Modifier.staggeredFadeIn(visibleTasks.size + index).animateItem(),
                        )
                    }
                    if (headed && visibleGoals.isNotEmpty() && visibleTasks.size + visibleHabits.size > 0) {
                        item(key = "goals_title") { ListTitle("Goals", Modifier.animateItem()) }
                    }
                    itemsIndexed(visibleGoals, key = { _, it -> "goal_${it.project.id}" }) { index, item ->
                        GoalTodayRow(
                            item = item,
                            isToday = isToday,
                            onClick = { onNavigateToGoal(item.project.id) },
                            onLog = { loggingGoal = item },
                            onLongClick = { Haptics.pickup(); longPressedGoal = item },
                            modifier = Modifier.staggeredFadeIn(visibleTasks.size + visibleHabits.size + index).animateItem(),
                        )
                    }
                    // The day's journal closes the list; a day that has not happened has none.
                    if (!isFuture) {
                        item(key = "journal") {
                            JournalRow(
                                entry = journalEntry,
                                prompt = if (isToday) "How was today?" else "How was the day?",
                                onClick = { onNavigateToJournal(selectedDate) },
                                modifier = Modifier.animateItem(),
                                onLongClick = { Haptics.pickup(); journalMenu = true },
                            )
                        }
                    }
                }
            }
        }
        if (layout.twoPane) {
            // Side by side: the scene and the week on the left, the chosen day on the right.
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                Column(modifier = Modifier.weight(0.45f).fillMaxHeight()) {
                    sceneHeader()
                    Spacer(Modifier.height(Spacing.lg))
                    weekRow()
                }
                Column(
                    modifier = Modifier.weight(0.55f).fillMaxHeight().windowInsetsPadding(WindowInsets.statusBars),
                    content = dayPlan,
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                // Vertical rhythm of the home screen: header, 16, week row, 24, section title, 12, list.
                Spacer(Modifier.height(if (AppLook.classic) Spacing.sm else Spacing.lg))
                weekRow()
                dayPlan()
            }
        }
        // With no scene to light up, the classic look marks a finished day over the page.
        if (AppLook.classic) {
            var party by remember { mutableStateOf(false) }
            LaunchedEffect(celebrate) { if (celebrate > 0) party = true }
            PixelCelebration(visible = party, onFinish = { party = false })
        }
    }

    QuickTaskSheet(
        visible = showQuickTask,
        onDismiss = { showQuickTask = false },
        onSubmit = { title, dueDate, dueTime, goalId, notes, recurring, important, checklist ->
            Haptics.done(); Sfx.play(SoundEvent.CREATED)
            // A task added from a day's plan belongs to that day unless a date was picked.
            viewModel.createTask(title, dueDate ?: selectedDate, dueTime, goalId, notes, recurring, important, checklist)
            Toast.makeText(context, "Task added", Toast.LENGTH_SHORT).show()
        },
        goals = activeGoals,
        initialDate = selectedDate,
    )

    // Press and hold a task: edit it, or re-date it without opening it.
    longPressedTask?.let { task ->
        ActionSheet(
            visible = true,
            title = task.title,
            onDismiss = { longPressedTask = null },
            actions = buildList {
                add(SheetAction("Edit", AppIcons.resolve("edit-3")) { selectedTask = task })
                if (TaskReschedule.canMoveTo(task, today)) {
                    add(SheetAction("Move to today", AppIcons.resolve("sun")) {
                        Haptics.done(); Sfx.play(SoundEvent.TAP)
                        viewModel.rescheduleTasks(listOf(task.id))
                    })
                }
                if (TaskReschedule.canMoveTo(task, TaskReschedule.tomorrow(today))) {
                    add(SheetAction("Move to tomorrow", AppIcons.resolve("calendar")) {
                        Haptics.done(); Sfx.play(SoundEvent.TAP)
                        viewModel.rescheduleTasks(listOf(task.id), toTomorrow = true)
                    })
                }
            },
        )
    }

    // Press and hold a habit: open it or put it away.
    longPressedHabit?.let { item ->
        ActionSheet(
            visible = true,
            title = item.habit.name,
            onDismiss = { longPressedHabit = null },
            actions = listOf(
                SheetAction("Open", AppIcons.resolve("external-link")) { onNavigateToHabit(item.habit.id) },
                SheetAction("Archive", AppIcons.resolve("archive")) {
                    Haptics.done(); Sfx.play(SoundEvent.ARCHIVED)
                    viewModel.archiveHabit(item.habit.id)
                },
            ),
        )
    }

    // Press and hold a goal: open it, log against it, or put it away.
    longPressedGoal?.let { item ->
        ActionSheet(
            visible = true,
            title = item.project.name,
            onDismiss = { longPressedGoal = null },
            actions = buildList {
                add(SheetAction("Open", AppIcons.resolve("external-link")) { onNavigateToGoal(item.project.id) })
                // Progress is logged for today, so only today's list offers it.
                if (isToday) add(SheetAction("Log progress", AppIcons.resolve("plus")) { loggingGoal = item })
                add(SheetAction("Archive", AppIcons.resolve("archive")) {
                    Haptics.done(); Sfx.play(SoundEvent.ARCHIVED)
                    viewModel.archiveGoal(item.project.id)
                })
            },
        )
    }

    // Press and hold the day's journal row. A locked journal can only be opened (and unlocked)
    // from here, never deleted unseen.
    if (journalMenu) {
        val canDelete = journalEntry != null && !LocalJournalLocked.current
        ActionSheet(
            visible = true,
            title = "Journal \u00B7 ${DateUtils.formatFriendly(selectedDate)}",
            onDismiss = { journalMenu = false },
            actions = buildList {
                add(SheetAction("Open", AppIcons.resolve("external-link")) { onNavigateToJournal(selectedDate) })
                if (canDelete) {
                    add(SheetAction("Delete journal entry", AppIcons.resolve("trash-2"), destructive = true) {
                        Haptics.warn(); Sfx.play(SoundEvent.DELETED)
                        viewModel.deleteJournalEntry()
                    })
                }
            },
        )
    }

    TaskDetailSheet(
        task = selectedTask,
        goals = activeGoals,
        onDismiss = { selectedTask = null },
        onSave = { viewModel.updateTask(it) },
        onDelete = {
            Haptics.warn(); Sfx.play(SoundEvent.DELETED)
            // The undo bar says "Task deleted" and offers to put it back.
            viewModel.deleteTask(it)
        },
    )

    loggingGoal?.let { item ->
        SmartLogModal(
            visible = true,
            onDismiss = { loggingGoal = null },
            onSubmit = { amount, note ->
                Haptics.done(); Sfx.play(SoundEvent.GOAL_LOGGED)
                viewModel.logProgress(item.project, amount, note)
            },
            unit = item.project.unit,
            projectName = item.project.name,
            required = item.requiredToday,
            logged = item.loggedToday,
            accentColor = parseColor(item.project.color) ?: MaterialTheme.colorScheme.primary,
        )
    }
}

private fun parseColor(hex: String?): Color? = parseHexColor(hex)

/** Number of weeks the date row can page back and forward from the current week. */
private const val WEEKS_EACH_WAY = 52

/**
 * One week of day chips that exactly fills the width, paged a week at a time. Showing whole
 * weeks keeps the row aligned to the screen margins, with no chips cut off at the edges.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeekRow(
    pagerState: PagerState,
    today: String,
    selectedDate: String,
    onSelect: (String) -> Unit,
    dayColors: Map<String, List<String>> = emptyMap(),
) {
    val weekStart = LocalWeekStart.current
    val firstDayOfThisWeek = remember(today, weekStart) {
        LocalDate.parse(today).with(TemporalAdjusters.previousOrSame(weekStart))
    }
    HorizontalPager(
        state = pagerState,
        contentPadding = PaddingValues(horizontal = Spacing.screen),
        pageSpacing = Spacing.screen,
    ) { page ->
        val start = firstDayOfThisWeek.plusWeeks((page - WEEKS_EACH_WAY).toLong())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (offset in 0..6) {
                val day = start.plusDays(offset.toLong())
                val date = day.toString()
                if (AppLook.classic) ClassicDay(
                    day = day,
                    colors = dayColors[date].orEmpty().mapNotNull(::parseHexColor),
                    selected = date == selectedDate,
                    isToday = date == today,
                    onClick = { onSelect(date) },
                    modifier = Modifier.weight(1f),
                ) else DayChip(
                    day = day,
                    selected = date == selectedDate,
                    isToday = date == today,
                    onClick = { onSelect(date) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DayChip(
    day: LocalDate,
    selected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container by animateColorAsState(
        when {
            selected -> MaterialTheme.colorScheme.accentFill
            isToday -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surface
        },
        label = "dayChip",
    )
    val content by animateColorAsState(
        when {
            selected -> MaterialTheme.colorScheme.onAccentFill
            isToday -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "dayChipText",
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(64.dp)
            .bounceOnClick(0.92f)
            .semantics {
                this.selected = selected
                role = Role.Tab
                contentDescription = day.format(DateTimeFormatter.ofPattern("EEEE d MMMM")) +
                    if (isToday) ", today" else ""
            },
        shape = Ui.field,
        color = container,
        border = if (selected || isToday) null else cardBorder(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = if (selected || isToday) 0.85f else 0.6f),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = content,
            )
        }
    }
}

/** Badge-shaped toggle, like the icon badges on the cards below it, that shows or hides one kind of item in the day's list. */
@Composable
private fun FilterChip(
    label: String,
    /** How many there are, or null while the day is still loading. */
    count: Int?,
    icon: ImageVector,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container by animateColorAsState(
        if (selected) color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHighest,
        label = "filterContainer",
    )
    val muted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    Surface(
        onClick = { Sfx.play(SoundEvent.TOGGLE); onClick() },
        modifier = Modifier
            .height(34.dp)
            .bounceOnClick(0.94f)
            .semantics {
                this.selected = selected
                contentDescription = (if (selected) "Hide " else "Show ") + (count?.let { "$it " } ?: "") + label
            },
        shape = Ui.chip,
        color = container,
        contentColor = if (selected) MaterialTheme.colorScheme.onSurface else muted,
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (selected) color else muted)
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            if (count != null) Spacer(Modifier.width(6.dp))
            if (count != null) Text(
                "$count",
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) color else muted,
                maxLines = 1,
            )
        }
    }
}

/**
 * A habit as it appears in a day's plan: its name, how the day or the streak stands, and the
 * check that marks it done.
 */
@Composable
private fun HabitTodayRow(
    item: HabitItem,
    enabled: Boolean,
    onStep: () -> Unit,
    onSetCount: (Int) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    MomentumCard(modifier = modifier, padding = 0.dp, onClick = onClick, onLongClick = onLongClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (AppLook.classic) Modifier.padding(start = Spacing.lg, top = Spacing.sm, bottom = Spacing.sm, end = 7.dp)
                    else Modifier.padding(start = Spacing.lg, top = Spacing.md, bottom = Spacing.md, end = 9.dp)
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val classic = AppLook.classic
            if (!classic) {
                IconBadge(
                    icon = AppIcons.resolve(item.habit.icon),
                    color = if (item.done) item.color.copy(alpha = 0.5f) else item.color,
                )
                Spacer(Modifier.width(Spacing.md))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                if (classic) HabitLine(item)
                else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(
                        text = if (item.habit.targetCount > 1) item.statusText() else "Habit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    StreakLabel(item.stats.currentStreak)
                }
            }
            HabitCount(item)
            HabitCheck(item = item, onStep = onStep, enabled = enabled, onSetCount = onSetCount)
        }
    }
}

/**
 * A goal as it appears in a day's plan: what was logged against what the day asks for,
 * the current streak, and a button to log more.
 */
@Composable
private fun GoalTodayRow(
    item: ProjectDashboardItem,
    isToday: Boolean,
    onClick: () -> Unit,
    onLog: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val project = item.project
    val color = parseColor(project.color) ?: MaterialTheme.colorScheme.primary
    // A past day shows only what was logged on it; its target cannot be reconstructed.
    val hasTarget = isToday && item.requiredToday > 0
    val done = hasTarget && item.loggedToday >= item.requiredToday
    val target = project.totalTarget ?: 0.0
    val overall = if (target > 0) (item.totalLogged / target).toFloat().coerceIn(0f, 1f) else null
    val subtitle = when {
        hasTarget -> "${formatNum(item.loggedToday)} / ${formatNum(item.requiredToday)} ${project.unit}"
        item.loggedToday > 0 -> "${formatAmount(item.loggedToday, project.unit)} logged"
        isToday -> "Nothing logged yet"
        else -> "Nothing logged"
    }

    MomentumCard(modifier = modifier, padding = 0.dp, onClick = onClick, onLongClick = onLongClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.lg, top = Spacing.md, bottom = Spacing.md, end = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(icon = AppIcons.resolve(project.icon), color = color, size = if (AppLook.classic) 36.dp else 42.dp)
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.streak > 0 && !AppLook.classic) {
                        Spacer(Modifier.width(Spacing.sm))
                        Row(
                            modifier = Modifier
                                .background(Hue.Sun.copy(alpha = 0.16f), Ui.chip)
                                .padding(horizontal = Spacing.sm, vertical = 2.dp)
                                .semantics { contentDescription = "${item.streak}-day streak" },
                        ) {
                            IconLabel(
                                icon = AppIcons.resolve("flame"),
                                text = item.streak.toString(),
                                tint = Hue.Sun,
                                textColor = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (AppLook.classic && item.streak > 0) "$subtitle, ${item.streak} day streak" else subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // How far along the whole goal is, as on the Goals tab.
                if (overall != null) {
                    Spacer(Modifier.height(Spacing.sm))
                    AnimatedProgressBar(
                        progress = overall,
                        color = color,
                        height = 4.dp,
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "${(overall * 100).roundToInt()}% of the goal done"
                        },
                    )
                }
            }
            Spacer(Modifier.width(Spacing.md))
            if (isToday) {
                MomentumCircleButton(
                    icon = AppIcons.resolve(if (done) "check" else "plus"),
                    onClick = onLog,
                    contentDescription = "Log progress for ${project.name}",
                    size = if (AppLook.classic) 32.dp else 40.dp,
                    filled = true,
                    containerColor = if (AppLook.classic) color.copy(alpha = 0.24f) else color,
                    tint = if (AppLook.classic) color.asInk else MaterialTheme.colorScheme.onPrimary,
                )
            } else if (done) {
                Icon(
                    AppIcons.resolve("check-circle"),
                    contentDescription = "Today's target met",
                    tint = color.asInk,
                    modifier = Modifier.padding(end = Spacing.sm).size(IconSize.lg),
                )
            }
        }
    }
}

/**
 * Home header: the pixel landscape for the current time of day, with the date and greeting
 * over its sky and the settings button in the corner.
 */
@Composable
private fun SceneHeader(
    timeOfDay: TimeOfDay,
    celebrate: Int = 0,
    folded: Boolean = false,
    onFoldedChange: (Boolean) -> Unit = {},
) {
    val shape = Ui.card
    // On a dark screen the scene is dimmed, so its text is always light there.
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val textColor = if (darkTheme || timeOfDay.sceneIsDark()) Color(0xFFFFFEF8) else Color(0xFF172E42)
    val height by animateDpAsState(
        if (folded) 48.dp else 140.dp, spring(dampingRatio = 0.85f, stiffness = 380f), label = "sceneHeight",
    )
    val greeting = timeOfDay.greeting.lowercase().replaceFirstChar { it.uppercase() }
    // A push up folds the scene down to a strip; a pull down, or a tap on the strip, opens it.
    var pulled by remember { mutableFloatStateOf(0f) }
    val threshold = with(LocalDensity.current) { 18.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Spacing.screen, end = Spacing.screen, top = Spacing.sm)
            .height(height)
            .raised(shape)
            .clip(shape)
            .border(cardBorder(), shape)
            .draggable(
                state = rememberDraggableState { pulled += it },
                orientation = Orientation.Vertical,
                onDragStarted = { pulled = 0f },
                onDragStopped = {
                    if (pulled < -threshold && !folded) onFoldedChange(true)
                    if (pulled > threshold && folded) onFoldedChange(false)
                },
            )
            .clickable(
                enabled = folded,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = "Show the whole header",
                onClick = { onFoldedChange(false) },
            )
            .semantics {
                stateDescription = if (folded) "Folded" else "Open"
            },
    ) {
        // The scene keeps its full height and the card closes over it, so the strip shows
        // the open sky at its top rather than a squashed landscape.
        PixelScene(
            timeOfDay = timeOfDay,
            modifier = Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).height(140.dp),
            dimmed = darkTheme && !timeOfDay.sceneIsDark(), celebrate = celebrate,
        )
        Crossfade(targetState = folded, label = "sceneText") { strip ->
            if (strip) {
                // Only the greeting: the week row right below already says which day it is.
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.xl),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        greeting, style = MaterialTheme.typography.titleMedium, color = textColor,
                        maxLines = 1, softWrap = false,
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize().padding(start = Spacing.xl, top = Spacing.lg, end = Spacing.xl)) {
                    // In a narrow header, such as the left pane of an unfolded phone, the greeting
                    // shrinks until it fits rather than being cut off after its first word.
                    val full = MaterialTheme.typography.headlineLarge.fontSize
                    var greetingSize by remember(greeting) { mutableStateOf(full) }
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineLarge,
                        fontSize = greetingSize,
                        color = textColor,
                        maxLines = 1,
                        softWrap = false,
                        onTextLayout = { if (it.hasVisualOverflow && greetingSize > 18.sp) greetingSize *= 0.92f },
                    )
                }
            }
        }
        // The same small handle as the dock's, to say the card can be moved.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 5.dp)
                .size(width = 28.dp, height = 4.dp)
                .background(textColor.copy(alpha = 0.35f), Ui.control),
        )
    }
}

private const val HEADER_FOLDED = "header_folded"

/**
 * The classic look's header: the day itself as the page's title, how far along it is, and the
 * gear in the corner.
 *
 * @param onToday Given when another day is open: goes back to today.
 */
@Composable
private fun ClassicHeader(date: String, line: String, finished: Boolean, onToday: (() -> Unit)?, onSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Spacing.screen, end = Spacing.screen - 11.dp, top = Spacing.xl, bottom = Spacing.sm)
            // Room for the Today button whether or not it is there, so nothing moves with it.
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val title = remember(date) { LocalDate.parse(date).format(DateTimeFormatter.ofPattern("EEEE, d MMMM")) }
            // The longest day and month still go on one line: the type gives way, not the date.
            val full = MaterialTheme.typography.headlineLarge.fontSize
            var fitted by remember(title, onToday == null, full) { mutableStateOf(full) }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                fontSize = fitted,
                maxLines = 1,
                softWrap = false,
                onTextLayout = { if (it.hasVisualOverflow && fitted > 15.sp) fitted *= 0.94f },
            )
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = if (finished) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onToday != null) MomentumTextButton(text = "Today", onClick = onToday)
        MomentumCircleButton(icon = AppIcons.resolve("settings"), onClick = onSettings, contentDescription = "Settings")
    }
}

/** A day of the week row in the classic look: a square striped with the goals worked on that day. */
@Composable
private fun ClassicDay(
    day: LocalDate,
    colors: List<Color>,
    selected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .bounceOnClick(0.94f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                this.selected = selected
                role = Role.Tab
                contentDescription = day.format(DateTimeFormatter.ofPattern("EEEE d MMMM")) + if (isToday) ", today" else ""
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .stripes(colors.map { it.copy(alpha = stripeAlpha(dark, full = false)) })
                .border(
                    if (selected) 2.dp else 1.dp,
                    when {
                        selected -> MaterialTheme.colorScheme.accentFill
                        colors.isEmpty() -> MaterialTheme.colorScheme.outlineVariant
                        else -> Color.Transparent
                    },
                    shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isToday || selected) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}

/** All, or only one kind of thing. Tapping the kind already on its own brings the rest back. */
@Composable
private fun ClassicFilters(
    tasks: Int?, habits: Int?, goals: Int?,
    showTasks: Boolean, showHabits: Boolean, showGoals: Boolean,
    onShow: (tasks: Boolean, habits: Boolean, goals: Boolean) -> Unit,
) {
    val all = showTasks && showHabits && showGoals
    val alone = listOf(showTasks, showHabits, showGoals).count { it } == 1
    @Composable
    fun kind(label: String, count: Int?, on: Boolean, t: Boolean, h: Boolean, g: Boolean) = MomentumChip(
        selected = !all && on,
        onClick = { if (alone && on) onShow(true, true, true) else onShow(t, h, g) },
        label = if (count != null) "$label $count" else label,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = Spacing.screen, end = Spacing.screen, top = Spacing.md, bottom = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        MomentumChip(selected = all, onClick = { onShow(true, true, true) }, label = "All")
        kind("Tasks", tasks, showTasks, t = true, h = false, g = false)
        kind("Habits", habits, showHabits, t = false, h = true, g = false)
        kind("Goals", goals, showGoals, t = false, h = false, g = true)
    }
}

/** The small heading over each part of the day's list in the classic look. */
@Composable
private fun ListTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        modifier = modifier.padding(top = Spacing.md, bottom = 2.dp),
    )
}
