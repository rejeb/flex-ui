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
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.settings.BadgeStyle
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.home.composeShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Big Board's ring badge follows its icons' shape, here squircle (drawn and read back, one pixel per dp). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class BoardRingTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun boardRingFollowsItsIconsShape() {
        val t = Styles.tokens(Style.BOARD, true)
        compose.setContent {
            Box(Modifier.size(100.dp).background(Color.Black).testTag("cell")) {
                Box(Modifier.size(60.dp).align(Alignment.Center)) { Badge(BadgeStyle.RING, 1, t, 60.dp, composeShape(IconShape.SQUIRCLE)) }
            }
        }
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        val origin = compose.onNodeWithTag("cell").fetchSemanticsNode().positionInWindow
        fun px(x: Int, y: Int) = shot.getPixel(origin.x.toInt() + x, origin.y.toInt() + y)
        // The ring spans 15..85 (the icon plus 5 dp each side); its edge is red, its corner is cut like the icon's.
        assertEquals("edge", t.badge, px(50, 16))
        assertNotEquals("corner", t.badge, px(16, 16))
    }
}
