package com.momentum.app.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
 */
class ReorderState internal constructor(
    private val grid: LazyStaggeredGridState,
    private val slop: Float,
    private val canDrag: (Any) -> Boolean,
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

    internal fun start(at: Offset) {
        val hit = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.contains(at) && canDrag(it.key) } ?: return
        draggingKey = hit.key
        startOffset = hit.offset
        dragged = Offset.Zero
        moved = false
    }

    internal fun drag(by: Offset) {
        val key = draggingKey ?: return
        dragged += by
        if (dragged.getDistance() > slop) moved = true
        val current = item(key) ?: return
        val centre = current.offset.toOffset() + translation +
            Offset(current.size.width / 2f, current.size.height / 2f)
        val over = grid.layoutInfo.visibleItemsInfo.firstOrNull {
            it.key != key && canDrag(it.key) && it.contains(centre)
        } ?: return
        onMove(key, over.key)
    }

    internal fun end() {
        val key = draggingKey ?: return
        draggingKey = null
        dragged = Offset.Zero
        if (moved) onDrop() else onHold(key)
    }
}

/**
 * @param canDrag whether the item with this key can be picked up or swapped with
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
): ReorderState {
    val slop = LocalViewConfiguration.current.touchSlop
    val can by rememberUpdatedState(canDrag)
    val move by rememberUpdatedState(onMove)
    val drop by rememberUpdatedState(onDrop)
    val hold by rememberUpdatedState(onHold)
    return remember(grid) {
        ReorderState(grid, slop, { can(it) }, { a, b -> move(a, b) }, { drop() }, { hold(it) })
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

        state.start(down.position)
        if (state.draggingKey == null) return@awaitEachGesture
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    change.consume()
                    break
                }
                state.drag(change.positionChange())
                change.consume()
            }
        } finally {
            state.end()
        }
    }
}
