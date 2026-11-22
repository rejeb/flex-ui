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

package io.github.rejeb.flexui.panel.everywhere

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.view.View
import io.github.rejeb.flexui.core.home.Gestures
import io.github.rejeb.flexui.core.home.PanelSide
import io.github.rejeb.flexui.core.settings.PanelLayout

/**
 * The invisible strip over the status bar: a swipe down on it opens the panel ([onOpen], once per touch, as soon as
 * the drag is long enough). A quick swipe is usually taken by the phone for its own menu: the strip then gets a
 * cancel, and [onTaken] opens Flex UI's panel in its place. A plain tap does nothing.
 */
@SuppressLint("ViewConstructor")
internal class StripView(
    context: Context,
    private val layout: () -> PanelLayout,
    private val onOpen: (PanelSide?) -> Unit,
    private val onTaken: (PanelSide?) -> Unit,
) : View(context) {
    private val minDistance = MIN_SWIPE_DP * resources.displayMetrics.density
    private var startX = 0f
    private var startY = 0f
    private var opened = false

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.rawX; startY = event.rawY; opened = false
            }
            MotionEvent.ACTION_CANCEL -> {
                // A quick swipe: the phone took it for its own menu. Flex UI's panel opens in its place.
                if (!opened) { opened = true; onTaken(sideOf(startX)) }
            }
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> if (!opened) {
                val m = resources.displayMetrics
                Gestures.fromTop(startX, startY, event.rawX, event.rawY, m.widthPixels.toFloat(), m.heightPixels.toFloat(), layout(), minDistance)
                    ?.let { opened = true; onOpen(it.side) }
            }
        }
        return true
    }

    /** The side a touch at [x] is on, for the Two sides layout only. */
    private fun sideOf(x: Float): PanelSide? =
        if (layout() != PanelLayout.SIDES) null else if (x < resources.displayMetrics.widthPixels / 2f) PanelSide.LEFT else PanelSide.RIGHT

    private companion object { const val MIN_SWIPE_DP = 24f }
}
