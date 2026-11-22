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

import android.graphics.drawable.InsetDrawable

import io.github.rejeb.flexui.core.settings.AppKey

import io.github.rejeb.flexui.core.apps.AppCategory

import io.github.rejeb.flexui.core.apps.AppEntry

import io.github.rejeb.flexui.fakes.MainDispatcherRule
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import org.junit.Assert.assertTrue
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import io.github.rejeb.flexui.apps.IconRepository
import io.github.rejeb.flexui.apps.adaptiveIcon
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.IconStyle
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.fakeEntries
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.home.LocalIconRepository
import io.github.rejeb.flexui.theme.FlexTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The style options as pixels: Flex UI's icon drawn in each style (owner, 2026-11-29). At mdpi, 1 dp = 1 px. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class IconsStylePreviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val main = MainDispatcherRule()

    private val apps = fakeEntries(listOf("Phone", "Notes"))
    private val flex = AppEntry(AppKey.of(RuntimeEnvironment.getApplication().packageName, "io.github.rejeb.flexui.settings.SettingsActivity", 0), "Flex UI", AppCategory.OTHER, 0, null)

    /**
     * The Icons screen under [s]: Flex UI all green with a black glyph in the middle as its single-colour layer
     * ([flexIcon]), every other app the red and blue test icon.
     */
    private fun open(s: FlexSettings, flexIcon: android.graphics.drawable.Drawable = AdaptiveIconDrawable(ColorDrawable(Color.GREEN), ColorDrawable(Color.GREEN))): Bitmap {
        val repo = IconRepository(RuntimeEnvironment.getApplication(), source = { key ->
            if (key == flex.key) flexIcon else adaptiveIcon()
        }, worker = Dispatchers.Unconfined)
        val t = Styles.tokens(s.style, false)
        val state = HomeUiState(settings = s, tokens = t, apps = apps + flex, dock = listOf(apps[0]), pages = listOf(listOf(apps[1])))
        compose.setContent { FlexTheme(t) { CompositionLocalProvider(LocalIconRepository provides repo) { IconsSettings(state, {}) } } }
        compose.waitForIdle()
        val v = compose.activity.window.decorView
        return Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { v.draw(Canvas(it)) } }
    }
    private fun centre(st: IconStyle): Pair<Int, Int> {
        val b = compose.onNodeWithTag("style-${st.name}").fetchSemanticsNode().boundsInWindow
        return ((b.left + b.right) / 2).toInt() to ((b.top + b.bottom) / 2).toInt()
    }
    private fun hex(c: Int) = "%08X".format(c)

    // Normal is Flex UI's own icon.
    @Test fun stylesShowFlexUi() {
        val shot = open(FlexSettings())
        val (x, y) = centre(IconStyle.NORMAL)
        assertEquals(hex(Color.GREEN), hex(shot.getPixel(x, y)))
    }

    // Ink starts on None (owner, 2026-11-29): the options are drawn as the home draws them, bare glyphs with no tile,
    // and Phone's, Tonal's, Ink's and Glass's glyphs are four colours.
    @Config(sdk = [33]) @Test fun underNoneStylesAreFourGlyphs() {
        val glyph = AdaptiveIconDrawable(ColorDrawable(Color.GREEN), ColorDrawable(Color.GREEN), InsetDrawable(ColorDrawable(Color.BLACK), 0.3f))
        val shot = open(FlexSettings(style = Style.INK), glyph)
        val (gx, gy) = centre(IconStyle.GLASS)
        val card = shot.getPixel(gx, compose.onNodeWithTag("style-GLASS").fetchSemanticsNode().boundsInWindow.top.toInt() + 2)
        assertEquals("no tile round Glass's glyph", hex(card), hex(shot.getPixel(gx - 17, gy)))
        val colours = listOf(IconStyle.PHONE, IconStyle.TONAL, IconStyle.INK, IconStyle.GLASS).map { centre(it).let { (x, y) -> shot.getPixel(x, y) } }
        assertEquals(colours.map(::hex).toString(), 4, colours.toSet().size)
        assertTrue("the glyphs aren't the card", card !in colours)
    }

    // An unpicked None mark is as faint as the other unpicked shapes (deferred minor, plan 1b): Tonal picks the squircle.
    @Test fun unpickedNoneIsAsFaintAsTheOthers() {
        val shot = open(FlexSettings(style = Style.TONAL))
        fun mark(s: String): Int {
            val b = compose.onNodeWithTag("shape-$s").fetchSemanticsNode().boundsInWindow
            return shot.getPixel(((b.left + b.right) / 2).toInt(), b.top.toInt() + 10 + 18)
        }
        val circle = mark("CIRCLE"); val none = mark("NONE")
        assertTrue("none ${hex(none)} vs circle ${hex(circle)}", listOf(16, 8, 0).all { kotlin.math.abs((none shr it and 0xFF) - (circle shr it and 0xFF)) <= 8 })
    }

    // No wallpaper colours (none in tests): the preview is dark under Phone, so its white names read (deferred minor, plan 2).
    @Test fun previewIsDarkWithoutWallpaperColours() {
        val shot = open(FlexSettings())
        val b = compose.onNodeWithTag("iconsPreview").fetchSemanticsNode().boundsInWindow
        val c = shot.getPixel(b.left.toInt() + 30, b.top.toInt() + 6)
        assertTrue(hex(c), listOf(16, 8, 0).all { (c shr it and 0xFF) < 0x60 })
    }
}
