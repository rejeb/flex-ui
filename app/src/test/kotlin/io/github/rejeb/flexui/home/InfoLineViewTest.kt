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

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.rejeb.flexui.core.info.InfoGlyph
import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.info.InfoValue
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** The line under the time: the date, then the chosen items in order, on one line, as many as fit. */
// Real text measuring (fonts), as on a phone.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class InfoLineViewTest {
    @get:Rule val compose = createComposeRule()
    private val t = Styles.tokens(Style.PHONE, false)
    private val battery = InfoValue(InfoItem.BATTERY, "84%", InfoGlyph.BATTERY)
    private val alarm = InfoValue(InfoItem.ALARM, "07:00", InfoGlyph.ALARM)

    private fun line(info: List<InfoValue>, width: Int = 360, fontScale: Float = 1f) {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale)) {
                FlexTheme(t) { InfoLineView("Sat 21 Nov", info, TextStyle(fontSize = 13.sp), Modifier.width(width.dp)) }
            }
        }
        compose.waitForIdle()
    }

    private fun shown(): List<String> = compose.onAllNodesWithTag("infoText", useUnmergedTree = true).fetchSemanticsNodes()
        .map { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString("") { it.text } }

    @Test fun onlyDateWhenNothingToShow() {
        line(emptyList()); assertEquals(listOf("Sat 21 Nov"), shown())
        compose.onAllNodesWithTag("infoDot", useUnmergedTree = true).fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
    }

    @Test fun itemsInOrderJoinedByDot() {
        line(listOf(battery, alarm)); assertEquals(listOf("Sat 21 Nov", "84%", "07:00"), shown())
        assertEquals(2, compose.onAllNodesWithTag("infoDot", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    // A narrow window with a large font: the date stays, on one line; the items that don't fit are left out.
    @Test fun narrowWindowKeepsDateOnOneLine() {
        line(listOf(battery, alarm), width = 120, fontScale = 2f)
        assertEquals(listOf("Sat 21 Nov"), shown())
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("Sat 21 Nov", useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        assertEquals(1, layouts.first().lineCount)
    }

    // An event's long title is cut short with "…" when it is the last item.
    @Test fun lastLongItemEllipsizes() {
        val event = InfoValue(InfoItem.EVENT, "14:00 " + "Very long meeting title ".repeat(6), InfoGlyph.EVENT, long = true)
        line(listOf(battery, event))
        assertEquals(3, shown().size)
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(event.text, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        assertTrue(layouts.first().hasVisualOverflow)
    }
}
