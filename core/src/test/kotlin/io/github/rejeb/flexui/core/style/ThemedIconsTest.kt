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

import org.junit.Assert.assertNotEquals
import io.github.rejeb.flexui.core.apps.IconColour
import io.github.rejeb.flexui.core.settings.Style
import org.junit.Assert.assertEquals
import org.junit.Test

/** Each theme's themed tile (spec "Themed icons"); hue 240 → app colour 0xFF3030F2. */
class ThemedIconsTest {
    private fun t(style: Style) = Styles.tokens(style, false)

    @Test fun phoneIsAccentOnTheHighestSurface() = with(t(Style.PHONE)) { assertEquals(ThemedLook(listOf(surface3), accent, null), ThemedIcons.look(this, 240f)) }
    @Test fun tonalMixesTheAppColour() = assertEquals(ThemedLook(listOf(0xFFC9C9FC.toInt()), 0xFF2323AE.toInt(), null), ThemedIcons.look(t(Style.TONAL), 240f))
    @Test fun inkIsAnOutlineAndBlackGlyph() = assertEquals(ThemedLook(emptyList(), 0xFF141414.toInt(), 0xFF141414.toInt()), ThemedIcons.look(t(Style.INK), 240f))
    @Test fun glassIsAGradientUnderWhite() = assertEquals(ThemedLook(listOf(0xFF6E6EF6.toInt(), 0xFF3030F2.toInt()), 0xFFFFFFFF.toInt(), null), ThemedIcons.look(t(Style.GLASS), 240f))
    @Test fun bigBoardIsItsOwnTile() = with(t(Style.BOARD)) { assertEquals(ThemedLook(listOf(surface), IconColour.boardTint(240f), null), ThemedIcons.look(this, 240f)) }
    // Ink's look worn under another theme (its tokens without the paper): the tile takes Ink's paper, so the black
    // outline and glyph never sit on a dark background (final review, plan 6).
    @Test fun inkOffItsPaperFillsTheTile() = with(t(Style.INK)) {
        assertEquals(ThemedLook(listOf(surface), fg, line), ThemedIcons.look(copy(background = null), 240f))
    }
    // A grey icon (no main hue) gets the neutral grey: a visible tile, never white on white under Glass's white glyph.
    @Test fun greyIconsUseNeutralGrey() {
        assertEquals(listOf(0xFFE2E2E3.toInt()), ThemedIcons.look(t(Style.TONAL), null).fill)
        assertEquals(listOf(IconColour.mix(0xFF8E8E93.toInt(), 0xFFFFFFFF.toInt(), 70), 0xFF8E8E93.toInt()), ThemedIcons.look(t(Style.GLASS), null).fill)
    }

    // The cache key holds only the theme colours a look reads (deferred minor, plan 5): a Tonal seed or dark mode,
    // which its tiles never read, keeps the drawn icons; Phone's accent, which they do, doesn't.
    @Test fun keyHoldsOnlyWhatTheLookReads() {
        assertEquals(ThemedIcons.keyOf(Styles.tokens(Style.TONAL, false, 0xFF2060C0.toInt())), ThemedIcons.keyOf(Styles.tokens(Style.TONAL, true, 0xFF40A040.toInt())))
        val phone = t(Style.PHONE)
        assertNotEquals(ThemedIcons.keyOf(phone), ThemedIcons.keyOf(phone.copy(accent = 0xFF00FF00.toInt())))
        assertNotEquals(ThemedIcons.keyOf(t(Style.INK)), ThemedIcons.keyOf(t(Style.INK).copy(background = null)))
        Style.entries.forEach { s -> assertEquals(ThemedIcons.look(t(s), 120f), ThemedIcons.look(ThemedIcons.keyOf(t(s)), 120f)) }
    }
}
