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

package io.github.rejeb.flexui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.Layers
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.fakeEntries
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeScreen
import io.github.rejeb.flexui.home.buildHome
import io.github.rejeb.flexui.home.toWindowDp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import kotlin.math.abs
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Big Board's backdrop: the prototype's faint blue lines every 64 dp across and 40 dp down (one pixel per dp here). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class BoardGridTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    /** The pixels of a 130 × 90 dp box of Big Board's background with [style]'s grid over it. */
    private fun drawn(style: Style): (Int, Int) -> Int {
        compose.setContent { Box(Modifier.testTag("box")) { Box(Modifier.size(130.dp, 90.dp).background(Color(0xFF00040C)).boardGrid(Styles.tokens(style, true))) } }
        compose.waitForIdle()
        val origin = compose.onNodeWithTag("box").fetchSemanticsNode().positionInWindow
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        return { x, y -> shot.getPixel(origin.x.toInt() + x, origin.y.toInt() + y) }
    }

    @Test fun gridLinesEvery64By40() {
        val px = drawn(Style.BOARD)
        val bg = 0xFF00040C.toInt()
        listOf(0 to 20, 64 to 20, 128 to 20, 20 to 0, 20 to 40, 20 to 80).forEach { (x, y) -> assertNotEquals("line at $x,$y", bg, px(x, y)) }
        listOf(32 to 20, 20 to 20, 63 to 39, 65 to 41).forEach { (x, y) -> assertEquals("cell at $x,$y", bg, px(x, y)) }
        // 45 % of the blue line colour over near-black (#15417A, give or take rounding): the crossings show.
        val line = px(0, 20)
        listOf(16 to 0x15, 8 to 0x41, 0 to 0x7A).forEach { (shift, want) -> assertTrue("channel $shift", abs((line shr shift and 255) - want) <= 1) }
    }

    @Test fun phoneHasNoGrid() {
        val px = drawn(Style.PHONE)
        assertEquals(0xFF00040C.toInt(), px(0, 20))
    }

    /** How many grids show on the home screen in [style], with each of: nothing open, the drawer, search, settings. */
    private fun grids(style: Style): List<Int> {
        val window = RuntimeEnvironment.getApplication().resources.configuration.toWindowDp()
        val built = buildHome(FlexSettings(style = style), fakeEntries(3), Styles.tokens(style, false), window)
        var layer by mutableStateOf<Layer?>(null)
        compose.setContent { FlexTheme(built.tokens) { HomeScreen(built.copy(layers = layer?.let { Layers().push(it) } ?: Layers()), HomeActions()) } }
        return listOf(null, Layer.Search, Layer.Settings(SettingsScreen.MAIN)).map {
            layer = it; compose.waitForIdle()
            compose.onAllNodesWithTag("boardGrid", useUnmergedTree = true).fetchSemanticsNodes().size
        }
    }

    // One layer: the home screen itself paints nothing (the wallpaper is the grid); the drawer, search and settings,
    // Flex UI's own full screens over it, keep theirs.
    @Test fun boardHomeDrawsNoBackgroundItsScreensDo() = assertEquals(listOf(0, 1, 1), grids(Style.BOARD))

    @Test fun phoneShowsNoGrid() = assertEquals(listOf(0, 0, 0), grids(Style.PHONE))
}
