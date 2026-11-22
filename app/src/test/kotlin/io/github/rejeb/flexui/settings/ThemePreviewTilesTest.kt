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

package io.github.rejeb.flexui.settings

import kotlin.math.pow
import kotlin.math.min
import kotlin.math.max
import org.junit.Assert.assertTrue
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The theme cards' small home shows each theme's own icons: Big Board's are bare glyphs, no tiles (its own shape is
 * None, owner 2026-11-28; final review).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "xhdpi")
class ThemePreviewTilesTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    /** How many of the preview's pixels are the theme's tile colour. */
    private fun tilePixels(style: Style): Int {
        compose.setContent { ThemePreview(style, seed = null) }
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        val b = compose.onNodeWithTag("themePreview", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val tile = Styles.tokens(style, false).surface3
        return (b.top.toInt() until b.bottom.toInt()).sumOf { y -> (b.left.toInt() until b.right.toInt()).count { x -> shot.getPixel(x, y) == tile } }
    }

    @Test fun bigBoardShowsGlyphsWithoutTiles() = assertEquals(0, tilePixels(Style.BOARD))

    // Glass's stand-in wallpaper is dark and vivid, not its white accent fading to grey: its white clock and tiles show
    // (final review). At xhdpi the 1 dp edge is 2 px and the content starts 12 px in: 4 px in is the wallpaper.
    @Test fun glassPreviewSitsOnADarkWall() {
        compose.setContent { ThemePreview(Style.GLASS, seed = null) }
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        val b = compose.onNodeWithTag("themePreview", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        listOf(b.top.toInt() + 24, ((b.top + b.bottom) / 2).toInt(), b.bottom.toInt() - 24).forEach { y ->
            val wall = shot.getPixel(b.left.toInt() + 4, y)
            assertTrue("wall %08X at $y".format(wall), contrast(0xFFFFFFFF.toInt(), wall) >= 4.5)
        }
    }

    private fun luminance(argb: Int): Double {
        fun ch(shift: Int) = (argb shr shift and 0xFF) / 255.0
        fun lin(c: Double) = if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        return 0.2126 * lin(ch(16)) + 0.7152 * lin(ch(8)) + 0.0722 * lin(ch(0))
    }
    private fun contrast(a: Int, b: Int): Double { val (la, lb) = luminance(a) to luminance(b); return (max(la, lb) + 0.05) / (min(la, lb) + 0.05) }
}
