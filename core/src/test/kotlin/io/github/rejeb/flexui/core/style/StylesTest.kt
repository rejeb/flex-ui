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

import io.github.rejeb.flexui.core.settings.theme
import io.github.rejeb.flexui.core.settings.IconStyle
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.settings.Style
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StylesTest {
    @Test fun boardUsesTheSitePaletteVerbatimAndIsAlwaysDark() {
        for (dark in listOf(false, true)) with(Styles.tokens(Style.BOARD, dark)) {
            assertTrue(this.dark); assertEquals(0xFF00040C.toInt(), background); assertEquals(0xFF2F8CFF.toInt(), line)
            assertEquals(0xFFE8F1FF.toInt(), fg); assertEquals(0xFFFF3B3B.toInt(), accent)
            assertEquals(listOf(0xFF020A18, 0xFF041430, 0xFF0B2147).map { it.toInt() }, listOf(surface, surface2, surface3))
            assertEquals(0xFFA9C4EA.toInt() to 0xFF6C86B0.toInt(), soft to dim)
        }
    }

    // Big Board, calm like the IntelliJ Tiling Blue theme: IBM Plex Mono for every text, titles at normal size.
    @Test fun bigBoardIsCalm() = with(Styles.tokens(Style.BOARD, false)) {
        assertEquals(listOf(FontId.PLEX_MONO, FontId.PLEX_MONO, FontId.PLEX_MONO), listOf(displayFont, bodyFont, labelFont))
        assertEquals(1f, titleScale); assertTrue(squareCorners); assertTrue(dark)
    }

    @Test fun phoneFollowsThePhone() {
        assertTrue(Styles.tokens(Style.PHONE, true).run { usesPhoneColours && dark && bodyFont == FontId.SYSTEM && !squareCorners })
        assertFalse(Styles.tokens(Style.PHONE, false).dark)
    }

    @Test fun phoneShowsTheWallpaperAndBoardCoversIt() {
        assertNull(Styles.tokens(Style.PHONE, false).background)
        assertNotNull(Styles.tokens(Style.BOARD, false).background)
    }

    @Test fun onlyPhoneUsesThePhonesColours() =
        assertEquals(listOf(Style.PHONE), Style.entries.filter { Styles.tokens(it, false).usesPhoneColours })

    // The icon shape comes with the theme: the circle for Phone (owner, 2026-11-28: no Phone's shape), none for Big Board.
    @Test fun ownShapePerTheme() = assertEquals(listOf(IconShape.CIRCLE, IconShape.NONE, IconShape.SQUIRCLE, IconShape.NONE, IconShape.CIRCLE), Style.entries.map(Styles::ownShape))
    @Test fun phoneStartsOnCircle() = assertEquals(IconShape.CIRCLE, Styles.shapeFor(FlexSettings()))
    @Test fun fourShapes() = assertEquals(listOf("CIRCLE", "SQUIRCLE", "SQUARE", "NONE"), IconShape.entries.map { it.name })
    @Test fun glassStartsOnCircle() = assertEquals(IconShape.CIRCLE, Styles.shapeFor(FlexSettings(style = Style.GLASS)))

    // ---- Glass: white text on frosted see-through white over the wallpaper ----
    @Test fun glassIsWhiteOnFrostedWhite() = with(Styles.tokens(Style.GLASS, false)) {
        assertTrue(dark); assertTrue(frosted); assertNull(background)
        assertEquals(0xFFFFFFFF.toInt(), fg); assertEquals(0x29FFFFFF, surface); assertEquals(0x3DFFFFFF, surface2); assertEquals(0x57FFFFFF, surface3)
        assertEquals(0xFFFF4D7D.toInt() to 0xFFFFFFFF.toInt(), badge to badgeInk); assertEquals(FontId.MANROPE, bodyFont)
    }
    @Test fun onlyGlassIsFrosted() = assertEquals(listOf(Style.GLASS), Style.entries.filter { Styles.tokens(it, false).frosted })
    @Test fun glassTints() {
        assertEquals(0x8C140C2D.toInt(), GlassTints.LAYER); assertEquals(0xEB140C2D.toInt(), GlassTints.LAYER_SOLID)
        assertEquals(0xFF1A1033.toInt(), GlassTints.SETTINGS); assertEquals(0x38FFFFFF, GlassTints.EDGE)
    }
    @Test fun inkStartsOnNone() = assertEquals(IconShape.NONE, Styles.shapeFor(FlexSettings(style = Style.INK)))

    // ---- Ink: light paper, black ink, a red accent; always light ----
    @Test fun inkIsLightPaperAndAlwaysLight() = listOf(false, true).forEach { dark -> with(Styles.tokens(Style.INK, dark)) {
        assertFalse(this.dark); assertEquals(0xFFF4F1EA.toInt(), background); assertEquals(0xFF141414.toInt(), fg)
        // The accent is darker than the prototype's #D6452A for small text (inkTextColoursReachAA).
        assertEquals(0xFFB93B24.toInt(), accent); assertEquals(0xFF141414.toInt(), line)
        assertEquals(listOf(0xFFFBFAF6, 0xFFEBE7DD, 0xFFDCD6C8).map { it.toInt() }, listOf(surface, surface2, surface3))
        assertEquals(FontId.SPACE_GROTESK, bodyFont); assertEquals(1.1f, titleScale); assertFalse(squareCorners)
    } }
    @Test fun tonalStartsOnSquircle() = assertEquals(IconShape.SQUIRCLE, Styles.shapeFor(FlexSettings(style = Style.TONAL)))

    // ---- Tonal: coloured from the wallpaper's main colour ----
    @Test fun tonalTakesTheWallpaperSeed() = assertEquals(TonalPalette.from(0xFF00AA00.toInt(), false), Styles.tokens(Style.TONAL, false, 0xFF00AA00.toInt()))
    @Test fun tonalWithoutSeedUsesTheDefault() = assertEquals(TonalPalette.from(Styles.DEFAULT_SEED, true), Styles.tokens(Style.TONAL, true))
    @Test fun tonalIsRoundedRobotoFlexOverTheWallpaper() = with(Styles.tokens(Style.TONAL, false)) {
        assertEquals(Style.TONAL, style); assertNull(background); assertFalse(squareCorners); assertFalse(usesPhoneColours)
        assertEquals(listOf(FontId.ROBOTO_FLEX, FontId.ROBOTO_FLEX, FontId.ROBOTO_FLEX), listOf(displayFont, bodyFont, labelFont))
    }
    // Only Tonal reads the seed.
    @Test fun otherThemesIgnoreTheSeed() = listOf(Style.PHONE, Style.BOARD, Style.INK).forEach { assertEquals(Styles.tokens(it, false), Styles.tokens(it, false, 0xFF00AA00.toInt())) }
    @Test fun shapeForStartsOnTheThemesOwn() = assertEquals(IconShape.NONE, Styles.shapeFor(FlexSettings(style = Style.BOARD)))
    @Test fun shapeForKeepsEachThemesPick() {
        val s = FlexSettings(style = Style.BOARD, iconShapes = mapOf(Style.BOARD to IconShape.CIRCLE))
        assertEquals(IconShape.CIRCLE, Styles.shapeFor(s)); assertEquals(IconShape.CIRCLE, Styles.shapeFor(s.copy(style = Style.PHONE)))
        val board = FlexSettings(style = Style.BOARD, iconShapes = mapOf(Style.BOARD to IconShape.SQUARE))
        assertEquals(IconShape.SQUARE, Styles.shapeFor(board)); assertEquals(IconShape.CIRCLE, Styles.shapeFor(board.copy(style = Style.PHONE)))
    }

    // The prototype's --ph-badge / --ph-badge-ink; Phone takes Material's error colours (the phone's own on Android 12+).
    @Test fun badgesUseThePrototypeColours() {
        fun pair(style: Style, dark: Boolean = false) = Styles.tokens(style, dark).let { it.badge to it.badgeInk }
        assertEquals(0xFFFF3B3B.toInt() to 0xFF00040C.toInt(), pair(Style.BOARD))
        assertEquals(0xFFB3261E.toInt() to 0xFFFFFFFF.toInt(), pair(Style.PHONE))
        assertEquals(0xFFF2B8B5.toInt() to 0xFF601410.toInt(), pair(Style.PHONE, dark = true))
    }

    // Icon styles (owner, 2026-11-28): Normal or a theme's look, kept per theme; Big Board starts on its tiles.
    @Test fun eachThemesOwnIconStyle() {
        assertEquals(IconStyle.BOARD, Styles.ownIconStyle(Style.BOARD))
        listOf(Style.PHONE, Style.TONAL, Style.INK, Style.GLASS).forEach { assertEquals(IconStyle.NORMAL, Styles.ownIconStyle(it)) }
    }
    @Test fun iconStyleIsPickedPerTheme() {
        val s = FlexSettings(style = Style.TONAL, iconStyles = mapOf(Style.TONAL to IconStyle.GLASS))
        assertEquals(IconStyle.GLASS, Styles.iconStyleFor(s))
        assertEquals(IconStyle.BOARD, Styles.iconStyleFor(s.copy(style = Style.BOARD)))
    }
    @Test fun sixStylesInOrder() = assertEquals(listOf("NORMAL", "PHONE", "BOARD", "TONAL", "INK", "GLASS"), IconStyle.entries.map { it.name })
    @Test fun aStyleNamesItsTheme() {
        assertNull(IconStyle.NORMAL.theme)
        IconStyle.entries.drop(1).forEach { assertEquals(it.name, it.theme?.name) }
    }

    // Ink's accent and dim are small text (settings headings, buttons, notes): WCAG AA's 4.5:1 on its paper, surface and
    // second surface (deferred minor, plan 3). The badge keeps the prototype's red.
    @Test fun inkTextColoursReachAA() {
        val t = Styles.tokens(Style.INK, false)
        assertEquals(0xFFB93B24.toInt(), t.accent); assertEquals(0xFF6B6760.toInt(), t.dim); assertEquals(0xFFD6452A.toInt(), t.badge)
        fun contrast(a: Int, b: Int): Double {
            val (hi, lo) = listOf(io.github.rejeb.flexui.core.apps.IconColour.luminance(a), io.github.rejeb.flexui.core.apps.IconColour.luminance(b)).sortedDescending()
            return (hi + 0.05) / (lo + 0.05)
        }
        listOf(t.accent, t.dim).forEach { fg -> listOf(t.background!!, t.surface, t.surface2).forEach { bg ->
            assertTrue("%08X on %08X: %.2f".format(fg, bg, contrast(fg, bg)), contrast(fg, bg) >= 4.5)
        } }
        assertTrue("white on the accent", contrast(t.accentInk, t.accent) >= 4.5)
    }
}
