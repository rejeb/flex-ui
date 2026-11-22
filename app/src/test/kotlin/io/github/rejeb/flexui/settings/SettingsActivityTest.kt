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

import io.github.rejeb.flexui.fakes.rotate
import org.junit.Assert.assertFalse
import io.github.rejeb.flexui.fakes.darkBarIcons
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.FlexApplication
import android.app.Activity
import android.app.role.RoleManager
import android.provider.Settings
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import io.github.rejeb.flexui.setup.SetupIntents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Settings on the real graph: a first open, where nothing is set up yet. */
@RunWith(RobolectricTestRunner::class)
class SettingsActivityTest {
    @get:Rule val compose = createAndroidComposeRule<SettingsActivity>()

    private fun exists(tag: String) = compose.onAllNodesWithTagCount(tag) > 0
    private fun androidx.compose.ui.test.junit4.ComposeTestRule.onAllNodesWithTagCount(tag: String) =
        onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().size
    private fun walkthrough() = compose.waitUntil(5_000) { exists("setupProgress") }
    private fun pressBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    @Test fun theFirstOpenShowsTheWalkthrough() {
        walkthrough()
        compose.onNodeWithText("Set up Flex UI").assertExists()
        compose.onNodeWithTag("settingsList").assertDoesNotExist()
    }

    @Test fun backLeavesTheWalkthroughForTheSettingsList() {
        walkthrough(); pressBack()
        compose.onNodeWithTag("settingsList").assertExists()
    }

    @Test fun theCloseButtonClosesSettings() {
        walkthrough(); pressBack()
        compose.onNodeWithContentDescription("Close settings").performClick()
        assertTrue(compose.activity.isFinishing)
    }

    // Setup is in About (owner), so a stray tap on the list doesn't open it; its arrow goes back to About.
    @Test fun theSetupRowIsInAboutAndItsArrowComesBack() {
        walkthrough(); pressBack()
        compose.onNodeWithText("Setup").assertDoesNotExist()
        compose.onNodeWithTag("settingsList").performScrollToNode(hasText("About"))
        compose.onNodeWithText("About").performClick()
        compose.onNodeWithText("Setup").performScrollTo().performClick()
        compose.onNodeWithTag("setupProgress").assertExists()
        compose.onNodeWithContentDescription("Back to settings").performClick()
        compose.onNodeWithTag("setupProgress").assertDoesNotExist()
        compose.onNode(hasText("About") and isHeading()).assertExists()
    }

    // A rotation keeps the step, and what Android has open isn't opened a second time. (Robolectric's recreate
    // resumes the activity: back without picking Flex UI, so the home app's popup shows, with Try again.)
    @Test fun theWalkthroughSurvivesRotation() {
        walkthrough()
        compose.onNodeWithTag("setupNext").performClick(); compose.waitForIdle()
        assertTrue("Android's dialog didn't open", shadowOf(compose.activity).nextStartedActivityForResult != null)
        compose.activityRule.scenario.recreate()
        compose.waitUntil(5_000) { exists("setupPopup-HOME") }
        compose.onNodeWithText("Make Flex UI your home app", useUnmergedTree = true).assertExists()
        assertEquals("opened again", null, shadowOf(compose.activity).nextStartedActivityForResult)
    }

    @Config(qualifiers = "w900dp-h1200dp")
    @Test fun onTabletsTheWalkthroughFillsTheWindow() {
        walkthrough()
        compose.onNodeWithTag("settingsList").assertDoesNotExist()
    }

    // The settings' own card still asks, through the same launcher: Android may refuse the role dialog without
    // showing it (e.g. after "Don't ask again"), so the next tap opens Android's own home-app screen.
    @Test fun afterARefusalTheCardOpensAndroidsHomeAppScreen() {
        shadowOf(RuntimeEnvironment.getApplication().getSystemService(RoleManager::class.java)).addAvailableRole(RoleManager.ROLE_HOME)
        walkthrough(); pressBack()
        val activity = shadowOf(compose.activity)
        compose.onNodeWithText("Set Flex UI as your home app").performClick()
        val first = activity.nextStartedActivityForResult
        assertEquals(REQUEST_ROLE, first.intent.action)
        compose.runOnUiThread { activity.receiveResult(first.intent, Activity.RESULT_CANCELED, null) }
        compose.onNodeWithText("Set Flex UI as your home app").performClick()
        assertEquals(Settings.ACTION_HOME_SETTINGS, activity.nextStartedActivityForResult.intent.action)
    }
}

/** The notification's intent. */
@RunWith(RobolectricTestRunner::class)
class SettingsActivityFixTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun theFixIntentOpensTheFix() {
        ActivityScenario.launch<SettingsActivity>(SetupIntents.fix(RuntimeEnvironment.getApplication())).use {
            compose.waitUntil(5_000) { compose.onAllNodes(androidx.compose.ui.test.hasText("Fix Flex UI")).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("settingsList").assertDoesNotExist()
        }
    }
}

// RoleManager.ACTION_REQUEST_ROLE is hidden from the public SDK.
private const val REQUEST_ROLE = "android.app.role.action.REQUEST_ROLE"

/** Settings' status-bar icons follow the theme's own light or dark: Big Board is always dark, Ink always light. */
@RunWith(RobolectricTestRunner::class)
class SettingsBarsTest {
    @get:Rule val compose = createEmptyComposeRule()
    private fun darkIcons(style: Style, expected: Boolean): Boolean {
        (RuntimeEnvironment.getApplication() as FlexApplication).graph = FakeAppGraph(settings = FlexSettings(style = style))
        return darkBarIcons(compose, ActivityScenario.launch(SettingsActivity::class.java), expected)
    }
    @Test fun bigBoardUsesLightIconsOnALightPhone() = assertFalse(darkIcons(Style.BOARD, expected = false))

    // Gesture navigation keeps a clear bar: Android adds its own backing only behind three buttons (final review).
    @Config(sdk = [33])
    @Test fun theNavigationBarStaysClear() {
        (RuntimeEnvironment.getApplication() as FlexApplication).graph = FakeAppGraph(settings = FlexSettings(style = Style.BOARD))
        val sc = ActivityScenario.launch(SettingsActivity::class.java)
        assertFalse(darkBarIcons(compose, sc, expected = false))
        sc.onActivity {
            @Suppress("DEPRECATION") assertEquals(0, it.window.navigationBarColor)
            assertTrue(it.window.isNavigationBarContrastEnforced)
        }
    }

    // A resize settings handle themselves re-applies Android's first style: Ink's dark icons stay (final review).
    @Config(qualifiers = "night")
    @Test fun inkKeepsDarkIconsAfterAConfigurationChange() {
        (RuntimeEnvironment.getApplication() as FlexApplication).graph = FakeAppGraph(settings = FlexSettings(style = Style.INK))
        val sc = ActivityScenario.launch(SettingsActivity::class.java)
        assertTrue("before", darkBarIcons(compose, sc, expected = true))
        rotate(sc)
        assertTrue(darkBarIcons(compose, sc, expected = true))
    }
    @Config(qualifiers = "night")
    @Test fun inkUsesDarkIconsOnADarkPhone() = assertTrue(darkIcons(Style.INK, expected = true))
}
