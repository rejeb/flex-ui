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
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.home.Gestures
import io.github.rejeb.flexui.core.home.Swipe
import io.github.rejeb.flexui.core.settings.PanelLayout
import kotlin.math.abs

/** The shortest swipe that counts. */
private val MIN_SWIPE = 48.dp

/**
 * Swipes up and down on the bare home screen, read from the first finger and classified on release. A swipe that
 * goes sideways first is left to the pages (they follow the finger); once a swipe goes up or down it is taken
 * before the apps underneath see it, so it never launches the app it started on. Android keeps the swipes that
 * start on its navigation bar.
 *
 * A press held past the long-press timeout before it moves is left alone: it is a long press, maybe a drag.
 *
 * While [paused] (a layer is open) it lets everything through. It stays attached meanwhile: taking a pointer
 * modifier off the screen cancels every gesture under it, such as the drag that a long press just started.
 */
internal fun Modifier.homeGestures(layout: PanelLayout, paused: () -> Boolean, onSwipe: (Swipe) -> Unit): Modifier = pointerInput(layout, onSwipe) {
    val minDistance = MIN_SWIPE.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (paused()) return@awaitEachGesture
        var vertical = false
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            if (!change.pressed) {
                if (vertical) {
                    change.consume()
                    val start = down.position
                    val end = change.position
                    Gestures.classify(start.x, start.y, end.x, end.y, size.width.toFloat(), size.height.toFloat(), layout, minDistance)?.let(onSwipe)
                }
                return@awaitEachGesture
            }
            val moved = change.position - down.position
            if (!vertical) {
                // Held still past a long press: the app's popup or My order's drag, not a swipe.
                if (change.uptimeMillis - down.uptimeMillis > viewConfiguration.longPressTimeoutMillis) return@awaitEachGesture
                if (abs(moved.x) > viewConfiguration.touchSlop && abs(moved.x) > abs(moved.y)) return@awaitEachGesture
                if (abs(moved.y) > viewConfiguration.touchSlop) vertical = true
            }
            if (vertical) change.consume()
        }
    }
}
