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

package io.github.rejeb.flexui.setup

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupStep
import io.github.rejeb.flexui.core.setup.WalkMode
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.settings.settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The Home screen, Notifications, Pull-down panel and Privacy steps: the settings screens' own groups. */
@RunWith(RobolectricTestRunner::class)
class SetupStepsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val main = MainDispatcherRule()

    private fun text(t: String) = compose.onNodeWithText(t).performScrollTo()

    @Test fun homeScreenStepHasAnInfoLineGroupAndAsksForTheCalendarOnlyWithNextEvent() {
        val t = compose.setupScreen(WalkMode.REVIEW, settings = FlexSettings(info = listOf(InfoItem.EVENT)), on = ALL - Need.CALENDAR, at = SetupStep.HOME_SCREEN)
        text("Search bar"); text("Grid")
        text("Info line"); compose.onNodeWithText("The line under the clock").assertDoesNotExist()
        text("Uses your calendar")
        compose.onNodeWithTag("setupHint-CALENDAR").assertExists()
        text("Next event").performClick()
        compose.waitUntil { t.graph.store.state.value.info.isEmpty() }
        compose.onNodeWithTag("setupHint").assertDoesNotExist()
    }

    @Test fun anInfoItemTurnedOnIsAppended() {
        val t = compose.setupScreen(WalkMode.REVIEW, at = SetupStep.HOME_SCREEN)
        text("Moon phase").performClick()
        compose.waitUntil { InfoItem.MOON in t.graph.store.state.value.info }
        assertEquals(listOf(InfoItem.BATTERY, InfoItem.ALARM, InfoItem.MOON), t.graph.store.state.value.info)
    }

    // "Don't allow" in Android's dialog: the walkthrough goes on, and a line under the Info line asks again.
    @Test fun aRefusedCalendarShowsItsLineUnderTheInfoLine() {
        val t = compose.setupScreen(WalkMode.REVIEW, settings = FlexSettings(info = listOf(InfoItem.EVENT)), on = ALL - Need.CALENDAR, at = SetupStep.HOME_SCREEN)
        compose.onNodeWithTag("setupNext").performClick(); t.answer(ALL - Need.CALENDAR)
        compose.onNodeWithTag("setupPopup-CALENDAR").assertDoesNotExist()
        compose.onNodeWithTag("setupBack").performClick()
        compose.onNodeWithTag("setupLater-CALENDAR").performScrollTo().assertTextContains("Not allowed yet", substring = true)
    }

    @Test fun notificationsStepHasTheStylesButNoAccessCard() {
        val t = compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.NOTIFICATIONS, at = SetupStep.NOTIFICATIONS)
        text("Badges on icons"); text("Cards in the panel")
        compose.onNodeWithText("Allow notification access").assertDoesNotExist()
        compose.onNodeWithTag("setupNext").performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.NOTIFICATIONS), t.launched)
        compose.onNodeWithTag("setupPopup-NOTIFICATIONS").assertDoesNotExist()
    }

    @Test fun panelSectionsDecideItsAsks() {
        compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.WRITE_SETTINGS - Need.DND, at = SetupStep.PANEL)
        compose.onNodeWithTag("setupHint-WRITE_SETTINGS").assertExists(); compose.onNodeWithTag("setupHint-DND").assertExists()
        text("Quick toggles").performClick()
        compose.waitUntil { compose.onAllNodes(hasTestTag("setupHint-DND")).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("setupHint-WRITE_SETTINGS").assertExists()
        text("Brightness and volume").performClick()
        compose.waitUntil { compose.onAllNodes(hasTestTag("setupHint")).fetchSemanticsNodes().isEmpty() }
    }

    // On by default (owner, 2026-11-29): Next asks for it, with the full disclosure, like the other permissions.
    @Test fun openFromAnyAppIsOnByDefaultAndNextAsksWithTheFullDisclosure() {
        compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.ANY_APP, at = SetupStep.PANEL)
        compose.onNodeWithTag("setupAnyApp").performScrollTo()
        compose.onNode(androidx.compose.ui.test.isToggleable() and hasAnyAncestor(hasTestTag("setupAnyApp"))).assertIsOn()
        compose.onNodeWithTag("setupHint-ANY_APP").assertExists()
        compose.onNodeWithTag("setupNext").performClick()
        compose.onNodeWithTag("setupPopup-ANY_APP").assertExists()
        compose.onNode(hasText("invisible strip over the status bar", substring = true) and hasAnyAncestor(hasTestTag("setupPopup-ANY_APP"))).assertExists()
        // Play: the disclosure names every use of the service, the global-action tiles included.
        compose.onNode(hasText("Screenshot, Lock screen and Power menu tiles", substring = true) and hasAnyAncestor(hasTestTag("setupPopup-ANY_APP"))).assertExists()
    }

    @Test fun openFromAnyAppSwitchedOffIsNotAsked() {
        val t = compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.ANY_APP, at = SetupStep.PANEL)
        compose.onNodeWithTag("setupAnyApp").performScrollTo().performClick()
        compose.waitUntil { !t.graph.store.state.value.anyApp }
        compose.onNodeWithTag("setupHint").assertDoesNotExist()
        assertEquals(0, t.graph.panelAccess.opens)
        compose.onNodeWithTag("setupNext").performClick()
        compose.onNodeWithTag("setupPopup-ANY_APP").assertDoesNotExist()
    }

    // Android owns the service's switch: turned off while it's on, Android's screen opens to turn it off there.
    @Test fun openFromAnyAppOffWhileOnOpensAndroidsScreen() {
        val t = compose.setupScreen(WalkMode.REVIEW, at = SetupStep.PANEL)
        compose.onNodeWithTag("setupAnyApp").performScrollTo().performClick()
        assertEquals(1, t.graph.panelAccess.opens)
        compose.waitUntil { !t.graph.store.state.value.anyApp }
        compose.onNodeWithTag("setupPopup-ANY_APP").assertDoesNotExist()
    }

    @Test fun privacyStepHasTheNoAssistantSwitch() {
        val t = compose.setupScreen(WalkMode.REVIEW, at = SetupStep.PRIVACY)
        text("No assistant").performClick()
        compose.waitUntil { t.graph.store.state.value.noAssistant }
        assertTrue(t.graph.store.state.value.noAssistant)
    }

    @Test fun settingsScreensStillShowTheirGroups() {
        compose.settings(SettingsScreen.HOME)
        text("Grid"); text("Info line")
    }

    @Test fun panelSettingsStillShowTheirGroups() {
        compose.settings(SettingsScreen.PANEL)
        text("Open from any app"); text("Layout"); text("Sections, top to bottom")
    }
}
