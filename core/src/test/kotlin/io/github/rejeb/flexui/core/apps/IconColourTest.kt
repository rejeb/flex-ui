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

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IconColourTest {
    @Test fun redIsZeroBlueIs240() {
        assertEquals(0f, IconColour.dominantHue(IntArray(100) { 0xFFFF0000.toInt() })!!, 1f)
        assertEquals(240f, IconColour.dominantHue(IntArray(100) { 0xFF0000FF.toInt() })!!, 1f)
    }

    @Test fun greyOrTransparentIsNull() {
        assertNull(IconColour.dominantHue(IntArray(100) { 0xFF808080.toInt() }))
        assertNull(IconColour.dominantHue(IntArray(100) { 0x00FF0000 }))
    }

    @Test fun hueWrapsAroundRed() = assertEquals(
        0f,
        IconColour.dominantHue(IntArray(50) { 0xFFFF0010.toInt() } + IntArray(50) { 0xFFFF1000.toInt() })!!.let { if (it > 180) it - 360 else it },
        3f,
    )

    @Test fun fewerThanFivePercentIsNull() {
        assertNull(IconColour.dominantHue(IntArray(4) { 0xFFFF0000.toInt() } + IntArray(96)))
        assertEquals(0f, IconColour.dominantHue(IntArray(5) { 0xFFFF0000.toInt() } + IntArray(95))!!, 1f)
    }

    // A white icon with a small saturated green mark is green; the white and the half-transparent pixels don't vote.
    @Test fun onlySaturatedOpaquePixelsVote() {
        val px = IntArray(80) { 0xFFFFFFFF.toInt() } + IntArray(10) { 0xFF00C000.toInt() } + IntArray(10) { 0x60FF0000 }
        assertEquals(120f, IconColour.dominantHue(px)!!, 1f)
    }

    @Test fun emptyIsNull() = assertNull(IconColour.dominantHue(IntArray(0)))

    // Big Board's glyphs: 45 % of the app's colour, HSV(hue, .8, .95), into Big Board's text #E8F1FF.
    // Red: HSV(0, .8, .95) = (242, 48, 48) -> (237, 154, 162).
    // The app colour themed tiles start from: HSV(hue, 0.8, 0.95); no main hue → a neutral grey.
    @Test fun appColourIsHsv() { assertEquals(0xFF3030F2.toInt(), IconColour.appColour(240f)); assertEquals(0xFF8E8E93.toInt(), IconColour.appColour(null)) }
    @Test fun mixRoundsHalvesUp() = assertEquals(0xFF000001.toInt(), IconColour.mix(0xFF000001.toInt(), 0xFF000000.toInt(), 50))
    @Test fun boardTintMixesTheAppColourIntoBoardText() = assertEquals(0xFFED9AA2.toInt(), IconColour.boardTint(0f))

    @Test fun greyIconsTakeBoardsSoftText() = assertEquals(0xFFA9C4EA.toInt(), IconColour.boardTint(null))

    // Under None on a light place (Ink's paper, a light layer: the names are dark), Big Board's pastel would vanish:
    // the app's colour mixed with the names' instead (final review, plan 6).
    @Test fun boardTintOnALightPlaceMixesWithTheNames() {
        val ink = 0xFF141414.toInt()
        assertEquals(IconColour.mix(IconColour.appColour(0f), ink, 45), IconColour.boardTint(0f, names = ink))
        assertEquals(ink, IconColour.boardTint(null, names = ink))
        assertEquals(IconColour.boardTint(0f), IconColour.boardTint(0f, names = 0xFFA9C4EA.toInt()))
        assertEquals(IconColour.boardTint(0f), IconColour.boardTint(0f, names = null))
    }
    @Test fun lightColours() {
        assertTrue(IconColour.isLight(0xFFFFFFFF.toInt())); assertTrue(IconColour.isLight(0xFFA9C4EA.toInt()))
        assertFalse(IconColour.isLight(0xFF141414.toInt())); assertFalse(IconColour.isLight(0xFF191E24.toInt()))
    }
    // Under None each style's bare glyph keeps its own colour (owner, 2026-11-29: Phone, Tonal, Ink and Glass all
    // looked alike in the names' colour), as long as it reads where it sits: 4.5:1 against black where the names are
    // light (the wallpaper, null: white names), against white where they're dark.
    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()
    private val ink = 0xFF141414.toInt()
    @Test fun aReadableBareGlyphKeepsItsColour() {
        assertEquals(white, IconColour.bareGlyph(white, names = null))
        assertEquals(ink, IconColour.bareGlyph(ink, names = ink))
        assertEquals(0xFFD0BCFF.toInt(), IconColour.bareGlyph(0xFFD0BCFF.toInt(), names = null))
    }
    // One that wouldn't read moves towards the names' colour, only as far as it must: Ink's black on the wallpaper
    // turns grey, not white, so it stays apart from Glass's white; Glass's white on Ink's paper turns grey, not black.
    @Test fun anUnreadableBareGlyphMovesTowardsTheNamesJustEnough() {
        val inkOnWall = IconColour.bareGlyph(ink, names = null)
        assertTrue(IconColour.contrast(inkOnWall, black) >= 4.5); assertTrue("%08X".format(inkOnWall), IconColour.contrast(inkOnWall, black) < 6.0)
        val glassOnPaper = IconColour.bareGlyph(white, names = ink)
        assertTrue(IconColour.contrast(glassOnPaper, white) >= 4.5); assertTrue("%08X".format(glassOnPaper), IconColour.contrast(glassOnPaper, white) < 6.0)
    }
    // A coloured glyph keeps its hue: Tonal's deep red on the wallpaper is a lighter red, not white.
    @Test fun anUnreadableColouredGlyphKeepsItsHue() {
        val c = IconColour.bareGlyph(IconColour.mix(IconColour.appColour(0f), black, 72), names = null)
        assertTrue(IconColour.contrast(c, black) >= 4.5)
        assertTrue("%08X".format(c), (c shr 16 and 0xFF) > (c shr 8 and 0xFF) + 40)
    }
    @Test fun contrastIsWcags() { assertEquals(21.0, IconColour.contrast(white, black), 0.01); assertEquals(1.0, IconColour.contrast(ink, ink), 0.001) }
}
