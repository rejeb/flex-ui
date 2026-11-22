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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.notify.NotificationItem
import io.github.rejeb.flexui.core.settings.CardStyle
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.GlassTints
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * Glass's Stacks: the front card is opaque, so the cards peeking behind it don't show through (plan 4's side-effect
 * fix, pinned here: deferred minor). At mdpi, 1 dp is 1 px.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class GlassStacksTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun glassStackedCardsHideTheirPeeks() {
        val items = listOf(
            NotificationItem("a1", "a", 0, "Ana", "See you at 8", 3, false, false, false),
            NotificationItem("a2", "a", 0, "Ana", "Running late", 2, false, false, false),
            NotificationItem("a3", "a", 0, "Ana", "Hello", 1, false, false, false),
        )
        val glass = Styles.tokens(Style.GLASS, false)
        compose.setContent {
            FlexTheme(glass) {
                Box(Modifier.width(300.dp).background(Color(0xFF203040)).padding(8.dp)) { Cards(CardStyle.STACKS, items, {}, {}, Modifier.testTag("cards")) }
            }
        }
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        val node = compose.onNodeWithTag("cards").fetchSemanticsNode()
        val o = node.positionInWindow
        fun px(x: Int, y: Int) = shot.getPixel(o.x.toInt() + x, o.y.toInt() + y)
        // The front card's own colour (Material's opaque container in Glass) where the first peek's left edge and top
        // edge run under it (as InkStacksTest's points).
        val front = Color(glass.surface3).compositeOver(Color(GlassTints.SETTINGS)).toArgb()
        listOf(10 to node.size.height / 2, 100 to 6).forEach { (x, y) ->
            val c = px(x, y)
            assertTrue("(%d,%d) %08X vs the front card %08X".format(x, y, c, front), listOf(16, 8, 0).all { abs((c shr it and 0xFF) - (front shr it and 0xFF)) <= 3 })
        }
    }
}
