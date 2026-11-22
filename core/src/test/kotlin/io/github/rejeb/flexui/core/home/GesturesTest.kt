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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GesturesTest {
    // Positions as fractions of a 1080 × 2400 screen; 100 px is the shortest swipe.
    private fun classify(sx: Float, sy: Float, ex: Float, ey: Float, layout: PanelLayout = PanelLayout.TILES) =
        Gestures.classify(sx * 1080, sy * 2400, ex * 1080, ey * 2400, 1080f, 2400f, layout, 100f)

    @Test fun shortDragIsNothing() = assertNull(classify(0.5f, 0.1f, 0.5f, 0.12f))
    @Test fun downFromTopHalfOpensPanel() = assertEquals(Swipe.Down(null), classify(0.5f, 0.1f, 0.5f, 0.4f))
    @Test fun downFromBottomHalfIsNothing() = assertNull(classify(0.5f, 0.7f, 0.5f, 0.95f))
    @Test fun sidesPicksTheHalf() {
        assertEquals(Swipe.Down(PanelSide.LEFT), classify(0.2f, 0.1f, 0.2f, 0.4f, PanelLayout.SIDES))
        assertEquals(Swipe.Down(PanelSide.RIGHT), classify(0.8f, 0.1f, 0.8f, 0.4f, PanelLayout.SIDES))
    }
    @Test fun upAndSideways() {
        assertEquals(Swipe.Up, classify(0.5f, 0.8f, 0.5f, 0.4f)); assertEquals(Swipe.Left, classify(0.8f, 0.5f, 0.2f, 0.5f))
        assertEquals(Swipe.Right, classify(0.2f, 0.5f, 0.8f, 0.5f))
    }
    @Test fun mostlyVerticalWins() = assertEquals(Swipe.Up, classify(0.5f, 0.8f, 0.6f, 0.4f))

    // ---- The strip over the status bar, in any app: only a swipe down opens the panel ----
    private fun fromTop(sx: Float, ex: Float, ey: Float, layout: PanelLayout = PanelLayout.TILES) =
        Gestures.fromTop(sx * 1080, 30f, ex * 1080, ey * 2400, 1080f, 2400f, layout, 100f)

    @Test fun fromTopDownOnly() {
        assertEquals(Swipe.Down(null), fromTop(0.5f, 0.5f, 0.1f))
        assertNull(fromTop(0.5f, 0.5f, 0.02f)); assertNull(fromTop(0.2f, 0.8f, 0.03f))
    }
    @Test fun fromTopSidesHalves() {
        assertEquals(Swipe.Down(PanelSide.LEFT), fromTop(0.2f, 0.2f, 0.1f, PanelLayout.SIDES))
        assertEquals(Swipe.Down(PanelSide.RIGHT), fromTop(0.8f, 0.8f, 0.1f, PanelLayout.SIDES))
    }
}
