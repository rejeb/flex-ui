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

package io.github.rejeb.flexui.core.apps

import org.junit.Assert.assertTrue
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** An app's own drawing, lifted off its background, for icons without Android's single-colour glyph. */
class GlyphMaskTest {
    private val white = 0xFFFFFFFF.toInt()
    private val blue = 0xFF1060E0.toInt()

    /** A [size]² icon of [bg] with a [fg] square from [from] to [to] (exclusive). */
    private fun icon(size: Int, bg: Int, fg: Int, from: Int, to: Int) = IntArray(size * size) { i ->
        val x = i % size; val y = i / size
        if (x in from until to && y in from until to) fg else bg
    }

    @Test fun logoIsOpaqueBackgroundIsClear() {
        val m = GlyphMask.alpha(icon(20, white, blue, 5, 15), 20)
        assertNotNull(m); m!!
        assertEquals(255, m[10 * 20 + 10]); assertEquals(0, m[1 * 20 + 1]); assertEquals(0, m[19 * 20 + 10])
    }

    // Transparent corners (a shape cut out of the icon) are background too, and stay clear.
    @Test fun transparentStaysClear() {
        val px = icon(20, white, blue, 5, 15).also { it[0] = 0 }
        assertEquals(0, GlyphMask.alpha(px, 20)!![0])
    }

    // A plain square (or a logo the background's colour) has no drawing to lift: the caller keeps the colour icon.
    @Test fun noDrawingGivesNull() = assertNull(GlyphMask.alpha(IntArray(400) { blue }, 20))

    // Anti-aliased edges become partly see-through, not a hard step.
    @Test fun nearColoursArePartial() {
        val mid = 0xFF8CB0F0.toInt() // halfway between white and blue
        val px = icon(20, white, blue, 5, 15).also { it[4 * 20 + 10] = mid }
        val a = GlyphMask.alpha(px, 20)!![4 * 20 + 10]
        assert(a in 1..254) { "alpha $a" }
    }

    // ---- lift: the drawing in its own colours, for None (owner, 2026-11-28) ----

    @Test fun liftKeepsTheDrawingsColours() {
        val out = GlyphMask.lift(icon(8, white, blue, 2, 6), 8)!!
        assertEquals(blue, out[3 * 8 + 3]); assertEquals(0, out[0] ushr 24)
    }

    // White on green (a chat bubble): alone on a light wallpaper it would vanish, so it takes the green.
    @Test fun lightDrawingTakesTheBackgroundColour() {
        val green = 0xFF2E7D32.toInt()
        val out = GlyphMask.lift(icon(8, green, white, 2, 6), 8)!!
        assertEquals(green, out[3 * 8 + 3]); assertEquals(0, out[0] ushr 24)
    }

    @Test fun nothingToLiftIsNull() = assertNull(GlyphMask.lift(IntArray(64) { blue }, 8))

    // A gradient behind a white mark (a photo-like icon): no plain background to lift it from (final review).
    @Test fun gradientBackgroundHasNothingToLift() {
        val size = 48
        val px = IntArray(size * size) { i ->
            val x = i % size; val y = i / size
            if (x in 18 until 30 && y in 18 until 30) white
            else { val r = 0x40 + (x + y) * 0xA0 / (2 * size); 0xFF000000.toInt() or (r shl 16) or (0x20 shl 8) or (0xFF - r) }
        }
        assertNull(GlyphMask.lift(px, size))
        // Themed icons ask for the same plain background before lifting a glyph's mask; Big Board's tile doesn't.
        assertNull(GlyphMask.alpha(px, size, plain = true)); assertNotNull(GlyphMask.alpha(px, size))
    }

    // A white ring drawn smooth (a chat bubble's outline): its soft edge is white blended into the green, and the
    // whole drawing still takes the green (final review).
    @Test fun antiAliasedWhiteStrokeTakesTheBackgroundColour() {
        val size = 48; val green = 0xFF2E7D32.toInt()
        val px = IntArray(size * size) { i ->
            val dx = i % size - 23.5; val dy = i / size - 23.5
            blend(green, white, (1.5 - abs(sqrt(dx * dx + dy * dy) - 14)).coerceIn(0.0, 1.0))
        }
        assertEquals(green and 0xFFFFFF, GlyphMask.lift(px, size)!![10 * size + 24] and 0xFFFFFF)
    }

    /** [a] with [t] (0..1) of [b] over it, opaque. */
    private fun blend(a: Int, b: Int, t: Double): Int {
        fun ch(s: Int) = ((a shr s and 255) + ((b shr s and 255) - (a shr s and 255)) * t).roundToInt()
        return 0xFF000000.toInt() or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    // On a place known to be dark (Big Board's grid, a dark layer), Normal's None keeps a white drawing white and lifts
    // a dark one into the names' colour: neither vanishes there (final review, plan 6). Elsewhere, as before.
    @Test fun onADarkPlaceWhiteDrawingsStayWhite() {
        val px = icon(48, 0xFF000000.toInt(), white, 18, 30)
        assertEquals(white, GlyphMask.lift(px, 48, onDark = 0xFFE8E8E8.toInt())!![24 * 48 + 24])
        assertEquals(0xFF000000.toInt(), GlyphMask.lift(px, 48)!![24 * 48 + 24])
    }
    @Test fun onADarkPlaceDarkDrawingsTakeTheNamesColour() {
        val names = 0xFFE8E8E8.toInt()
        val px = icon(48, white, 0xFF000000.toInt(), 18, 30)
        assertEquals(names, GlyphMask.lift(px, 48, onDark = names)!![24 * 48 + 24])
        assertEquals(0xFF000000.toInt(), GlyphMask.lift(px, 48)!![24 * 48 + 24])
    }

    // A lifted drawing's soft edge is the drawing's colour at part alpha, not the background's blend into it: no light
    // halo on dark wallpapers (deferred minor, plan 1b).
    @Test fun liftedEdgeLosesTheBackground() {
        val red = 0xFFE02020.toInt(); val size = 16
        val px = IntArray(size * size) { i ->
            val x = i % size; val y = i / size
            when { y !in 5 until 11 -> blue; x in 5 until 11 -> red; x == 11 -> blend(red, blue, 0.5); else -> blue }
        }
        val edge = GlyphMask.lift(px, size)!![8 * size + 11]
        assertEquals("%06X".format(red and 0xFFFFFF), "%06X".format(edge and 0xFFFFFF))
        assertTrue("alpha ${edge ushr 24}", abs((edge ushr 24) - 128) <= 10)
    }
}
