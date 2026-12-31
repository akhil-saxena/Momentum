package com.momentum.app.ui.components

import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import com.momentum.app.ui.theme.pillBorder
import com.momentum.app.ui.theme.onAccentFill
import com.momentum.app.ui.theme.accentFill
import com.momentum.app.ui.theme.AppLook
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.momentum.app.ui.animation.MomentumMotion
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.sound.Sfx
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.cardBorder
import com.momentum.app.ui.theme.raised
import com.momentum.app.util.Haptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Everywhere the dock can take you. Pages live side by side on the home screen and keep the
 * dock in view; the two with a [route] open over it and come back with the back button.
 */
enum class Dest(val label: String, val iconName: String, val route: String? = null) {
    Today("Today", "sun"),
    Tasks("Tasks", "check-circle"),
    Habits("Habits", "repeat"),
    Goals("Goals", "target"),
    Notes("Notes", "note"),
    Journal("Journal", "journal"),
    Calendar("Calendar", "calendar"),
    Search("Search", "search", "search"),
    Settings("Settings", "settings", "settings");

    val isPage: Boolean get() = route == null
}

/** What the add button can start. */
enum class Create(val label: String, val iconName: String) {
    Task("Task", "check-circle"),
    Habit("Habit", "repeat"),
    Goal("Goal", "target"),
    Note("Note", "note"),
    Journal("Journal", "journal"),
}

/**
 * The order of the dock, as the user arranged it: the first [ROW_ONE] items are always in
 * view either side of the add button, the rest are in the row that pulls up.
 */
object DockOrder {
    const val KEY = "dock_order"

    /**
     * How many items are in the row that is always in view. The classic look has the add
     * button outside the bar, which leaves room for a fifth.
     */
    val ROW_ONE: Int get() = if (AppLook.classic) 5 else 4

    /** The order until the user arranges it. The first version's tabs ended with Calendar. */
    val default: List<Dest>
        get() = if (AppLook.classic) classicDefault else Dest.entries.toList()

    private val classicDefault =
        listOf(Dest.Today, Dest.Tasks, Dest.Habits, Dest.Goals, Dest.Calendar, Dest.Notes, Dest.Journal, Dest.Search, Dest.Settings)

    /** Reads a saved order, dropping names it does not know and adding any it lacks. */
    fun parse(saved: String?): List<Dest> {
        if (saved.isNullOrBlank()) return default
        val known = saved.split(',').mapNotNull { name -> Dest.entries.firstOrNull { it.name == name } }.distinct()
        return known + default.filterNot { it in known }
    }

    fun format(order: List<Dest>): String = order.joinToString(",") { it.name }
}

private const val PEEKED = "peeked"
private val RowHeight = 56.dp
private val HandleHeight = 16.dp
private val DockShape: Shape get() = if (AppLook.classic) RectangleShape else RoundedCornerShape(30.dp)
private val DockOuterBottom get() = if (AppLook.classic) 0.dp else 8.dp
private val DockInnerBottom = 6.dp

/** Room the collapsed dock takes at the bottom of the screen, not counting the system bar. */
val DockCollapsedHeight
    get() = HandleHeight + RowHeight + DockInnerBottom + if (AppLook.classic) 0.dp else DockOuterBottom + 4.dp

/** The classic look's add button: a rounded square clear of the bar, in the corner. */
private val SquareAdd = 56.dp
private val SquareAddMargin = 16.dp

/**
 * The dock: a row that is always there, a second row that follows the finger up from under
 * the handle, and an arc of things to create that opens out of the add button.
 *
 * Fills the screen so it can lay a veil over the page while either is open; it takes no
 * touches otherwise.
 *
 * @param current The page on screen, or null when none of the dock's pages is.
 * @param addAside Whether the classic look's floating add button is out of the way, so the list
 *   beneath it can be reached; see [AddButtonScroll]. In the meadow look it is part of the bar.
 */
@Composable
fun Dock(
    order: List<Dest>,
    current: Dest?,
    onSelect: (Dest) -> Unit,
    onCreate: (Create) -> Unit,
    modifier: Modifier = Modifier,
    addAside: Boolean = false,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    // The first time the dock is seen, its second row peeks out and settles back, to show
    // that it is there. Opening it by hand before then counts as having seen it.
    val prefs = remember { context.getSharedPreferences("dock", android.content.Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val reduced = remember { MomentumMotion.isReducedMotion(context) }
    val rowPx = with(density) { RowHeight.toPx() }

    // 0 with the second row tucked away, 1 with it fully out.
    // Kept between the two: the veil over the page follows this,
    // and a spring running past either end made the page behind flicker.
    val expand = remember { Animatable(0f).apply { updateBounds(0f, 1f) } }
    var adding by remember { mutableStateOf(false) }
    val addProgress by animateFloatAsState(
        if (adding) 1f else 0f,
        if (reduced) androidx.compose.animation.core.snap() else spring(dampingRatio = 0.9f, stiffness = 500f),
        label = "addVeil",
    )

    fun settle(open: Boolean, velocity: Float = 0f) {
        scope.launch {
            if (reduced) expand.snapTo(if (open) 1f else 0f)
            else expand.animateTo(
                if (open) 1f else 0f,
                spring(dampingRatio = 0.82f, stiffness = 420f),
                initialVelocity = velocity,
            )
        }
    }

    LaunchedEffect(Unit) {
        if (prefs.getBoolean(PEEKED, false)) return@LaunchedEffect
        delay(1400)
        if (expand.value == 0f && !adding && !reduced) {
            expand.animateTo(0.5f, spring(dampingRatio = 0.7f, stiffness = 220f))
            delay(450)
            if (expand.targetValue == 0.5f) expand.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 260f))
        }
        prefs.edit().putBoolean(PEEKED, true).apply()
    }

    BackHandler(enabled = adding || expand.targetValue > 0f) {
        if (adding) adding = false else settle(false)
    }

    val rowOne = order.take(DockOrder.ROW_ONE)
    val rowTwo = order.drop(DockOrder.ROW_ONE)
    // The handle quietly turns green while the page on screen lives in the hidden row.
    val elsewhere = current != null && current in rowTwo

    Box(modifier = modifier.fillMaxSize()) {
        val veil = maxOf(expand.value * 0.55f, addProgress * if (AppLook.classic) 0.96f else 0.9f)
        if (veil > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = veil))
                    .pointerInput(Unit) {
                        detectTapGestures { adding = false; settle(false) }
                    },
            )
        }

        val classic = AppLook.classic
        if (classic) {
            // Out of the way while reading down a list, but never while it is open or the
            // second row is out, when there is no list to be in the way of.
            val aside by animateFloatAsState(
                if (addAside && !adding && expand.targetValue == 0f) 1f else 0f,
                if (reduced) androidx.compose.animation.core.snap() else spring(dampingRatio = 1f, stiffness = 600f),
                label = "addAside",
            )
            if (aside < 0.99f) Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(end = SquareAddMargin, bottom = DockCollapsedHeight + SquareAddMargin)
                    // Rides up with the second row, so the bar never slides underneath it.
                    .offset { IntOffset(0, -(rowPx * expand.value).roundToInt()) }
                    .graphicsLayer {
                        alpha = 1f - aside
                        translationY = aside * 24.dp.toPx()
                        clip = false
                    },
                horizontalAlignment = Alignment.End,
            ) {
                if (adding || addProgress > 0.01f) {
                    CreateList(open = adding, reduced = reduced, onPick = { adding = false; onCreate(it) })
                }
                AddButton(open = adding, onClick = { settle(false); adding = !adding })
            }
        } else if (adding || addProgress > 0.01f) {
            CreateArc(open = adding, reduced = reduced, onPick = { adding = false; onCreate(it) })
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(
                    // The classic bar runs edge to edge and carries on under the system's own.
                    if (classic) Modifier else Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = DockOuterBottom)
                        .widthIn(max = 480.dp)
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            val toggle = { adding = false; settle(expand.targetValue == 0f) }
            // The handle is small, so a tap just above the dock counts as a tap on it too.
            Box(
                Modifier
                    .offset(y = (-18).dp)
                    .size(width = 150.dp, height = 18.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = toggle,
                    )
                    .clearAndSetSemantics { },
            )
            DockFrame(
                expand = expand.value,
                handleTint = if (elsewhere && expand.value < 0.5f) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                handleLabel = if (expand.targetValue > 0f) "Hide more pages" else "Show more pages",
                onHandle = toggle,
                modifier = Modifier.draggable(
                    state = rememberDraggableState { delta ->
                        scope.launch { expand.snapTo((expand.value - delta / rowPx).coerceIn(0f, 1f)) }
                    },
                    orientation = Orientation.Vertical,
                    enabled = !adding,
                    onDragStopped = { velocity ->
                        val open = when {
                            velocity < -400f -> true
                            velocity > 400f -> false
                            else -> expand.value > 0.5f
                        }
                        settle(open, -velocity / rowPx)
                    },
                ),
                rowTwo = {
                    rowTwo.forEachIndexed { index, dest ->
                        // Each item rises a little later than the one before it.
                        val lag = ((expand.value - index * 0.06f) / (1f - 4 * 0.06f)).coerceIn(0f, 1f)
                        DockItem(
                            dest = dest,
                            selected = dest == current,
                            onClick = { settle(false); onSelect(dest) },
                            modifier = Modifier.weight(1f).graphicsLayer {
                                translationY = (1f - lag) * 14.dp.toPx()
                                alpha = lag
                            },
                        )
                    }
                },
                rowOne = {
                    rowOne.take(2).forEach { dest ->
                        DockItem(dest, dest == current, { settle(false); adding = false; onSelect(dest) }, Modifier.weight(1f))
                    }
                    if (!classic) Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        AddButton(open = adding, onClick = { settle(false); adding = !adding })
                    }
                    rowOne.drop(2).forEach { dest ->
                        DockItem(dest, dest == current, { settle(false); adding = false; onSelect(dest) }, Modifier.weight(1f))
                    }
                },
            )
        }
    }
}

/**
 * Moves the classic look's add button aside while a list is being read downwards, so nothing is
 * ever stuck underneath it, and brings it back on the way up and at the very end of the list,
 * where there is room for both.
 */
class AddButtonScroll(private val thresholdPx: Float) : NestedScrollConnection {
    var aside by mutableStateOf(false)
        private set
    private var travelled = 0f

    fun reset() { aside = false; travelled = 0f }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        val dy = consumed.y
        if (dy != 0f) {
            // Adds up along one direction; turning round starts again.
            travelled = if (travelled != 0f && (travelled > 0) != (dy > 0)) dy else travelled + dy
            if (travelled < -thresholdPx) aside = true else if (travelled > thresholdPx) aside = false
        }
        // Scrolling on past either end, or in a list too short to scroll.
        if (available.y != 0f) reset()
        return Offset.Zero
    }
}

/** The dock stood on end down the side of a short window: every page in one scrolling column. */
@Composable
fun DockRail(
    order: List<Dest>,
    current: Dest?,
    onSelect: (Dest) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val edge = MaterialTheme.colorScheme.outlineVariant
    val panel = MaterialTheme.colorScheme.surface
    Box(
        modifier = modifier
            .fillMaxHeight()
            // The classic rail, like its bar, is one plain panel from edge to edge with a line
            // where the page ends.
            .then(
                if (AppLook.classic) Modifier.drawBehind {
                    drawRect(panel)
                    drawRect(edge, size = Size(1.dp.toPx(), size.height))
                } else Modifier
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .then(if (AppLook.classic) Modifier else Modifier.padding(start = 4.dp, end = 12.dp).padding(vertical = 8.dp)),
    ) {
        Surface(
            modifier = Modifier.width(72.dp).fillMaxHeight().raised(DockShape),
            shape = DockShape,
            color = if (AppLook.classic) Color.Transparent else panel,
            border = if (AppLook.classic) null else cardBorder(),
        ) {
            Column(
                modifier = Modifier.padding(6.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                order.take(2).forEach { DockItem(it, it == current, { onSelect(it) }, Modifier.fillMaxWidth()) }
                Box(modifier = Modifier.height(RowHeight), contentAlignment = Alignment.Center) {
                    AddButton(open = false, onClick = onAdd)
                }
                order.drop(2).forEach { DockItem(it, it == current, { onSelect(it) }, Modifier.fillMaxWidth()) }
            }
        }
    }
}

/**
 * The dock as it is arranged: both rows out, every item draggable after a long press. Dropping
 * one on another swaps the two, across rows as well.
 */
@Composable
fun DockArranger(
    order: List<Dest>,
    onReorder: (List<Dest>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var working by remember(order) { mutableStateOf(order) }
    var dragging by remember { mutableStateOf<Dest?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val slots = remember { mutableStateOf(mapOf<Int, Rect>()) }
    var frameOrigin by remember { mutableStateOf(Offset.Zero) }
    val latestOnReorder by rememberUpdatedState(onReorder)

    fun slotOf(dest: Dest) = working.indexOf(dest)

    @Composable
    fun RowScope.Slot(index: Int) {
        val dest = working[index]
        val held = dest == dragging
        val lift by animateFloatAsState(if (held) 1.14f else 1f, label = "lift")
        DockItem(
            dest = dest,
            selected = held,
            onClick = null,
            modifier = Modifier
                .weight(1f)
                .onGloballyPositioned { slots.value = slots.value + (index to it.boundsInRoot()) }
                .zIndex(if (held) 1f else 0f)
                .graphicsLayer {
                    if (held) { translationX = dragOffset.x; translationY = dragOffset.y }
                    scaleX = lift; scaleY = lift
                },
        )
    }

    DockFrame(
        expand = 1f,
        handleTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
        handleLabel = null,
        onHandle = null,
        rowTwoOnTop = dragging?.let { slotOf(it) >= DockOrder.ROW_ONE } == true,
        modifier = modifier
            .onGloballyPositioned { frameOrigin = it.positionInRoot() }
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { at ->
                        val point = at + frameOrigin
                        val hit = slots.value.entries.firstOrNull { it.value.contains(point) }?.key
                        if (hit != null) {
                            dragging = working[hit]
                            dragOffset = Offset.Zero
                            Haptics.pickup()
                        }
                    },
                    onDrag = { change, amount ->
                        val held = dragging ?: return@detectDragGesturesAfterLongPress
                        change.consume()
                        dragOffset += amount
                        val from = working.indexOf(held)
                        val home = slots.value[from] ?: return@detectDragGesturesAfterLongPress
                        val centre = home.center + dragOffset
                        val to = slots.value.entries.firstOrNull { it.key != from && it.value.contains(centre) }?.key
                        if (to != null) {
                            val target = slots.value.getValue(to)
                            working = working.toMutableList().also { it[from] = it[to]; it[to] = held }
                            // The held item now belongs to the other slot; keep it under the finger.
                            dragOffset += home.center - target.center
                            Haptics.tick()
                        }
                    },
                    onDragEnd = { dragging = null; dragOffset = Offset.Zero; latestOnReorder(working) },
                    onDragCancel = { dragging = null; dragOffset = Offset.Zero; latestOnReorder(working) },
                )
            },
        rowTwo = { for (i in DockOrder.ROW_ONE until working.size) Slot(i) },
        rowOne = {
            Slot(0); Slot(1)
            if (!AppLook.classic) Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                AddButton(open = false, onClick = null)
            }
            for (i in 2 until DockOrder.ROW_ONE) Slot(i)
        },
    )
}

/** The pill itself: handle, the row that pulls up, and the row that stays. */
@Composable
private fun DockFrame(
    expand: Float,
    handleTint: Color,
    handleLabel: String?,
    onHandle: (() -> Unit)?,
    modifier: Modifier = Modifier,
    rowTwoOnTop: Boolean = false,
    rowTwo: @Composable RowScope.() -> Unit,
    rowOne: @Composable RowScope.() -> Unit,
) {
    val tint by animateColorAsState(handleTint, label = "handleTint")
    Surface(
        modifier = modifier.fillMaxWidth().raised(DockShape),
        shape = DockShape,
        color = MaterialTheme.colorScheme.surface,
        border = if (AppLook.classic) null else cardBorder(),
    ) {
        val hairline = MaterialTheme.colorScheme.outline
        Column(
            modifier = if (AppLook.classic) Modifier
                .drawBehind { drawRect(hairline, size = Size(size.width, 1.dp.toPx())) }
                .windowInsetsPadding(WindowInsets.navigationBars)
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 560.dp)
                .padding(start = 6.dp, end = 6.dp, bottom = DockInnerBottom)
            else Modifier.padding(start = 6.dp, end = 6.dp, bottom = DockInnerBottom),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HandleHeight)
                    .then(
                        if (onHandle != null && handleLabel != null) Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onHandle,
                            )
                            .semantics { contentDescription = handleLabel; role = Role.Button }
                        else Modifier
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(width = 30.dp, height = 4.dp).background(tint, Ui.control))
            }
            Row(
                modifier = Modifier
                    .zIndex(if (rowTwoOnTop) 1f else 0f)
                    .then(if (expand < 1f) Modifier.clipToBounds() else Modifier)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        // A spring may run a hair past either end; the row itself never does.
                        val shown = (placeable.height * expand.coerceIn(0f, 1f)).roundToInt()
                        layout(placeable.width, shown) { placeable.place(0, 0) }
                    }
                    .fillMaxWidth()
                    .height(RowHeight),
                verticalAlignment = Alignment.CenterVertically,
                content = rowTwo,
            )
            Row(
                modifier = Modifier.fillMaxWidth().height(RowHeight),
                verticalAlignment = Alignment.CenterVertically,
                content = rowOne,
            )
        }
    }
}

@Composable
private fun DockItem(dest: Dest, selected: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val classic = AppLook.classic
    // The page in view is marked by a soft pill behind its icon and label, and by its colour.
    val pill by animateColorAsState(
        when {
            !selected -> Color.Transparent
            classic -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        },
        label = "dockPill",
    )
    val tint by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "dockTint",
    )
    val grow by animateFloatAsState(
        if (selected) 1f else 0.8f, spring(dampingRatio = 0.7f, stiffness = 500f), label = "dockPillGrow",
    )
    Box(
        modifier = modifier
            .height(RowHeight)
            .then(
                if (onClick != null) Modifier
                    .bounceOnClick(0.92f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { if (!selected) Sfx.play(SoundEvent.NAV); onClick() },
                    )
                    .semantics { this.selected = selected; role = Role.Tab }
                else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        // The pill holds the icon and its label together, and keeps clear of its neighbours.
        if (!classic) Box(
            Modifier
                .size(width = 62.dp, height = 48.dp)
                .graphicsLayer { scaleX = grow; scaleY = grow }
                .background(pill, RoundedCornerShape(18.dp)),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // In the classic look the pill is behind the icon alone.
            if (classic) Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(width = 52.dp, height = 28.dp)
                        .graphicsLayer { scaleX = grow; scaleY = grow }
                        .background(pill, Ui.control),
                )
                Icon(AppIcons.resolve(dest.iconName), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            } else Icon(
                if (selected) AppIcons.resolve(dest.iconName) else AppIcons.resolveOutlined(dest.iconName),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                dest.label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = if (classic) 11.sp else 10.5.sp,
                lineHeight = 13.sp,
                color = if (classic && selected) MaterialTheme.colorScheme.onSurface else tint,
                fontWeight = when {
                    !selected -> FontWeight.Medium
                    classic -> FontWeight.Bold
                    else -> FontWeight.SemiBold
                },
                maxLines = 1,
                overflow = TextOverflow.Clip,
                softWrap = false,
            )
        }
    }
}

/** The add button; its plus turns to a cross while the arc is open. */
@Composable
private fun AddButton(open: Boolean, onClick: (() -> Unit)?) {
    val turn by animateFloatAsState(
        if (open) 45f else 0f, spring(dampingRatio = 0.6f, stiffness = 380f), label = "addTurn",
    )
    val classic = AppLook.classic
    val shape = if (classic) RoundedCornerShape(16.dp) else Ui.round
    Surface(
        modifier = Modifier
            .size(if (classic) SquareAdd else 48.dp)
            // The one thing that floats in the classic look, so the one thing with a shadow.
            .then(if (classic && onClick != null) Modifier.shadow(5.dp, shape) else Modifier.raised(shape, 5.dp))
            .then(
                if (onClick != null) Modifier.bounceOnClick(0.88f).clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { Sfx.play(SoundEvent.SHEET_OPEN); onClick() },
                ) else Modifier
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.accentFill,
        contentColor = MaterialTheme.colorScheme.onAccentFill,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                AppIcons.resolve("plus"),
                contentDescription = if (open) "Close" else "Create",
                modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = turn },
            )
        }
    }
}

/**
 * The classic look's things to create: a short list that rises out of the add button, nearest
 * the thumb first, each with its name beside it.
 */
@Composable
private fun CreateList(open: Boolean, reduced: Boolean, onPick: (Create) -> Unit) {
    val items = Create.entries
    val progress = remember { items.map { Animatable(0f) } }
    LaunchedEffect(open) {
        items.indices.forEach { i ->
            launch {
                if (reduced) { progress[i].snapTo(if (open) 1f else 0f); return@launch }
                if (open) delay((items.lastIndex - i) * 32L)
                progress[i].animateTo(if (open) 1f else 0f, spring(dampingRatio = if (open) 0.75f else 1f, stiffness = if (open) 480f else 900f))
            }
        }
    }
    Column(horizontalAlignment = Alignment.End) {
        items.forEachIndexed { i, create ->
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        val p = progress[i].value
                        alpha = p.coerceIn(0f, 1f)
                        translationY = (1f - p) * 24.dp.toPx()
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = if (create == Create.Journal) "New journal entry" else "New ${create.label.lowercase()}",
                        role = Role.Button,
                        onClick = { onPick(create) },
                    )
                    // The discs stand centred over the square below them.
                    .padding(end = (SquareAdd - 44.dp) / 2, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(create.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.width(12.dp))
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = Ui.round,
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    border = pillBorder(),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.resolve(create.iconName), contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

/**
 * Five paper discs that spring out of the add button along an arc, one after another, and
 * fold back into it.
 */
@Composable
private fun CreateArc(open: Boolean, reduced: Boolean, onPick: (Create) -> Unit) {
    val density = LocalDensity.current
    val navInset = WindowInsets.navigationBars.getBottom(density)
    val items = Create.entries
    val progress = remember { items.map { Animatable(0f) } }
    LaunchedEffect(open) {
        items.indices.forEach { i ->
            launch {
                if (reduced) { progress[i].snapTo(if (open) 1f else 0f); return@launch }
                // Out from the middle on the way up, all together on the way back.
                if (open) delay(kotlin.math.abs(i - items.size / 2) * 45L)
                progress[i].animateTo(
                    if (open) 1f else 0f,
                    if (open) spring(dampingRatio = 0.62f, stiffness = 360f) else spring(stiffness = 700f),
                )
            }
        }
    }
    val radius = 132.dp
    val disc = 50.dp
    val itemHeight = 72.dp
    // Heights above the bottom of the screen: the add button's centre, where the discs come
    // from, and the centre of the arc, which sits clear of the top of the dock.
    val plusCentre = with(density) { (DockOuterBottom + DockInnerBottom + RowHeight / 2).toPx() } + navInset
    val arcCentre = with(density) { (DockOuterBottom + DockInnerBottom + RowHeight + HandleHeight + 18.dp).toPx() } + navInset
    Box(modifier = Modifier.fillMaxSize()) {
        items.forEachIndexed { i, create ->
            // Spread from 18 degrees above the horizon on the left round to the same on the right.
            val angle = Math.toRadians(162.0 - i * 36.0)
            val p = progress[i].value
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(76.dp)
                    .height(itemHeight)
                    .offset {
                        val x = cos(angle) * radius.toPx() * p
                        val up = plusCentre + (arcCentre + sin(angle) * radius.toPx() - plusCentre) * p
                        IntOffset(x.roundToInt(), -(up - (itemHeight - disc / 2).toPx()).roundToInt())
                    }
                    .graphicsLayer {
                        alpha = p.coerceIn(0f, 1f)
                        scaleX = 0.5f + 0.5f * p; scaleY = 0.5f + 0.5f * p
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = if (create == Create.Journal) "New journal entry" else "New ${create.label.lowercase()}",
                        role = Role.Button,
                        onClick = { onPick(create) },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.size(disc).raised(Ui.round, 6.dp),
                    shape = Ui.round,
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = cardBorder(),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.resolveOutlined(create.iconName), null, Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    create.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}
