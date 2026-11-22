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

package io.github.rejeb.flexui.notify

import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertEquals
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.core.settings.IconStyle
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.settings.settings
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Notifications › Badges previews draw the icon in the shape the user picked. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class BadgePreviewShapeTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val main = MainDispatcherRule()

    /** The Dot preview's pixels, from a drawing of the whole window. */
    private fun dotPreview(): List<Int> {
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        val b = compose.onNodeWithTag("preview-badge-DOT", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        return (b.top.toInt() until b.bottom.toInt()).flatMap { y -> (b.left.toInt() until b.right.toInt()).map { x -> shot.getPixel(x, y) } }
    }

    @Test fun badgePreviewFollowsTheChosenShape() {
        val graph = compose.settings(SettingsScreen.NOTIFICATIONS, FlexSettings(iconShapes = mapOf(Style.PHONE to IconShape.SQUARE)))
        compose.waitForIdle(); val square = dotPreview()
        graph.store.state.value = graph.store.state.value.copy(iconShapes = mapOf(Style.PHONE to IconShape.CIRCLE))
        compose.waitForIdle()
        assertFalse("the preview didn't change with the shape", square == dotPreview())
    }

    // The empty tile follows the icon style, as the home's icons do (plan 6's review): Big Board's tile when Big Board's
    // style is worn, under any theme; none when Big Board wears Normal. The tile's middle (no glow there) is its panel.
    private fun tileMiddle(): Int {
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        val b = compose.onNodeWithTag("preview-badge-DOT", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        return shot.getPixel(((b.left + b.right) / 2).toInt(), b.top.toInt() + 5 + 13)
    }
    private val boardPanel = "%08X".format(Styles.tokens(Style.BOARD, false).surface)
    @Test fun tonalWearingBigBoardsStyleShowsItsTile() {
        compose.settings(SettingsScreen.NOTIFICATIONS, FlexSettings(style = Style.TONAL, iconStyles = mapOf(Style.TONAL to IconStyle.BOARD)))
        compose.waitForIdle()
        assertEquals(boardPanel, "%08X".format(tileMiddle()))
    }
    @Test fun bigBoardWearingNormalShowsNoTile() {
        compose.settings(SettingsScreen.NOTIFICATIONS, FlexSettings(style = Style.BOARD, iconStyles = mapOf(Style.BOARD to IconStyle.NORMAL)))
        compose.waitForIdle()
        assertNotEquals(boardPanel, "%08X".format(tileMiddle()))
    }
}
