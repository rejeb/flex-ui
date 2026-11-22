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

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import io.github.rejeb.flexui.core.info.InfoGlyph
import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.info.InfoValue
import io.github.rejeb.flexui.core.settings.Style
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.theme.FlexTheme
import io.github.rejeb.flexui.theme.glanceDate
import io.github.rejeb.flexui.theme.glanceTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale

/** The top of the home screen: a large time and the date, fixed above the pages, in both themes. */
@RunWith(RobolectricTestRunner::class)
class GlanceTest {
    @get:Rule val compose = createComposeRule()

    /** Saturday 21 November 2026 at [hour]:[minute], on this machine's clock. */
    private fun at(hour: Int, minute: Int): Long = Calendar.getInstance().apply { clear(); set(2026, Calendar.NOVEMBER, 21, hour, minute) }.timeInMillis

    @Test fun twentyFourHourTime() {
        assertEquals("13:05", glanceTime(at(13, 5), true, Locale.UK))
        assertEquals("09:05", glanceTime(at(9, 5), true, Locale.UK))
    }

    // The prototype's clock has no AM/PM: it is left out, wherever the language puts it.
    @Test fun twelveHourTimeHasNoMarker() {
        listOf(Locale.US, Locale.KOREA, Locale.JAPAN).forEach { assertEquals(it.toString(), "1:05", glanceTime(at(13, 5), false, it)) }
    }

    @Test fun dateIsShortWeekdayDayMonth() = assertEquals("Sat 21 Nov", glanceDate(at(12, 0), Locale.UK))

    private fun glance(style: Style, info: List<InfoValue> = emptyList()) {
        compose.setContent { FlexTheme(Styles.tokens(style, false)) { Glance(Styles.tokens(style, false), at(13, 5), info = info) } }
        compose.waitForIdle()
    }

    private fun clockSize(): Float {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithTag("glanceTime", useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        return layouts.first().layoutInput.style.fontSize.value
    }

    // A smaller clock: it shouldn't take much of the screen.
    @Test fun clockIs40ForPhone() { glance(Style.PHONE); assertEquals(40f, clockSize()) }
    @Test fun clockIs48ForBoard() { glance(Style.BOARD); assertEquals(48f, clockSize()) }

    // TalkBack reads the time, the date and the items shown, as one item; the dots between them are decoration.
    @Test fun talkBackReadsTimeDateAndItems() {
        glance(Style.PHONE, listOf(InfoValue(InfoItem.BATTERY, "84%", InfoGlyph.BATTERY)))
        val texts = compose.onNodeWithTag("glanceClock").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        assertEquals(listOf(glanceDate(at(13, 5), Locale.getDefault()), "84%"), texts.drop(1))
    }

    @Test fun boardHasTheBlinkingCursor() { glance(Style.BOARD); compose.onNodeWithTag("glanceCursor", useUnmergedTree = true).assertExists() }

    @Test fun phoneHasNoCursor() { glance(Style.PHONE); compose.onNodeWithTag("glanceCursor", useUnmergedTree = true).assertDoesNotExist() }

    // TalkBack reads the time and the date as one item; the cursor is decoration.
    @Test fun talkBackReadsTimeAndDateTogether() {
        glance(Style.BOARD)
        val texts = compose.onNodeWithTag("glanceClock").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        assertEquals(2, texts.size)
        assertTrue(texts[0], texts[0].endsWith(":05"))
        assertTrue(texts.none { "_" in it })
    }

    private fun y(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y

    // The time stays put while the pages move under it.
    @Test fun theTopStaysWhenPaging() {
        compose.showHome(apps = 40, cols = 4, rows = 5)
        val before = y("glance")
        assertTrue(before < y("pages"))
        compose.onNodeWithTag("pages").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertEquals(before, y("glance"))
    }

    // A phone turned on its side has no room for it: the app grid keeps its rows.
    @Config(qualifiers = "w780dp-h360dp-land")
    @Test fun shortWindowsLeaveOutTheTop() {
        compose.showHome(apps = 3)
        compose.onNodeWithTag("glance").assertDoesNotExist()
    }

    @Test fun portraitPhonesShowIt() { compose.showHome(apps = 3); compose.onNodeWithTag("glance").assertExists() }
}
