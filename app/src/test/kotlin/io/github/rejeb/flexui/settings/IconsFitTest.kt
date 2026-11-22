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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import io.github.rejeb.flexui.core.settings.IconStyle
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * On a small phone: each shape's name shows whole under it, in Big Board's wide font and in large text (final review),
 * and the six styles stay in one row (owner, 2026-11-28).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h640dp")
class IconsFitTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val main = MainDispatcherRule()

    private fun namesFit() = IconShape.entries.forEach { s ->
        val name = RuntimeEnvironment.getApplication().getString(s.label)
        val drawn = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(name, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(drawn)
        val layout = drawn.first()
        assertFalse("$name is cut", layout.hasVisualOverflow || layout.isLineEllipsized(0))
    }

    @Test fun namesFitInBigBoardsFont() { compose.settings(SettingsScreen.ICONS, FlexSettings(style = Style.BOARD)); namesFit() }

    @Test fun namesFitInLargeText() { RuntimeEnvironment.setFontScale(1.3f); compose.settings(SettingsScreen.ICONS); namesFit() }

    @Test fun sixStylesFitOnASmallPhone() {
        RuntimeEnvironment.setFontScale(1.3f); compose.settings(SettingsScreen.ICONS)
        val width = compose.onRoot().fetchSemanticsNode().size.width
        val min = with(compose.density) { 40.dp.toPx() }
        IconStyle.entries.forEach { st ->
            val n = compose.onNodeWithTag("style-${st.name}").fetchSemanticsNode()
            assertTrue("${st.name} is ${n.size.width} px", n.size.width >= min)
            assertTrue("${st.name} ends at ${n.boundsInRoot.right}", n.boundsInRoot.right <= width)
        }
        val ys = IconStyle.entries.map { compose.onNodeWithTag("style-${it.name}").fetchSemanticsNode().boundsInRoot.top }
        assertEquals("one row", 1, ys.distinct().size)
    }
}
