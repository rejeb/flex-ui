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

package io.github.rejeb.flexui.core.home

import io.github.rejeb.flexui.core.settings.PanelLayout
import kotlin.math.abs
import kotlin.math.hypot

/** A swipe on the bare home screen. Left and Right are the finger's direction. */
sealed interface Swipe {
    data object Up : Swipe

    /** [side] is the half it started in, for the Two sides panel layout only. */
    data class Down(val side: PanelSide?) : Swipe
    data object Left : Swipe
    data object Right : Swipe
}

object Gestures {
    /**
     * The swipe from start to end on a [width] × [height] screen, or null: shorter than [minDistance], or a swipe
     * down that starts in the bottom half (the panel opens from the top half only). The longer axis wins.
     */
    fun classify(
        startX: Float, startY: Float, endX: Float, endY: Float,
        width: Float, height: Float, layout: PanelLayout, minDistance: Float,
    ): Swipe? {
        val dx = endX - startX
        val dy = endY - startY
        if (hypot(dx, dy) < minDistance) return null
        return when {
            abs(dy) >= abs(dx) && dy < 0 -> Swipe.Up
            abs(dy) >= abs(dx) -> when {
                startY >= height / 2 -> null
                layout == PanelLayout.SIDES -> Swipe.Down(if (startX < width / 2) PanelSide.LEFT else PanelSide.RIGHT)
                else -> Swipe.Down(null)
            }
            dx < 0 -> Swipe.Left
            else -> Swipe.Right
        }
    }

    /** A drag starting on the strip over the status bar, in any app: only a swipe down counts (it opens the panel). */
    fun fromTop(
        startX: Float, startY: Float, endX: Float, endY: Float,
        width: Float, height: Float, layout: PanelLayout, minDistance: Float,
    ): Swipe.Down? = classify(startX, startY, endX, endY, width, height, layout, minDistance) as? Swipe.Down
}
