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

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.notify.NotificationItem
import io.github.rejeb.flexui.core.settings.CardStyle
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Ink's Stacks: the front card and the cards peeking behind it are filled (the prototype's `.st-card` and `.peek`), so
 * the peeks' outlines don't run across the front card (final review). At mdpi, 1 dp is 1 px.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class InkStacksTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun theFrontCardHidesThePeeks() {
        val items = listOf(
            NotificationItem("a1", "a", 0, "Ana", "See you at 8", 3, false, false, false),
            NotificationItem("a2", "a", 0, "Ana", "Running late", 2, false, false, false),
            NotificationItem("a3", "a", 0, "Ana", "Hello", 1, false, false, false),
        )
        val ink = Styles.tokens(Style.INK, false)
        compose.setContent {
            FlexTheme(ink) {
                Box(Modifier.width(300.dp).background(Color(0xFFF4F1EA)).padding(8.dp)) { Cards(CardStyle.STACKS, items, {}, {}, Modifier.testTag("cards")) }
            }
        }
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        val node = compose.onNodeWithTag("cards").fetchSemanticsNode()
        val o = node.positionInWindow
        fun px(x: Int, y: Int) = shot.getPixel(o.x.toInt() + x, o.y.toInt() + y)
        // The first peek's straight left edge (10 dp in, halfway down, left of the text) and its top edge (6 dp down,
        // in the front card's top padding).
        assertEquals("first peek's side", ink.surface, px(10, node.size.height / 2))
        assertEquals("first peek's top", ink.surface, px(100, 6))
    }
}
