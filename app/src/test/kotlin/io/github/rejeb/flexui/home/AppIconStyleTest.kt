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

package io.github.rejeb.flexui.home

import io.github.rejeb.flexui.core.apps.IconColour

import androidx.compose.ui.test.assertCountEquals
import io.github.rejeb.flexui.theme.phoneTokens
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.foundation.background
import io.github.rejeb.flexui.core.style.ThemedIcons
import io.github.rejeb.flexui.core.settings.IconStyle
import androidx.compose.ui.graphics.toArgb
import io.github.rejeb.flexui.core.settings.IconShape
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.InsetDrawable
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.apps.IconRepository
import io.github.rejeb.flexui.apps.adaptiveIcon
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.fakeEntries
import io.github.rejeb.flexui.theme.FlexTheme
import io.github.rejeb.flexui.theme.LocalFlexTokens
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Icons drawn in the style picked for the theme in use (owner, 2026-11-28), under any theme. At mdpi, 1 dp = 1 px. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class AppIconStyleTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    /** A single-colour layer (black, the middle of the icon): its glyph is what each style tints. */
    private val glyphIcon get() = adaptiveIcon(InsetDrawable(ColorDrawable(Color.BLACK), 0.4f))
    private fun repo(icon: () -> android.graphics.drawable.Drawable = { glyphIcon }) =
        IconRepository(RuntimeEnvironment.getApplication(), source = { icon() }, worker = Dispatchers.Unconfined)

    /** One 48 px icon under [theme] with [s], on [under]; the window's pixels. */
    private fun shot(theme: Style, s: FlexSettings, icon: () -> android.graphics.drawable.Drawable = { glyphIcon }, under: Int = Color.DKGRAY): Bitmap {
        val t = Styles.tokens(theme, false); val r = repo(icon)
        compose.setContent {
            FlexTheme(t) {
                CompositionLocalProvider(LocalIconRepository provides r) {
                    Box(Modifier.background(androidx.compose.ui.graphics.Color(under)).testTag("icon")) { AppIcon(fakeEntries(1)[0], 48.dp, s.copy(style = theme), t) }
                }
            }
        }
        compose.waitForIdle()
        return window()
    }
    private fun window(): Bitmap {
        val v = compose.activity.window.decorView
        return Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { v.draw(Canvas(it)) } }
    }
    private fun at(b: Bitmap, x: Int, y: Int): Int {
        val r = compose.onNodeWithTag("icon").fetchSemanticsNode().boundsInWindow
        return b.getPixel(r.left.toInt() + x, r.top.toInt() + y)
    }
    private fun hex(c: Int) = "%08X".format(c)
    private val tile get() = compose.onAllNodesWithTag("iconTile", useUnmergedTree = true)

    // Big Board's tiles worn under Phone: its panel colour above the glyph (past the glow, a fifth of the icon).
    @Test fun boardStyleUnderPhoneDrawsTheTile() {
        val b = shot(Style.PHONE, FlexSettings(iconStyles = mapOf(Style.PHONE to IconStyle.BOARD), iconShapes = mapOf(Style.PHONE to IconShape.SQUARE)))
        tile.assertCountEquals(1)
        assertEquals(hex(Styles.tokens(Style.BOARD, false).surface), hex(at(b, 24, 12)))
    }

    // Big Board with Normal: the apps' own icons, no tile, outline or glow.
    @Test fun normalUnderBigBoardHasNoTile() {
        val b = shot(Style.BOARD, FlexSettings(iconStyles = mapOf(Style.BOARD to IconStyle.NORMAL), iconShapes = mapOf(Style.BOARD to IconShape.CIRCLE)), icon = { adaptiveIcon() })
        tile.assertCountEquals(0)
        assertEquals(hex(Color.BLUE), hex(at(b, 24, 24)))
    }

    // Each theme keeps its own style: Big Board's tiles come with Big Board and leave with it.
    @Test fun styleStaysWithItsTheme() {
        var s by mutableStateOf(FlexSettings(style = Style.TONAL, iconShapes = mapOf(Style.BOARD to IconShape.SQUARE)))
        val r = repo()
        compose.setContent {
            val t = Styles.tokens(s.style, false)
            FlexTheme(t) { CompositionLocalProvider(LocalIconRepository provides r) { AppIcon(fakeEntries(1)[0], 48.dp, s, t) } }
        }
        compose.waitForIdle(); tile.assertCountEquals(0)
        s = s.copy(style = Style.BOARD); compose.waitForIdle(); tile.assertCountEquals(1)
        s = s.copy(style = Style.TONAL); compose.waitForIdle(); tile.assertCountEquals(0)
    }

    // Phone's style under Glass: the phone's own colours (Material You, the phone's dark mode), not Glass's.
    @Config(sdk = [33]) @Test fun phoneStyleUnderGlassTakesThePhonesColours() {
        var expected: StyleTokens? = null
        val t = Styles.tokens(Style.GLASS, false); val r = repo()
        val s = FlexSettings(style = Style.GLASS, iconStyles = mapOf(Style.GLASS to IconStyle.PHONE), iconShapes = mapOf(Style.GLASS to IconShape.SQUARE))
        compose.setContent {
            expected = phoneTokens(androidx.compose.foundation.isSystemInDarkTheme())
            FlexTheme(t) { CompositionLocalProvider(LocalIconRepository provides r) { Box(Modifier.testTag("icon")) { AppIcon(fakeEntries(1)[0], 48.dp, s, t) } } }
        }
        compose.waitForIdle()
        assertNotEquals("test needs the phone's colours to differ", Styles.tokens(Style.PHONE, false).surface3, expected!!.surface3)
        assertEquals(hex(expected.surface3), hex(at(window(), 24, 4)))
    }

    // Android 12 has no single-colour layers: Glass's tile with the app's drawing lifted onto it, never an empty tile.
    @Config(sdk = [31]) @Test fun glassStyleOnAndroid12DrawsTheTile() {
        val legacy = { android.graphics.drawable.AdaptiveIconDrawable(ColorDrawable(Color.RED), InsetDrawable(ColorDrawable(Color.WHITE), 0.35f)) }
        val b = shot(Style.PHONE, FlexSettings(iconStyles = mapOf(Style.PHONE to IconStyle.GLASS), iconShapes = mapOf(Style.PHONE to IconShape.SQUARE)), icon = legacy)
        val start = ThemedIcons.look(Styles.tokens(Style.GLASS, false), 0f).fill.first()
        val corner = at(b, 1, 1)
        assertTrue("corner ${hex(corner)} vs ${hex(start)}", listOf(16, 8, 0).all { kotlin.math.abs((corner shr it and 0xFF) - (start shr it and 0xFF)) <= 8 })
        assertEquals(hex(Color.WHITE), hex(at(b, 24, 24)))
    }

    // None on Big Board's grid: Tonal's deep glyph reads against the grid, whose names are its soft blue, so it's
    // lightened towards that blue just enough (IconColour.bareGlyph), not replaced by it (owner, 2026-11-29).
    @Test fun bareGlyphReadsOnTheThemesWall() {
        val b = shot(Style.BOARD, FlexSettings(iconStyles = mapOf(Style.BOARD to IconStyle.TONAL)))
        assertEquals(hex(IconColour.bareGlyph(0xFF2323AE.toInt(), Styles.tokens(Style.BOARD, false).soft)), hex(at(b, 24, 24)))
    }

    // Tonal in light mode, None, themed: on the light drawer, Tonal's own deep glyph already reads, so it stays
    // (owner, 2026-11-29); it's never white on the light layer.
    @Config(sdk = [33]) @Test fun themedNoneInTheDrawerReadsOnTheLayer() {
        val repo = IconRepository(RuntimeEnvironment.getApplication(), source = { adaptiveIcon(InsetDrawable(ColorDrawable(Color.BLACK), 0.4f)) }, worker = Dispatchers.Unconfined)
        val t = Styles.tokens(Style.TONAL, false)
        val state = HomeUiState(settings = FlexSettings(style = Style.TONAL, iconShapes = mapOf(Style.TONAL to IconShape.NONE), iconStyles = mapOf(Style.TONAL to IconStyle.TONAL)), tokens = t)
        compose.setContent {
            FlexTheme(t) { CompositionLocalProvider(LocalIconRepository provides repo) { AppList(fakeEntries(1), "cell", state, HomeActions()) } }
        }
        compose.waitForIdle()
        val v = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { v.draw(Canvas(it)) } }
        val b = compose.onNodeWithTag("cell").fetchSemanticsNode().boundsInWindow
        // The icon (52 dp) sits 2 dp into the cell (the tag's bounds are inside the list's padding), centred: its middle is the glyph.
        val px = shot.getPixel(((b.left + b.right) / 2).toInt(), b.top.toInt() + 2 + 26)
        assertEquals("%08X".format(IconColour.bareGlyph(0xFF2323AE.toInt(), onOverlay(t).toArgb())), "%08X".format(px))
        assertEquals("%08X".format(0xFF2323AE.toInt()), "%08X".format(px))
    }

    // Phone's themed tiles take the phone's own colours (what FlexTheme provides), not the fixed defaults, so they
    // follow dark mode and Material You.
    @Config(sdk = [33]) @Test fun themedPhoneTakesThePhonesColours() {
        val repo = IconRepository(RuntimeEnvironment.getApplication(), source = { adaptiveIcon(InsetDrawable(ColorDrawable(Color.BLACK), 0.4f)) }, worker = Dispatchers.Unconfined)
        val fixed = Styles.tokens(Style.PHONE, false)
        var phone: StyleTokens? = null
        compose.setContent {
            FlexTheme(fixed) {
                phone = LocalFlexTokens.current
                CompositionLocalProvider(LocalIconRepository provides repo) {
                    Box(Modifier.testTag("icon")) { AppIcon(fakeEntries(1)[0], 48.dp, FlexSettings(iconStyles = mapOf(Style.PHONE to IconStyle.PHONE)), fixed) }
                }
            }
        }
        compose.waitForIdle()
        assertNotEquals("test needs the phone's colours to differ", fixed.surface3, phone!!.surface3)
        val v = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { v.draw(Canvas(it)) } }
        val b = compose.onNodeWithTag("icon").fetchSemanticsNode().boundsInWindow
        // Inside the circle (Phone's own shape), above the glyph: the tile's fill.
        assertEquals("%08X".format(phone.surface3), "%08X".format(shot.getPixel(b.left.toInt() + 24, b.top.toInt() + 4)))
    }

    // Ink's style under Glass (dark): on Ink's paper, never black on dark (final review, plan 6). Under Ink: no fill.
    @Test fun inkStyleUnderGlassSitsOnPaper() {
        val b = shot(Style.GLASS, FlexSettings(iconStyles = mapOf(Style.GLASS to IconStyle.INK)))
        assertEquals(hex(Styles.tokens(Style.INK, false).surface), hex(at(b, 24, 6)))
    }
    @Test fun inkStyleUnderInkHasNoFill() {
        val b = shot(Style.INK, FlexSettings(iconStyles = mapOf(Style.INK to IconStyle.INK), iconShapes = mapOf(Style.INK to IconShape.CIRCLE)))
        assertEquals(hex(Color.DKGRAY), hex(at(b, 24, 6)))
    }

    // Big Board's grid is a known dark place: Normal's None lifts a black drawing into the names' soft blue there.
    private val blackOnWhite = { android.graphics.drawable.AdaptiveIconDrawable(ColorDrawable(Color.WHITE), InsetDrawable(ColorDrawable(Color.BLACK), 0.35f)) }
    @Test fun boardGridIsADarkPlace() {
        val b = shot(Style.BOARD, FlexSettings(iconStyles = mapOf(Style.BOARD to IconStyle.NORMAL)), icon = blackOnWhite)
        assertEquals(hex(Styles.tokens(Style.BOARD, false).soft), hex(at(b, 24, 24)))
    }
    // A photo wallpaper isn't known: None keeps the drawing's own colours, as before.
    @Test fun phoneWallpaperKeepsTheDrawingsColours() {
        val b = shot(Style.PHONE, FlexSettings(iconShapes = mapOf(Style.PHONE to IconShape.NONE)), icon = blackOnWhite)
        assertEquals(hex(Color.BLACK), hex(at(b, 24, 24)))
    }

    // A white bare glyph on the wallpaper has the names' shadow under it (deferred minor, plan 5): on a light
    // wallpaper the glyph stays readable, as the names do.
    @Test fun whiteBareGlyphsHaveAShadow() {
        val b = shot(Style.PHONE, FlexSettings(iconStyles = mapOf(Style.PHONE to IconStyle.GLASS), iconShapes = mapOf(Style.PHONE to IconShape.NONE)), under = 0xFFDDDDDD.toInt())
        val below = (24 until 47).map { at(b, 24, it) }.first { it != Color.WHITE }
        assertTrue("under the glyph: ${hex(below)}", (below and 0xFF) < 0xDD)
    }

    // ---- Through the home's own cell (plan 7's review: AppCell passed the names' white, so the home never counted as
    // the wallpaper) ----

    /** One home cell (no name) of a 48 px icon under [theme] with [s], on [under]; its icon starts 2 px in. */
    private fun cellShot(theme: Style, s: FlexSettings, icon: () -> android.graphics.drawable.Drawable = { glyphIcon }, under: Int = Color.DKGRAY): Bitmap {
        val t = Styles.tokens(theme, false); val r = repo(icon)
        val state = HomeUiState(settings = s.copy(style = theme), tokens = t)
        compose.setContent {
            FlexTheme(t) {
                CompositionLocalProvider(LocalIconRepository provides r) {
                    Box(Modifier.background(androidx.compose.ui.graphics.Color(under)).testTag("icon")) { AppCell(fakeEntries(1)[0], state, {}, null, label = false, iconSize = 48.dp) }
                }
            }
        }
        compose.waitForIdle()
        return window()
    }
    @Test fun homeCellsWhiteBareGlyphHasAShadow() {
        val b = cellShot(Style.PHONE, FlexSettings(iconStyles = mapOf(Style.PHONE to IconStyle.GLASS), iconShapes = mapOf(Style.PHONE to IconShape.NONE)), under = 0xFFDDDDDD.toInt())
        val below = (26 until 49).map { at(b, 26, it) }.first { it != Color.WHITE }
        assertTrue("under the glyph: ${hex(below)}", (below and 0xFF) < 0xDD)
    }
    @Test fun homeCellOnAPhotoWallpaperKeepsTheDrawingsColours() {
        val b = cellShot(Style.PHONE, FlexSettings(iconShapes = mapOf(Style.PHONE to IconShape.NONE)), icon = blackOnWhite)
        assertEquals(hex(Color.BLACK), hex(at(b, 26, 26)))
    }
    // The drawer is a known place: its cells still pass the text colour (a dark drawing on Phone's dark drawer lightens).
    @Test fun drawerCellsStillPassTheirTextColour() {
        val t = Styles.tokens(Style.PHONE, false); val r = repo(blackOnWhite)
        val state = HomeUiState(settings = FlexSettings(iconShapes = mapOf(Style.PHONE to IconShape.NONE)), tokens = t)
        compose.setContent {
            FlexTheme(t) {
                CompositionLocalProvider(LocalIconRepository provides r) {
                    Box(Modifier.background(androidx.compose.ui.graphics.Color(Color.BLACK)).testTag("icon")) {
                        AppCell(fakeEntries(1)[0], state, {}, null, label = false, iconSize = 48.dp, labelColour = androidx.compose.ui.graphics.Color.White)
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(hex(Color.WHITE), hex(at(window(), 26, 26)))
    }
}
