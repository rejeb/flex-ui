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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.notify.NotificationItem
import io.github.rejeb.flexui.core.settings.CardStyle
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Owner, 2026-11-22: notification cards have rounded corners in every theme (Big Board's shapes are square elsewhere). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class RoundedCardsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun cardsAreRoundedInEveryTheme() {
        var setup by mutableStateOf(Style.BOARD to CardStyle.COMPACT)
        val items = listOf(
            NotificationItem("a1", "a", 0, "Ana", "See you at 8", 2, false, false, false),
            NotificationItem("b1", "b", 0, "Bob", "On my way", 1, false, false, false),
        )
        compose.setContent {
            val (s, c) = setup
            FlexTheme(Styles.tokens(s, true)) {
                Box(Modifier.width(300.dp).background(Color.Magenta).padding(8.dp)) { Cards(c, items, {}, {}, Modifier.testTag("cards")) }
            }
        }
        val magenta = android.graphics.Color.MAGENTA
        listOf(Style.BOARD, Style.PHONE).forEach { s ->
            listOf(CardStyle.COMPACT, CardStyle.STACKED, CardStyle.STACKS).forEach { c ->
                setup = s to c; compose.waitForIdle()
                val window = compose.activity.window.decorView
                val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
                val origin = compose.onNodeWithTag("cards").fetchSemanticsNode().positionInWindow
                fun px(x: Int, y: Int) = shot.getPixel(origin.x.toInt() + x, origin.y.toInt() + y)
                assertEquals("$s $c: the corner shows what's behind", magenta, px(1, 1))
                assertNotEquals("$s $c: the card itself is drawn", magenta, px(150, 12))
            }
        }
    }
}
