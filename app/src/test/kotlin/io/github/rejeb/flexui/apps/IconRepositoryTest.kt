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

package io.github.rejeb.flexui.apps

import kotlin.math.abs
import io.github.rejeb.flexui.core.style.ThemedIcons
import org.junit.Assert.assertNotEquals
import android.graphics.drawable.InsetDrawable
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.core.settings.Style
import androidx.compose.ui.graphics.ImageBitmap
import io.github.rejeb.flexui.core.apps.IconColour
import org.robolectric.annotation.Config
import android.graphics.Color
import android.app.Application
import android.content.ComponentCallbacks2
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.IconShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconRepositoryTest {
    private val app get() = context as Application
    private val k = AppKey.of("a", "a.Main", 0)
    private var loads = 0
    private fun repo(d: Drawable) = IconRepository(context, source = { loads++; d }, worker = Dispatchers.Unconfined)
    private suspend fun icon(shape: IconShape, d: Drawable = adaptiveIcon()) = repo(d).icon(k, shape, 48)

    // Circle cuts the corners; square keeps them.
    @Test fun circleCutsCornersSquareKeepsThem() = runTest {
        assertEquals(0, alphaAt(icon(IconShape.CIRCLE), 0, 0)); assertEquals(255, alphaAt(icon(IconShape.SQUARE), 0, 0))
    }

    // Android 10–13 draw a path made only of rectangles as a region, ignoring its inverse fill: clearing outside the
    // square cleared the whole icon there (found in plan 5; the default test SDK, 36, hid it).
    @Config(sdk = [29, 31, 33]) @Test fun squareIconsDrawOnAndroid10To13() = runTest {
        val b = icon(IconShape.SQUARE); assertEquals(Color.BLUE, pixelAt(b, 24, 24)); assertEquals(255, alphaAt(b, 0, 0))
    }
    @Config(sdk = [33]) @Test fun bigBoardSquareKeepsItsGlyphOnAndroid13() = runTest {
        val b = repo(adaptiveIcon(ColorDrawable(Color.BLACK))).icon(k, IconShape.SQUARE, 48, tile = true)
        assertEquals(IconColour.boardTint(240f), pixelAt(b, 24, 24))
    }

    // Memory: Flex UI leaving the screen keeps the icons (going home redraws nothing); Android asking for memory back
    // in the background drops the least recently drawn half; memory running out drops them all.
    @Suppress("DEPRECATION")
    @Test fun iconsGoWhenAndroidAsksForMemory() = runTest {
        val r = repo(adaptiveIcon()); val keys = (0..3).map { AppKey.of("a$it", "a$it.Main", 0) }
        suspend fun drawAll(): Int { loads = 0; keys.forEach { r.icon(it, IconShape.SQUARE, 48) }; return loads }
        assertEquals(4, drawAll())
        app.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN); assertEquals(0, drawAll())
        app.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND); assertEquals(2, drawAll())
        app.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE); assertEquals(4, drawAll())
    }
    // A one-off look (an app's hue) isn't kept: nothing shows it.
    @Test fun aRenderNotKeptIsDrawnAgain() = runTest {
        val r = repo(adaptiveIcon()); r.icon(k, IconShape.SQUARE, 48, keep = false); r.icon(k, IconShape.SQUARE, 48); assertEquals(2, loads)
    }

    @Test fun rendersAtTheRequestedSize() = runTest { assertEquals(48, icon(IconShape.SQUARE).width) }

    // The adaptive foreground (blue) covers the middle; the background (red) only shows where the foreground doesn't.
    @Test fun adaptiveLayersAreDrawn() = runTest { assertEquals(Color.BLUE, pixelAt(icon(IconShape.SQUARE), 24, 24)) }

    @Test fun legacyIconSitsOnAWhiteTile() = runTest {
        val legacy = icon(IconShape.SQUARE, d = ColorDrawable(Color.RED))
        assertEquals(Color.WHITE, pixelAt(legacy, 1, 1)); assertEquals(Color.RED, pixelAt(legacy, 24, 24))
    }

    @Test fun sameArgumentsReuseTheBitmap() = runTest {
        val r = repo(adaptiveIcon())
        val a = r.icon(k, IconShape.SQUARE, 48)
        assertSame(a, r.icon(k, IconShape.SQUARE, 48)); assertEquals(1, loads)
        assertNotSame(a, r.icon(k, IconShape.SQUARE, 96)); assertEquals(2, loads)
    }

    @Test fun invalidateDropsAPackagesIcons() = runTest {
        val r = repo(adaptiveIcon()); val a = r.icon(k, IconShape.SQUARE, 48)
        r.invalidate("a"); assertNotSame(a, r.icon(k, IconShape.SQUARE, 48))
    }


    // The prototype's squircle, 32 % corners (15.4 px at 48 px).
    @Test fun squircleFollowsThePrototypeRadius() = runTest {
        assertEquals(0, alphaAt(icon(IconShape.SQUIRCLE), 2, 2)); assertEquals(255, alphaAt(icon(IconShape.SQUIRCLE), 24, 1))
    }

    // A circle cuts the corner; the top middle is inside.
    @Test fun circleCutsCorners() = runTest {
        val b = icon(IconShape.CIRCLE); assertEquals(0, alphaAt(b, 4, 4)); assertEquals(255, alphaAt(b, 24, 2))
    }

    // Squircle corners cut pixel (3,3); a square keeps it.
    @Test fun squircleCutsMoreThanSquare() = runTest {
        assertEquals(0, alphaAt(icon(IconShape.SQUIRCLE), 3, 3)); assertEquals(255, alphaAt(icon(IconShape.SQUARE), 3, 3))
    }

    // The cache is keyed by shape: another shape is drawn again, not reused.
    @Test fun anotherShapeRendersAgain() = runTest {
        val r = repo(adaptiveIcon()); r.icon(k, IconShape.CIRCLE, 48); r.icon(k, IconShape.SQUARE, 48); assertEquals(2, loads)
    }

    // ---- None: no border (owner, 2026-11-28) ----

    // A legacy icon is drawn on a white tile: under None the tile goes, the red drawing stays red.
    @Test fun noneLiftsTheDrawingInItsColours() = runTest {
        val b = icon(IconShape.NONE, d = ColorDrawable(Color.RED)); assertEquals(0, alphaAt(b, 1, 1)); assertEquals(Color.RED, pixelAt(b, 24, 24))
    }

    // One plain colour has nothing to lift: the app's own icon at 62 %, so the edge is empty and the middle blue.
    @Test fun noneWithoutAPlainBackgroundShrinksTheIcon() = runTest {
        val b = icon(IconShape.NONE, d = android.graphics.drawable.AdaptiveIconDrawable(ColorDrawable(Color.BLUE), ColorDrawable(Color.BLUE)))
        assertEquals(0, alphaAt(b, 4, 24)); assertEquals(Color.BLUE, pixelAt(b, 24, 24))
        // In the phone's own shape (Robolectric's mask rounds the corners), not a square: the 62 % box starts at 9.
        assertTrue(alphaAt(b, 9, 9) < 255); assertEquals(255, alphaAt(b, 9, 24))
    }

    // A photo-like icon (a gradient behind a white mark): nothing plain to lift it from, so its own icon at 62 % (final review).
    @Test fun noneWithAGradientBackgroundShrinksTheIcon() = runTest {
        val bg = android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, intArrayOf(Color.BLUE, Color.RED))
        val b = icon(IconShape.NONE, d = android.graphics.drawable.AdaptiveIconDrawable(bg, android.graphics.drawable.InsetDrawable(ColorDrawable(Color.WHITE), 0.35f)))
        // Nothing shows outside the middle 62 % (a lifted gradient would leave see-through colour there).
        val outside = (0 until 48).sumOf { y -> (0 until 48).count { x -> (x !in 9 until 39 || y !in 9 until 39) && alphaAt(b, x, y) > 0 } }
        assertEquals(0, outside); assertEquals(Color.WHITE, pixelAt(b, 24, 24))
    }

    // Big Board under None: its glyph, not clipped (the glyph layer's corners survive).
    @Config(sdk = [33]) @Test fun boardNoneKeepsTheGlyphUnclipped() = runTest {
        val b = repo(adaptiveIcon(ColorDrawable(Color.BLACK))).icon(k, IconShape.NONE, 48, tile = true); assertEquals(255, alphaAt(b, 1, 1))
    }

    private suspend fun tile(d: Drawable) = repo(d).icon(k, IconShape.SQUIRCLE, 48, tile = true)

    // On Big Board's tile, the app's single-colour glyph in its tint (the colour layers are all blue: hue 240).
    @Config(sdk = [33]) @Test fun tileShowsTheGlyphInTheAppsTint() = runTest {
        assertEquals(setOf(IconColour.boardTint(240f)), opaqueColours(tile(adaptiveIcon(ColorDrawable(Color.BLACK)))))
    }

    // No glyph: the app's own colour icon, smaller (62 %), centred; the tile shows around it.
    private fun assertSmallerColourIcon(b: ImageBitmap) {
        assertEquals(Color.BLUE, pixelAt(b, 24, 24)); assertEquals(0, alphaAt(b, 4, 24))
    }
    @Config(sdk = [33]) @Test fun tileWithoutAGlyphShowsTheColourIconSmaller() = runTest { assertSmallerColourIcon(tile(adaptiveIcon())) }
    @Config(sdk = [31]) @Test fun tileBeforeAndroid13ShowsTheColourIcon() = runTest { assertSmallerColourIcon(tile(adaptiveIcon())) }

    // No glyph but a drawing on a plain background (Amazon, Authenticator…): the drawing is lifted off its
    // background and tinted like a glyph; where the background was, the tile shows.
    private fun logoIcon() = android.graphics.drawable.AdaptiveIconDrawable(ColorDrawable(Color.WHITE), android.graphics.drawable.InsetDrawable(ColorDrawable(Color.BLUE), 0.35f))
    private fun assertTintedLogo(b: ImageBitmap) {
        assertEquals(setOf(IconColour.boardTint(240f)), opaqueColours(b))
        assertEquals(0, alphaAt(b, 6, 24))
    }
    @Config(sdk = [33]) @Test fun tileLiftsALogoWithoutAGlyph() = runTest { assertTintedLogo(tile(logoIcon())) }
    @Config(sdk = [31]) @Test fun tileLiftsALogoBeforeAndroid13() = runTest { assertTintedLogo(tile(logoIcon())) }

    // An old-style icon (no layers): its drawing, off the white tile Flex UI puts it on, tinted the same way.
    @Config(sdk = [33]) @Test fun tileLiftsALegacyIcon() = runTest {
        assertEquals(setOf(IconColour.boardTint(240f)), opaqueColours(tile(ColorDrawable(Color.BLUE))))
    }

    // ---- Themed icons: a glyph on a tile in the theme's look (spec "Themed icons"). A glyph that covers only the
    // middle; the colour layers are blue (hue 240).
    private suspend fun themed(style: Style, d: Drawable) = repo(d).icon(k, IconShape.SQUARE, 48, themed = Styles.tokens(style, false))
    private val glyphInTheMiddle get() = adaptiveIcon(InsetDrawable(ColorDrawable(Color.BLACK), 0.4f))

    @Config(sdk = [33, 36]) @Test fun themedPhoneIsAccentOnTheHighestSurface() = runTest {
        val t = Styles.tokens(Style.PHONE, false); val b = themed(Style.PHONE, glyphInTheMiddle)
        assertEquals(t.accent, pixelAt(b, 24, 24)); assertEquals(t.surface3, pixelAt(b, 24, 4))
    }
    @Config(sdk = [33, 36]) @Test fun themedTonalTileTakesTheAppColour() = runTest {
        val b = themed(Style.TONAL, glyphInTheMiddle); assertEquals(0xFF2323AE.toInt(), pixelAt(b, 24, 24)); assertEquals(0xFFC9C9FC.toInt(), pixelAt(b, 24, 4))
    }
    @Config(sdk = [33, 36]) @Test fun themedInkHasNoFill() = runTest {
        val b = themed(Style.INK, glyphInTheMiddle); assertEquals(0, alphaAt(b, 24, 6)); assertEquals(0xFF141414.toInt(), pixelAt(b, 24, 0))
    }
    @Config(sdk = [33, 36]) @Test fun themedGlassTileIsAGradient() = runTest {
        val b = themed(Style.GLASS, glyphInTheMiddle); assertEquals(Color.WHITE, pixelAt(b, 24, 24))
        // From the light mix at the top left to the app's colour at the bottom right (CSS's 155°).
        fun light(c: Int) = listOf(16, 8, 0).sumOf { c shr it and 0xFF }
        assertTrue(light(pixelAt(b, 24, 3)) > light(pixelAt(b, 24, 44))); assertTrue(light(pixelAt(b, 3, 24)) > light(pixelAt(b, 44, 24)))
    }
    // No glyph: the app's own icon at 62 %, on the themed tile.
    @Config(sdk = [31]) @Test fun themedWithoutAGlyphShrinksTheIcon() = runTest {
        val b = themed(Style.TONAL, adaptiveIcon()); assertEquals(Color.BLUE, pixelAt(b, 24, 24)); assertEquals(0xFFC9C9FC.toInt(), pixelAt(b, 24, 2))
    }
    @Config(sdk = [33, 36]) @Test fun themedLiftsALegacyIcon() = runTest {
        val b = themed(Style.TONAL, ColorDrawable(Color.BLUE)); assertTrue(0xFF2323AE.toInt() in opaqueColours(b))
        assertEquals("the tile round it", 0xFFC9C9FC.toInt(), pixelAt(b, 2, 2))
    }
    // None: the glyph alone in its style's colour, nothing round it; on the wallpaper (names unknown, white) Tonal's
    // deep blue is lightened until it reads (IconColour.bareGlyph).
    private val tonalGlyph = 0xFF2323AE.toInt()
    @Config(sdk = [33, 36]) @Test fun themedNoneIsTheGlyphAlone() = runTest {
        val b = repo(glyphInTheMiddle).icon(k, IconShape.NONE, 48, themed = Styles.tokens(Style.TONAL, false))
        assertEquals(0, alphaAt(b, 24, 4)); assertEquals(IconColour.bareGlyph(tonalGlyph, null), pixelAt(b, 24, 24))
    }
    // On Ink's paper Ink's glyph is its black ink; on another theme's wallpaper it's lightened to a readable grey.
    @Config(sdk = [33, 36]) @Test fun themedNoneOnInksPaperIsBlack() = runTest {
        val ink = Styles.tokens(Style.INK, false)
        val b = repo(glyphInTheMiddle).icon(k, IconShape.NONE, 48, themed = ink, names = ink.fg)
        assertEquals(0, alphaAt(b, 24, 4)); assertEquals(0xFF141414.toInt(), pixelAt(b, 24, 24))
        assertEquals(IconColour.bareGlyph(ink.fg, null), pixelAt(repo(glyphInTheMiddle).icon(k, IconShape.NONE, 48, themed = ink), 24, 24))
    }
    // The owner's report (2026-11-29): under None, Phone, Tonal, Ink and Glass were the same glyph in the names'
    // colour. Each now keeps its own, on the wallpaper, on Ink's paper and on a dark layer.
    @Config(sdk = [33, 36]) @Test fun themedNoneStylesStayApart() = runTest {
        val looks = listOf(Style.PHONE, Style.TONAL, Style.INK, Style.GLASS).map { Styles.tokens(it, false).let { t -> if (it == Style.INK) t.copy(background = null) else t } }
        for (names in listOf(null, 0xFF141414.toInt(), 0xFFE6E0E9.toInt())) {
            val colours = looks.map { pixelAt(repo(glyphInTheMiddle).icon(k, IconShape.NONE, 48, themed = it, names = names), 24, 24) }
            assertEquals("names ${names?.let { "%08X".format(it) }}: ${colours.map { "%08X".format(it) }}", 4, colours.toSet().size)
        }
    }
    // The phone's colours change (dark mode, a new palette): new tokens, new bitmaps, never a stale cached one.
    @Config(sdk = [33, 36]) @Test fun themedLooksAreCachedPerTheme() = runTest {
        val r = repo(glyphInTheMiddle); val phone = Styles.tokens(Style.PHONE, false)
        r.icon(k, IconShape.SQUARE, 48, themed = phone); r.icon(k, IconShape.SQUARE, 48, themed = phone); assertEquals(1, loads)
        r.icon(k, IconShape.SQUARE, 48, themed = Styles.tokens(Style.PHONE, true)); assertEquals(2, loads)
    }

    // None: the bare glyph reads against the place of the name under it (final review: white vanished on light layers,
    // the light-mode drawer of Phone or Tonal); each place is its own bitmap.
    @Config(sdk = [33, 36]) @Test fun themedNoneTakesTheColourItSitsOn() = runTest {
        val r = repo(glyphInTheMiddle); val tonal = Styles.tokens(Style.TONAL, false)
        assertEquals(IconColour.bareGlyph(tonalGlyph, null), pixelAt(r.icon(k, IconShape.NONE, 48, themed = tonal), 24, 24))
        assertEquals(IconColour.bareGlyph(tonalGlyph, tonal.fg), pixelAt(r.icon(k, IconShape.NONE, 48, themed = tonal, names = tonal.fg), 24, 24))
        assertEquals(2, loads)
    }

    // A gradient icon with no glyph: nothing plain to lift it from, so its own icon at 62 %, as None without themed
    // icons — not a smear of its whole drawing (final review).
    private val gradientIcon get() = android.graphics.drawable.AdaptiveIconDrawable(
        android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, intArrayOf(Color.BLUE, Color.RED)),
        InsetDrawable(ColorDrawable(Color.WHITE), 0.35f),
    )
    private fun outsideTheMiddle(b: ImageBitmap, unlike: (Int) -> Boolean) =
        (0 until 48).sumOf { y -> (0 until 48).count { x -> (x !in 9 until 39 || y !in 9 until 39) && unlike(pixelAt(b, x, y)) } }
    @Config(sdk = [33, 36]) @Test fun themedNoneShrinksAGradientIcon() = runTest {
        val b = repo(gradientIcon).icon(k, IconShape.NONE, 48, themed = Styles.tokens(Style.TONAL, false))
        assertEquals(0, outsideTheMiddle(b) { Color.alpha(it) > 0 }); assertEquals(Color.WHITE, pixelAt(b, 24, 24))
    }
    @Config(sdk = [33, 36]) @Test fun themedTileShrinksAGradientIcon() = runTest {
        val b = themed(Style.TONAL, gradientIcon); val tile = pixelAt(b, 2, 2)
        assertEquals(0, outsideTheMiddle(b) { it != tile }); assertEquals(Color.WHITE, pixelAt(b, 24, 24))
    }

    // Big Board's style under None on a light place (dark names): a dark tint, not the pastel (final review, plan 6).
    @Test fun boardGlyphOnALightPlaceIsDark() = runTest {
        val dark = pixelAt(repo(glyphInTheMiddle).icon(k, IconShape.NONE, 48, tile = true, names = 0xFF141414.toInt()), 24, 24)
        val light = pixelAt(repo(glyphInTheMiddle).icon(k, IconShape.NONE, 48, tile = true), 24, 24)
        assertTrue("%08X".format(dark), listOf(16, 8, 0).all { (dark shr it and 0xFF) < 0x90 })
        assertTrue("%08X".format(light), listOf(16, 8, 0).sumOf { light shr it and 0xFF } > 0x200)
    }

    // Normal's None on a dark place (light names): white drawings stay white, dark ones take the names' colour.
    private fun markOn(bg: Int, mark: Int) = android.graphics.drawable.AdaptiveIconDrawable(ColorDrawable(bg), InsetDrawable(ColorDrawable(mark), 0.35f))
    @Test fun normalNoneOnADarkPlaceKeepsWhiteDrawingsWhite() = runTest {
        assertEquals(Color.WHITE, pixelAt(repo(markOn(Color.BLACK, Color.WHITE)).icon(k, IconShape.NONE, 48, names = 0xFFE8E8E8.toInt()), 24, 24))
        assertEquals(Color.BLACK, pixelAt(repo(markOn(Color.BLACK, Color.WHITE)).icon(k, IconShape.NONE, 48), 24, 24))
    }
    @Test fun normalNoneOnADarkPlaceLightensADarkDrawing() = runTest {
        assertEquals(0xFFE8E8E8.toInt(), pixelAt(repo(markOn(Color.WHITE, Color.BLACK)).icon(k, IconShape.NONE, 48, names = 0xFFE8E8E8.toInt()), 24, 24))
    }

    // ---- Deferred minors (plan 5) ----

    // A Tonal wallpaper change and dark mode: the same themed bitmap, not a redraw.
    @Config(sdk = [33]) @Test fun themedIconSurvivesAToneChange() = runTest {
        val r = repo(glyphInTheMiddle)
        r.icon(k, IconShape.SQUARE, 48, themed = Styles.tokens(Style.TONAL, false, 0xFF2060C0.toInt()))
        r.icon(k, IconShape.SQUARE, 48, themed = Styles.tokens(Style.TONAL, true, 0xFF40A040.toInt()))
        assertEquals(1, loads)
    }

    // The tile's edge is smoothed once, like a plain icon's: the glyph's clearing doesn't soften it again.
    @Config(sdk = [33, 36]) @Test fun themedTileEdgeIsSmoothedOnce() = runTest {
        val plainIcon = repo(adaptiveIcon()).icon(k, IconShape.CIRCLE, 48)
        val tile = repo(glyphInTheMiddle).icon(k, IconShape.CIRCLE, 48, themed = Styles.tokens(Style.TONAL, false))
        // Every partly covered pixel of the top-left quarter: the circle's soft edge. Filling and clearing round a shape
        // differ by up to a dozen levels; smoothing it twice takes 40–60 off a half-covered pixel.
        val edge = (0 until 24).flatMap { y -> (0 until 24).map { x -> x to y } }.filter { (x, y) -> alphaAt(plainIcon, x, y) in 1..254 }
        assertTrue("the edge has soft pixels", edge.size > 10)
        edge.forEach { (x, y) -> assertTrue("($x,$y) ${alphaAt(tile, x, y)} vs ${alphaAt(plainIcon, x, y)}", abs(alphaAt(tile, x, y) - alphaAt(plainIcon, x, y)) <= 16) }
    }

    // A single-colour layer that draws nothing: the app's drawing lifted onto the tile, as an app without one.
    @Config(sdk = [33, 36]) @Test fun emptySingleColourLayerFallsBackToTheDrawing() = runTest {
        val d = android.graphics.drawable.AdaptiveIconDrawable(ColorDrawable(Color.RED), InsetDrawable(ColorDrawable(Color.WHITE), 0.35f), ColorDrawable(Color.TRANSPARENT))
        val tonal = Styles.tokens(Style.TONAL, false)
        assertEquals("%08X".format(ThemedIcons.look(tonal, 0f).glyph), "%08X".format(pixelAt(repo(d).icon(k, IconShape.SQUARE, 48, themed = tonal), 24, 24)))
    }

    // Themed None with nothing to lift (a gradient): the app's own icon at 62 %, in its own colours.
    @Config(sdk = [33, 36]) @Test fun themedNoneFallsBackToItsIconAt62() = runTest {
        val b = repo(gradientIcon).icon(k, IconShape.NONE, 48, themed = Styles.tokens(Style.GLASS, false))
        val c = pixelAt(b, 14, 14)
        assertEquals(255, Color.alpha(c)); assertTrue("%08X: the gradient's blue end".format(c), Color.blue(c) > Color.red(c))
    }
}
