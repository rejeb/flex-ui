/*
 * Copyright 2026 rbenrejeb
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.rejeb.flexui.home

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.apps.AppEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** A drag's drop, as indexes of the home cells: on [cell] (a swap), or [Between] cells `gap - 1` and `gap` (a shift). */
sealed interface Drop {
    data class On(val cell: Int) : Drop
    data class Between(val gap: Int) : Drop
}

/** This much of a cell's width, on each side, is "between" it and its neighbour rather than on its app. */
private const val BETWEEN = 0.25f

/**
 * Where a finger at [x] of a cell's width (0 its left side, 1 its right) drops on cell [cell]: the outer quarters are
 * between it and the cell before or after it, the middle is on it.
 */
internal fun dropAt(cell: Int, x: Float): Drop = when {
    x < BETWEEN -> Drop.Between(cell)
    x > 1 - BETWEEN -> Drop.Between(cell + 1)
    else -> Drop.On(cell)
}

/** The home drag in progress: the app, and the finger in the pages' coordinates. */
internal data class Dragging(val entry: AppEntry, val at: Offset)

/** Holding a dragged app this close to the left or right side for [EDGE_HOLD_MS] turns the page. */
private val EDGE = 32.dp
private const val EDGE_HOLD_MS = 600L

/**
 * The home drag, on the pages: hold an app still for a long press (its popup opens), then move it; let go on an
 * app, the two swap; between two apps, it goes there and the others shift (see [dropAt]). Held at the left or right side, it turns the page, and keeps turning
 * while held. The moves are taken before the pages and the app see them, so the pages don't swipe meanwhile.
 *
 * It sits above the pager rather than in a page, because the pager drops pages that leave the screen, and a
 * gesture on a dropped page ends. [state] and [actions] are read live; [onDragging] follows the app, then null.
 */
internal fun Modifier.dragToMove(
    enabled: Boolean,
    pager: PagerState,
    scope: CoroutineScope,
    state: () -> HomeUiState,
    actions: () -> HomeActions,
    onDragging: (Dragging?) -> Unit,
): Modifier = if (!enabled) this else pointerInput(pager) {
    val padX = PAGE_PADDING_X.toPx()
    val padY = PAGE_PADDING_Y.toPx()
    val edge = EDGE.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val grid = state().grid
        val cellWidth = (size.width - 2 * padX) / grid.cols
        val colAt = { p: Offset -> ((p.x - padX) / cellWidth).coerceIn(0f, grid.cols - 0.001f) }
        val cellAt = { p: Offset ->
            val row = ((p.y - padY) / ((size.height - 2 * padY) / grid.rows)).toInt().coerceIn(0, grid.rows - 1)
            row * grid.cols + colAt(p).toInt()
        }
        val entry = state().pages.getOrNull(pager.currentPage)?.getOrNull(cellAt(down.position)) ?: return@awaitEachGesture
        val slop = viewConfiguration.touchSlop
        val far = { c: PointerInputChange -> (c.position - down.position).getDistance() > slop }
        // Let go or moved before the long press: a tap or a swipe, not a drag.
        val endedEarly = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            do {
                val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
            } while (c.pressed && !far(c))
        }
        if (endedEarly != null) return@awaitEachGesture

        var moving = false
        var side = 0 // -1 left, 1 right, 0 neither
        var sideSince = 0L
        var now = down.uptimeMillis
        val turn = {
            val target = pager.currentPage + side
            if (target in 0 until pager.pageCount) scope.launch { pager.animateScrollToPage(target) }
            sideSince = now
        }
        try {
            while (true) {
                val event = if (moving && side != 0) {
                    withTimeoutOrNull((EDGE_HOLD_MS - (now - sideSince)).coerceAtLeast(1)) { awaitPointerEvent(PointerEventPass.Initial) }
                } else {
                    awaitPointerEvent(PointerEventPass.Initial)
                }
                if (event == null) { // held still at the side
                    now = sideSince + EDGE_HOLD_MS
                    turn()
                    continue
                }
                val c = event.changes.firstOrNull { it.id == down.id } ?: break
                now = c.uptimeMillis
                if (!moving && far(c)) {
                    if (!actions().onDragStart(entry.key)) break // a long press beside the app, not on it
                    moving = true
                }
                if (!moving) {
                    if (!c.pressed) break
                    continue
                }
                c.consume()
                onDragging(Dragging(entry, c.position))
                val at = when {
                    c.position.x < edge -> -1
                    c.position.x > size.width - edge -> 1
                    else -> 0
                }
                if (at != side) { side = at; sideSince = now } else if (side != 0 && now - sideSince >= EDGE_HOLD_MS) turn()
                if (!c.pressed) {
                    // Past the last app of the last page means after it, with empty cells before it.
                    val col = colAt(c.position)
                    actions().onDrop(entry.key, dropAt(pager.currentPage * grid.size + cellAt(c.position), col - col.toInt()))
                    break
                }
            }
        } finally {
            onDragging(null)
        }
    }
}

/** The dragged app, following the finger over the pages; TalkBack doesn't see this copy. */
@Composable
internal fun DraggedApp(dragging: Dragging, state: HomeUiState, width: Dp, height: Dp) {
    val cellWidth = (width - PAGE_PADDING_X * 2) / state.grid.cols
    val cellHeight = (height - PAGE_PADDING_Y * 2) / state.grid.rows
    Box(
        Modifier.offset { IntOffset((dragging.at.x - cellWidth.toPx() / 2).roundToInt(), (dragging.at.y - cellHeight.toPx() / 2).roundToInt()) }
            .size(cellWidth, cellHeight).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) { AppCell(dragging.entry, state, {}, null, iconSize = iconSizeFor(cellWidth, cellHeight) * 1.1f) }
}
