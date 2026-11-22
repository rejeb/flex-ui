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

package io.github.rejeb.flexui.core.style

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tonal's palette from one seed colour: values computed from the prototype's `FX.tonal` (halves rounded up, as browsers do). */
class TonalPaletteTest {
    @Test fun lightFromTheDefaultSeed() = with(TonalPalette.from(0xFF3A6EA5.toInt(), dark = false)) {
        assertEquals(0xFF325F8F.toInt(), accent); assertEquals(0xFFF1F5F9.toInt(), surface)
        assertEquals(0xFF191E24.toInt(), fg); assertEquals(0xFFBFD3E8.toInt(), surface3); assertFalse(dark)
    }

    // Dark mirrors each lightness (12 % → 88 %, 96 % → 4 %).
    @Test fun darkMirrorsTheLightness() = with(TonalPalette.from(0xFF3A6EA5.toInt(), dark = true)) {
        assertEquals(0xFF709DCD.toInt(), accent); assertEquals(0xFF060A0E.toInt(), surface); assertEquals(0xFFDBE0E6.toInt(), fg); assertTrue(dark)
    }

    // Saturation 0 is clamped up to 18: a grey wallpaper still gets a (hue 0) tint.
    @Test fun greyStillGetsATint() = assertEquals(0xFF724F4F.toInt(), TonalPalette.from(0xFF808080.toInt(), false).accent)

    @Test fun badgesAreThePrototypesRed() = with(TonalPalette.from(0xFF3A6EA5.toInt(), false)) { assertEquals(0xFFD93025.toInt() to 0xFFFFFFFF.toInt(), badge to badgeInk) }
}
