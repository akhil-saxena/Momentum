package com.momentum.app.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridItemInfo
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.toOffset

/**
 * Press-and-hold then drag to reorder the cards of a lazy grid.
 *
 * Holding a card picks it up; dragging it over another swaps their places through [onMove]
 * as it goes; letting go calls [onDrop]. A hold released without moving is not a reorder, and
 * is reported through [onHold] so the card can still open its menu.
 *
 * Holding the card near the top or bottom edge scrolls the grid, faster the nearer the edge,
 * so a card can be carried past what is on screen.
 */
class ReorderState internal constructor(
    private val grid: LazyStaggeredGridState,
    private val scope: CoroutineScope,
    private val slop: Float,
    /** Depth of the strip at the top and bottom edges that scrolls the grid, in pixels. */
    private val edgeZone: Float,
    /** Most the grid scrolls in one frame, at the very edge, in pixels. */
    private val maxStep: Float,
    private val canDrag: (Any) -> Boolean,
    private val canStartAt: (xInCard: Float, cardWidth: Int) -> Boolean,
    private val onMove: (from: Any, to: Any) -> Unit,
    private val onDrop: () -> Unit,
    private val onHold: (Any) -> Unit,
) {
    /** Key of the card being dragged, or null. */
    var draggingKey by mutableStateOf<Any?>(null)
        private set

    private var dragged by mutableStateOf(Offset.Zero)
    private var startOffset = IntOffset.Zero
    private var moved = false

    /** Where the finger is, within the grid, and how tall the grid is. */
    private var pointerY = 0f
    private var viewportHeight = 0
    private var scrolling: Job? = null

    private fun item(key: Any?): LazyStaggeredGridItemInfo? =
        grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    private fun LazyStaggeredGridItemInfo.contains(point: Offset): Boolean =
        point.x >= offset.x && point.x <= offset.x + size.width &&
            point.y >= offset.y && point.y <= offset.y + size.height

    /**
     * How far to draw the dragged card from where the grid has laid it out, so it stays
     * under the finger while the cards around it change places.
     */
    val translation: Offset
        get() {
            val current = item(draggingKey) ?: return Offset.Zero
            return dragged + (startOffset - current.offset).toOffset()
        }

    internal fun start(at: Offset, height: Int) {
        val hit = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.contains(at) && canDrag(it.key) } ?: return
        // Part of a card may keep its own hold gesture, as a habit's check does.
        if (!canStartAt(at.x - hit.offset.x, hit.size.width)) return
        draggingKey = hit.key
        startOffset = hit.offset
        dragged = Offset.Zero
        moved = false
        pointerY = at.y
        viewportHeight = height
        scrolling = scope.launch { scrollNearEdges() }
    }

    internal fun drag(by: Offset, at: Offset) {
        pointerY = at.y
        dragged += by
        if (dragged.getDistance() > slop) moved = true
        swapIfOver()
    }

    /**
     * While a card is held in the strip at the top or bottom edge, scrolls the grid a little
     * each frame. The card's own slot scrolls with the grid, so [translation] grows by the
     * same amount and the card stays under the finger; swapping as it goes keeps that slot
     * near the finger and on screen.
     */
    private suspend fun scrollNearEdges() {
        while (true) {
            withFrameNanos { }
            if (draggingKey == null) return
            // Only once the card has been moved, so a plain hold near an edge scrolls nothing.
            if (!moved) continue
            val intoTop = (edgeZone - pointerY).coerceIn(0f, edgeZone)
            val intoBottom = (pointerY - (viewportHeight - edgeZone)).coerceIn(0f, edgeZone)
            val step = (intoBottom - intoTop) / edgeZone * maxStep
            if (step == 0f) continue
            if (grid.scrollBy(step) != 0f) swapIfOver()
        }
    }

    /** Swaps the dragged card with the one its centre is over, if any. */
    private fun swapIfOver() {
        val key = draggingKey ?: return
        val current = item(key) ?: return
        val centre = current.offset.toOffset() + translation +
            Offset(current.size.width / 2f, current.size.height / 2f)
        val over = grid.layoutInfo.visibleItemsInfo.firstOrNull {
            it.key != key && canDrag(it.key) && it.contains(centre)
        } ?: return
        // A lazy grid keeps its place by following the first card on screen. If that card is
        // one of the two changing places the grid would jump after it, so hold the scroll
        // position where it is, by position, before the swap.
        grid.requestScrollToItem(grid.firstVisibleItemIndex, grid.firstVisibleItemScrollOffset)
        onMove(key, over.key)
    }

    internal fun end() {
        scrolling?.cancel()
        scrolling = null
        val key = draggingKey ?: return
        draggingKey = null
        dragged = Offset.Zero
        if (moved) onDrop() else onHold(key)
    }
}

/**
 * @param canDrag whether the item with this key can be picked up or swapped with
 * @param canStartAt whether a hold at this distance from a card's left edge may pick it up;
 *   lets part of a card keep a hold gesture of its own
 * @param onMove swap two items, by key, in the list being shown
 * @param onDrop the drag ended after moving; save the new order
 * @param onHold a hold ended without moving
 */
@Composable
fun rememberReorderState(
    grid: LazyStaggeredGridState,
    canDrag: (Any) -> Boolean,
    onMove: (from: Any, to: Any) -> Unit,
    onDrop: () -> Unit,
    onHold: (Any) -> Unit,
    canStartAt: (xInCard: Float, cardWidth: Int) -> Boolean = { _, _ -> true },
): ReorderState {
    val slop = LocalViewConfiguration.current.touchSlop
    val scope = rememberCoroutineScope()
    val (edgeZone, maxStep) = with(LocalDensity.current) { 72.dp.toPx() to 14.dp.toPx() }
    val can by rememberUpdatedState(canDrag)
    val move by rememberUpdatedState(onMove)
    val drop by rememberUpdatedState(onDrop)
    val hold by rememberUpdatedState(onHold)
    val startAt by rememberUpdatedState(canStartAt)
    return remember(grid) {
        ReorderState(grid, scope, slop, edgeZone, maxStep, { can(it) }, { x, w -> startAt(x, w) }, { a, b -> move(a, b) }, { drop() }, { hold(it) })
    }
}

/**
 * Put on the grid itself: turns a press-and-hold on a card into a reorder drag.
 *
 * The gesture is read on the way down to the cards, ahead of the grid's own scrolling and
 * the cards' swipes, which would otherwise take the finger as soon as it moved. Nothing is
 * consumed until the hold has lasted, so taps, scrolls and swipes work as before.
 */
fun Modifier.reorderable(state: ReorderState): Modifier = pointerInput(state) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        // Wait out the hold; lifting or moving first means this is some other gesture.
        val held = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                if (!change.pressed) return@withTimeoutOrNull false
                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    return@withTimeoutOrNull false
                }
            }
            @Suppress("UNREACHABLE_CODE")
            false
        } == null
        if (!held) return@awaitEachGesture

        state.start(down.position, size.height)
        if (state.draggingKey == null) return@awaitEachGesture
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    change.consume()
                    break
                }
                state.drag(change.positionChange(), change.position)
                change.consume()
            }
        } finally {
            state.end()
        }
    }
}
