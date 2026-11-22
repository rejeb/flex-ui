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

import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import io.github.rejeb.flexui.apps.serial
import io.github.rejeb.flexui.core.apps.AppCategory
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.BadgeStyle
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.home.AppCell
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Ink's badges: red with a 2 dp ring of paper around the mark (spec "Ink"), drawn as pixels. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "xhdpi")
class InkBadgeRingTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val main = MainDispatcherRule()
    private val chat = AppKey.of("com.chat", "com.chat.Main", serial(0))

    // The count's pill gets the ring too (spec "a 2 dp paper ring around dots and counts"; final review).
    @Test fun inkCountHasAPaperRing() {
        val state = HomeUiState(settings = FlexSettings(badge = BadgeStyle.COUNT, style = Style.INK), tokens = Styles.tokens(Style.INK, false), badges = mapOf(chat to 3))
        // Room above and right of the icon: the pill sits partly outside it.
        compose.setContent { FlexTheme(state.tokens) { Box(Modifier.padding(24.dp)) { AppCell(AppEntry(chat, "Messages", AppCategory.SOCIAL, 0, null), state, {}, {}) } } }
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        val node = compose.onNodeWithTag("badge-COUNT", useUnmergedTree = true).fetchSemanticsNode()
        val red = Styles.tokens(Style.INK, false).badge
        // The pill's middle column (the tag sits before its offset): from well above, the top of the red pill, over the digit.
        val x = (node.positionInWindow.x + 9 * 2 + node.size.width / 2f).toInt()
        val from = (node.positionInWindow.y - 24).toInt().coerceAtLeast(0)
        val pillTop = (from until from + 80).first { shot.getPixel(x, it) == red }
        assertEquals(0xFFF4F1EA.toInt(), shot.getPixel(x, pillTop - 2))
    }

    @Test fun inkDotHasAPaperRing() {
        val state = HomeUiState(settings = FlexSettings(badge = BadgeStyle.DOT, style = Style.INK), tokens = Styles.tokens(Style.INK, false), badges = mapOf(chat to 1))
        compose.setContent { FlexTheme(state.tokens) { AppCell(AppEntry(chat, "Messages", AppCategory.SOCIAL, 0, null), state, {}, {}) } }
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        // The mark's box before its offset (the tag sits first in its modifiers); search its middle column, from well
        // above, for the top of the red mark: 1 dp (2 px at xhdpi) above it is the ring.
        val node = compose.onNodeWithTag("badge-DOT", useUnmergedTree = true).fetchSemanticsNode()
        val x = (node.positionInWindow.x + 3 * 2 + node.size.width / 2f).toInt()
        val red = Styles.tokens(Style.INK, false).badge
        val from = (node.positionInWindow.y - 12).toInt().coerceAtLeast(0)
        val markTop = (from until from + 60).first { shot.getPixel(x, it) == red }
        assertEquals(0xFFF4F1EA.toInt(), shot.getPixel(x, markTop - 2))
    }
}
