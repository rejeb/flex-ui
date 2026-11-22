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

import kotlin.math.roundToInt
import kotlin.math.abs
import androidx.compose.runtime.CompositionLocalProvider
import io.github.rejeb.flexui.core.style.GlassTints
import io.github.rejeb.flexui.theme.LocalCanBlur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import org.robolectric.RuntimeEnvironment
import androidx.compose.ui.test.onNodeWithTag
import io.github.rejeb.flexui.fakes.fakeEntries
import io.github.rejeb.flexui.theme.WindowBlur
import org.junit.Assert.assertTrue
import org.junit.After
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.Layers
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Glass's layers on the home, drawn as pixels. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassLayersTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val main = MainDispatcherRule()

    // Settings opened over the home sit on Glass's deep ink, never on the see-through tint (spec "Settings").
    @Test fun settingsLayerIsDeepInGlass() {
        val state = HomeUiState(
            settings = FlexSettings(style = Style.GLASS), tokens = Styles.tokens(Style.GLASS, false),
            layers = Layers(listOf(Layer.Settings(SettingsScreen.MAIN))),
        )
        compose.setContent { FlexTheme(state.tokens) { HomeScreen(state, HomeActions()) } }
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        // The left edge, outside every card: the layer's own backdrop.
        assertEquals(0xFF1A1033.toInt(), shot.getPixel(1, shot.height / 2))
    }

    @After fun reset() { WindowBlur.enabledForTest = null }

    private fun shot(): Bitmap {
        val v = compose.activity.window.decorView
        return Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { v.draw(Canvas(it)) } }
    }

    /** Glass's home over a stand-in wallpaper [under], then [layer] opened: where the home's search bar was, and beside it. */
    private fun searchBarUnder(layer: Layer, under: Int = 0xFF203040.toInt()): Pair<Int, Int> {
        WindowBlur.enabledForTest = true
        val window = RuntimeEnvironment.getApplication().resources.configuration.toWindowDp()
        val tokens = Styles.tokens(Style.GLASS, false)
        val base = buildHome(FlexSettings(style = Style.GLASS, searchBar = true), fakeEntries(3), tokens, window, emptyMap())
        var state by mutableStateOf(base)
        compose.setContent { Box(Modifier.fillMaxSize().background(Color(under))) { FlexTheme(state.tokens) { HomeScreen(state, HomeActions()) } } }
        compose.waitForIdle()
        val bar = compose.onNodeWithTag("searchBar").fetchSemanticsNode().boundsInWindow
        state = base.copy(layers = Layers(listOf(layer)))
        compose.waitForIdle()
        val y = ((bar.top + bar.bottom) / 2).toInt()
        return shot().let { it.getPixel(bar.left.toInt() + 60, y) to it.getPixel(1, y) }
    }

    // Android blurs only what's behind the window (the wallpaper): the home in it would show sharp through the drawer's
    // and search's tint, two grids at once. Under them, the home isn't drawn (final review).
    @Test fun glassSearchHidesTheHome() { val (inside, beside) = searchBarUnder(Layer.Search); assertEquals("%08X vs %08X".format(inside, beside), beside, inside) }

    // A popup's card is Glass's strong tint whatever the blur: what it covers (the home, the drawer) is in the same
    // window, never blurred, so a lighter tint would show it through (final review).
    @Test fun glassPopupCardIsSolid() {
        WindowBlur.enabledForTest = true
        val window = RuntimeEnvironment.getApplication().resources.configuration.toWindowDp()
        val tokens = Styles.tokens(Style.GLASS, false)
        val apps = fakeEntries(3)
        val state = buildHome(FlexSettings(style = Style.GLASS, searchBar = true), apps, tokens, window, emptyMap()).copy(layers = Layers(listOf(Layer.Popup(apps[0].key))))
        compose.setContent { Box(Modifier.fillMaxSize().background(Color.White)) { FlexTheme(state.tokens) { HomeScreen(state, HomeActions()) } } }
        compose.waitForIdle()
        val card = compose.onNodeWithTag("appPopup").fetchSemanticsNode().boundsInWindow
        val px = shot().getPixel(((card.left + card.right) / 2).toInt(), card.top.toInt() + 3)
        // Over white under the 40 % scrim: the strong tint (92 %) stays dark; the light one (55 %) is mid-grey.
        val sum = listOf(16, 8, 0).sumOf { px shr it and 0xFF }
        assertTrue("card %08X".format(px), sum < 0xC0)
    }

    // Search's tint follows the one blur value HomeActivity reads (LocalCanBlur), so it agrees with the window's blur.
    @Test fun searchTintFollowsTheBlur() {
        val bg = 0xFF203040.toInt()
        val state = HomeUiState(settings = FlexSettings(style = Style.GLASS), tokens = Styles.tokens(Style.GLASS, false))
        var can by mutableStateOf(true)
        compose.setContent {
            Box(Modifier.fillMaxSize().background(Color(bg))) {
                FlexTheme(state.tokens) { CompositionLocalProvider(LocalCanBlur provides can) { AppSearchSheet(state, HomeActions()) } }
            }
        }
        compose.waitForIdle()
        val light = shot().let { it.getPixel(1, it.height / 2) }
        can = false; compose.waitForIdle()
        val solid = shot().let { it.getPixel(1, it.height / 2) }
        assertNear(over(GlassTints.LAYER, bg), light); assertNear(over(GlassTints.LAYER_SOLID, bg), solid)
    }

    private fun over(argb: Int, under: Int): Int {
        val a = (argb ushr 24) / 255.0
        fun mix(shift: Int) = ((argb shr shift and 0xFF) * a + (under shr shift and 0xFF) * (1 - a)).roundToInt()
        return (0xFF shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
    }
    private fun assertNear(expected: Int, actual: Int) =
        assertTrue("%08X vs %08X".format(expected, actual), listOf(16, 8, 0).all { abs((expected shr it and 0xFF) - (actual shr it and 0xFF)) <= 2 })

    // ---- Deferred minors (plan 4) ----

    // Glass's search text over the wallpaper has the names' shadow, so it reads on a light wallpaper (Ink's paper left
    // set) as the names do. The other themes keep theirs: none on a pill of their own.
    @Test fun glassSearchTextHasAShadow() {
        assertEquals(androidx.compose.ui.graphics.Shadow(Color(0x73000000), androidx.compose.ui.geometry.Offset(0f, 1f), 3f), searchTextShadow(Styles.tokens(Style.GLASS, false)))
        assertEquals(null, searchTextShadow(Styles.tokens(Style.PHONE, false)))
    }

    // The popup card has Glass's white edge, as the panel card and the prototype's surfaces: its outermost pixel is
    // lighter than the card 3 dp in.
    @Test fun glassPopupHasAWhiteEdge() {
        val window = RuntimeEnvironment.getApplication().resources.configuration.toWindowDp()
        val apps = fakeEntries(3)
        val state = buildHome(FlexSettings(style = Style.GLASS, searchBar = true), apps, Styles.tokens(Style.GLASS, false), window, emptyMap()).copy(layers = Layers(listOf(Layer.Popup(apps[0].key))))
        compose.setContent { Box(Modifier.fillMaxSize().background(Color(0xFF203040))) { FlexTheme(state.tokens) { HomeScreen(state, HomeActions()) } } }
        compose.waitForIdle()
        val card = compose.onNodeWithTag("appPopup").fetchSemanticsNode().boundsInWindow
        val y = ((card.top + card.bottom) / 2).toInt()
        val b = shot()
        fun sum(c: Int) = listOf(16, 8, 0).sumOf { c shr it and 0xFF }
        val edge = b.getPixel(card.left.toInt(), y); val inside = b.getPixel(card.left.toInt() + 3, y)
        assertTrue("edge %08X vs inside %08X".format(edge, inside), sum(edge) > sum(inside) + 30)
    }
}
