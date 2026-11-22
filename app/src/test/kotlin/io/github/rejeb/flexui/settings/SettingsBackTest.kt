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

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.apps.context
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.home.openedFrom
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The back arrow beside a settings screen's title: every sub-screen on phones, only "Info line" and "Icon shape" on large screens. */
@RunWith(RobolectricTestRunner::class)
open class SettingsBackTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val main = MainDispatcherRule()
    /** Large screens show the list beside the open screen. */
    open val large = false

    private val back get() = compose.onNodeWithContentDescription(context.getString(R.string.settings_back))
    private fun name(s: SettingsScreen) = context.getString(s.label)
    private fun title(s: SettingsScreen) = compose.onNode(hasText(name(s)) and isHeading())
    // The list is lazy: scroll it to the row first, then tap the row (not a title of the same name beside it).
    private fun openFromList(s: SettingsScreen) {
        compose.onNodeWithTag("settingsList").performScrollToNode(hasText(name(s)))
        compose.onNode(hasText(name(s)) and hasAnyAncestor(hasTestTag("settingsList"))).performClick()
    }

    @Test fun theListHasNoBackArrow() {
        compose.settings(SettingsScreen.MAIN)
        back.assertDoesNotExist()
    }

    // The list's own way out (owner: "Main application window does not have a close button").
    @Test fun theListHasACloseButton() {
        var closes = 0
        compose.settings(SettingsScreen.MAIN, onClose = { closes++ })
        compose.onNodeWithContentDescription(context.getString(R.string.settings_close)).assertIsDisplayed().performClick()
        assertEquals(1, closes)
    }

    @Test fun screensFromTheListHaveABackArrowOnPhonesOnly() {
        compose.settings(SettingsScreen.MAIN)
        SettingsScreen.entries.filter { it != SettingsScreen.MAIN && it.openedFrom == SettingsScreen.MAIN }.forEach { s ->
            openFromList(s)
            title(s).assertIsDisplayed()
            if (large) {
                back.assertDoesNotExist()
            } else {
                back.assertIsDisplayed().performClick()
                title(SettingsScreen.MAIN).assertIsDisplayed()
                title(s).assertDoesNotExist()
            }
        }
    }

    @Test fun backFromUnderTheTimeReturnsToHomeScreen() {
        compose.settings(SettingsScreen.INFO)
        back.assertIsDisplayed().performClick()
        title(SettingsScreen.HOME).assertIsDisplayed()
        title(SettingsScreen.INFO).assertDoesNotExist()
    }

    // Large screens: a screen opened from another highlights that one's row in the list (deferred minor, plan 1b).
    @Test fun iconsHighlightsTheThemeRow() {
        if (!large) return
        compose.settings(SettingsScreen.ICONS)
        compose.onNode(hasText("Theme") and isSelectable()).assertIsSelected()
    }
    @Test fun infoHighlightsTheHomeRow() {
        if (!large) return
        compose.settings(SettingsScreen.INFO)
        compose.onNode(hasText("Home screen") and isSelectable()).assertIsSelected()
    }

    @Test fun backFromIconsReturnsToTheme() {
        compose.settings(SettingsScreen.ICONS)
        back.assertIsDisplayed().performClick()
        title(SettingsScreen.THEME).assertIsDisplayed()
        title(SettingsScreen.ICONS).assertDoesNotExist()
    }

    @Test fun arrowPointsTheWayOfTheLanguage() {
        listOf(false to 0f, true to 18f).forEach { (rtl, tipX) ->
            val lines = backArrowLines(18f, 18f, rtl)
            assertEquals(3, lines.size)
            // Shaft and both sides of the head start at the tip.
            assertTrue(lines.all { it.first == lines[0].first })
            assertEquals(Offset(tipX, 9f), lines[0].first)
        }
    }
}

@Config(qualifiers = "sw840dp-w840dp-h1200dp")
class SettingsBackTabletTest : SettingsBackTest() { override val large = true }

@Config(qualifiers = "sw840dp-w1200dp-h840dp-land")
class SettingsBackTabletLandscapeTest : SettingsBackTest() { override val large = true }
