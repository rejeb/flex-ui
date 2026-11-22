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

import io.github.rejeb.flexui.core.settings.FlexSettings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.fakes.fakeKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class HomeScreenSettingsTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val main = MainDispatcherRule()
    private lateinit var graph: FakeAppGraph
    private fun settings(screen: SettingsScreen, s: FlexSettings = FlexSettings()) { graph = compose.settings(screen, s) }
    private fun saved() = graph.store.state.value

    @Test fun searchBarSwitchSaves() { settings(SettingsScreen.HOME); compose.onNodeWithText("Search bar").performClick(); assertTrue(saved().searchBar) }
    @Test fun columnsSave() { settings(SettingsScreen.HOME); compose.onNodeWithText("4 columns").performScrollTo().performClick(); assertEquals(4, saved().cols) }
    @Test fun rowsSave() { settings(SettingsScreen.HOME); compose.onNodeWithText("7 rows").performScrollTo().performClick(); assertEquals(7, saved().rows) }

    @Config(qualifiers = "sw840dp-w840dp-h1200dp")
    @Test fun tabletEditsTheLargeGridSideBySide() {
        settings(SettingsScreen.HOME)
        compose.onNodeWithTag("settingsList").assertIsDisplayed(); compose.onNodeWithText("8 columns").performScrollTo().performClick()
        assertEquals(8, saved().largeCols); assertEquals(5, saved().cols)
        compose.onNodeWithText("Rotate home screen").assertDoesNotExist() // large screens always follow the device
    }

    @Test fun rotateOnPhoneSwitchSaves() { settings(SettingsScreen.HOME); compose.onNodeWithText("Rotate home screen").performClick(); assertTrue(saved().rotateOnPhone) }

    // No app drawer and no sorting: the home screen is the user's own layout.
    @Test fun noDrawerOrSortOptions() {
        settings(SettingsScreen.HOME)
        listOf("App drawer", "Sort apps", "My order", "Name").forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test fun mainListHasNoBottomRow() { settings(SettingsScreen.MAIN); compose.onNodeWithText("Bottom row").assertDoesNotExist() }
    @Test fun mainListOpensAScreen() { settings(SettingsScreen.MAIN); compose.onNodeWithText("Home screen").performClick(); compose.onNodeWithText("4 columns").performScrollTo().assertIsDisplayed() }

    // ---- the line under the time ----

    @Test fun underTheTimeSaysWhatIsChosen() {
        settings(SettingsScreen.HOME)
        compose.onNodeWithText("Info line").assertExists()
        compose.onNodeWithText("Battery, Next alarm").assertExists()
    }

    @Test fun underTheTimeDateOnly() {
        graph = compose.settings(SettingsScreen.HOME, FlexSettings(info = emptyList()))
        compose.onNodeWithText("Date only").assertExists()
    }

    @Test fun underTheTimeOpensItsScreen() {
        settings(SettingsScreen.HOME)
        compose.onNodeWithText("Info line").performClick()
        compose.onNodeWithTag("infoSettingsList").assertExists()
    }
}
