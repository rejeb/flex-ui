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

import kotlin.math.roundToInt
import kotlin.math.pow
import kotlin.math.min
import kotlin.math.max
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import io.github.rejeb.flexui.FlexApplication
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Glass's panel card: the deep tint over the wallpaper blend, not see-through white (spec "Panel"). At mdpi, 1 dp = 1 px. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class GlassPanelTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val main = MainDispatcherRule()

    @Test fun glassCardIsTintedOverTheBlend() {
        // A bright wallpaper, so a see-through white card would read lighter than the blend around it.
        val graph = FakeAppGraph().also { it.wallpaper.colors = listOf(0xFFD03030.toInt(), 0xFF3050C0.toInt()) }
        (RuntimeEnvironment.getApplication() as FlexApplication).graph = graph
        val state = HomeUiState(settings = FlexSettings(style = Style.GLASS), tokens = Styles.tokens(Style.GLASS, false))
        compose.setContent { FlexTheme(state.tokens) { PanelHost(state, null, HomeActions()) } }
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        val b = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInWindow
        val y = ((b.top + b.bottom) / 2).toInt()
        val card = shot.getPixel(b.left.toInt() + 4, y)
        val around = shot.getPixel(b.left.toInt() - 4, y)
        fun ch(c: Int, shift: Int) = c shr shift and 0xFF
        assertTrue("card %08X is dark".format(card), listOf(16, 8, 0).all { ch(card, it) < 0x80 })
        assertTrue("card %08X darker than the blend %08X".format(card, around), listOf(16, 8, 0).sumOf { ch(card, it) } < listOf(16, 8, 0).sumOf { ch(around, it) })
    }

    // A near-white wallpaper: nothing is blurred behind the panel, so its card is Glass's strong tint and even its dim
    // text reads (final review: the light tint left it at about 2.6:1).
    @Test fun glassCardReadsOnABrightBlend() {
        val graph = FakeAppGraph().also { it.wallpaper.colors = listOf(0xFFF4F4F4.toInt(), 0xFFFFFFFF.toInt()) }
        (RuntimeEnvironment.getApplication() as FlexApplication).graph = graph
        val t = Styles.tokens(Style.GLASS, false)
        val state = HomeUiState(settings = FlexSettings(style = Style.GLASS), tokens = t)
        compose.setContent { FlexTheme(state.tokens) { PanelHost(state, null, HomeActions()) } }
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        val b = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInWindow
        val card = shot.getPixel(b.left.toInt() + 4, ((b.top + b.bottom) / 2).toInt())
        val dim = over(t.dim, card)
        assertTrue("dim %08X on %08X".format(dim, card), contrast(dim, card) >= 4.5)
    }

    /** [argb] drawn over the opaque [under], as one opaque ARGB. */
    private fun over(argb: Int, under: Int): Int {
        val a = (argb ushr 24) / 255.0
        fun mix(shift: Int) = ((argb shr shift and 0xFF) * a + (under shr shift and 0xFF) * (1 - a)).roundToInt()
        return (0xFF shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
    }

    private fun luminance(argb: Int): Double {
        fun ch(shift: Int) = (argb shr shift and 0xFF) / 255.0
        fun lin(c: Double) = if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        return 0.2126 * lin(ch(16)) + 0.7152 * lin(ch(8)) + 0.0722 * lin(ch(0))
    }
    private fun contrast(a: Int, b: Int): Double { val (la, lb) = luminance(a) to luminance(b); return (max(la, lb) + 0.05) / (min(la, lb) + 0.05) }
}
