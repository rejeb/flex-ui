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

package io.github.rejeb.flexui.panel

import androidx.compose.ui.graphics.Color
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** The media controls read in every theme: Glass's white accent made the play glyph and the cover's note white on white (final review). */
class MediaColoursTest {
    @Test fun playGlyphReadsOnItsFillInEveryTheme() = Style.entries.forEach { s ->
        val (fill, glyph) = mediaPlayColours(Styles.tokens(s, false))
        val f = fill.over(0xFF808080.toInt()); val g = glyph.over(f)
        assertTrue("$s: glyph %08X on %08X".format(g, f), contrast(g, f) >= 3.0)
    }

    // Big Board's cover is an outline; the others are filled, and the note reads on both ends of the fill.
    @Test fun coverNoteReadsInEveryTheme() = Style.entries.filter { it != Style.BOARD }.forEach { s ->
        val (fill, note) = mediaCover(Styles.tokens(s, false))
        fill.forEach { stop ->
            val f = stop.over(0xFF808080.toInt()); val n = note.over(f)
            assertTrue("$s: note %08X on %08X".format(n, f), contrast(n, f) >= 3.0)
        }
    }

    private fun Color.over(under: Int): Int {
        fun mix(c: Float, shift: Int) = (c * 255 * alpha + (under shr shift and 0xFF) * (1 - alpha)).roundToInt()
        return (0xFF shl 24) or (mix(red, 16) shl 16) or (mix(green, 8) shl 8) or mix(blue, 0)
    }
    private fun luminance(argb: Int): Double {
        fun ch(shift: Int) = (argb shr shift and 0xFF) / 255.0
        fun lin(c: Double) = if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        return 0.2126 * lin(ch(16)) + 0.7152 * lin(ch(8)) + 0.0722 * lin(ch(0))
    }
    private fun contrast(a: Int, b: Int): Double { val (la, lb) = luminance(a) to luminance(b); return (max(la, lb) + 0.05) / (min(la, lb) + 0.05) }
}
