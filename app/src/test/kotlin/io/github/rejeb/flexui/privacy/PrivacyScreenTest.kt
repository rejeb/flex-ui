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

package io.github.rejeb.flexui.privacy

import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.privacy.AssistantStatus
import io.github.rejeb.flexui.core.privacy.AssistantStatus.State
import io.github.rejeb.flexui.core.privacy.Brand
import io.github.rejeb.flexui.core.privacy.PowerButtonHelp
import io.github.rejeb.flexui.core.privacy.StepStatus
import io.github.rejeb.flexui.core.settings.AssistantStep
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeScreen
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.settings.settings
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild

@RunWith(RobolectricTestRunner::class)
open class PrivacyScreenTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val main = MainDispatcherRule()
    private lateinit var graph: FakeAppGraph
    private fun saved() = graph.store.state.value
    private fun started(): Intent = shadowOf(app).nextStartedActivity

    /** The Privacy screen once Flex UI has looked at the phone (the check runs off the main thread). */
    private fun privacy(enabled: Boolean, gemini: Boolean = true, seen: Set<AssistantStep> = emptySet(), confirmed: Set<AssistantStep> = emptySet(), screen: SettingsScreen = SettingsScreen.PRIVACY) {
        if (gemini) installGemini()
        graph = compose.settings(screen, FlexSettings(noAssistant = enabled, assistantSeenDone = seen, assistantConfirmed = confirmed))
        if (enabled && screen == SettingsScreen.PRIVACY) waitFor { compose.onAllNodesWithTag("assistantStatus").fetchSemanticsNodes().isNotEmpty() }
    }
    private fun waitFor(condition: () -> Boolean) = compose.waitUntil(5_000, condition)
    private fun shows(text: String, substring: Boolean = false) = compose.onAllNodesWithText(text, substring).fetchSemanticsNodes().isNotEmpty()
    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test fun stepButtonsOpenAndroidScreens() {
        privacy(enabled = true); tap("Open Gemini’s App info")
        val i = started(); assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, i.action); assertEquals("package:com.google.android.apps.bard", i.dataString)
    }
    @Test fun digitalAssistantStepOpensItsScreen() { privacy(enabled = true); tap("Open Default apps"); assertEquals(Settings.ACTION_VOICE_INPUT_SETTINGS, started().action) }
    @Test fun powerButtonStepOpensSettings() { privacy(enabled = true); tap("Open Settings"); assertEquals(Settings.ACTION_SETTINGS, started().action) }
    @Test fun powerButtonPathFollowsTheBrand() {
        ShadowBuild.setManufacturer("samsung"); privacy(enabled = true)
        compose.onNodeWithText(PowerButtonHelp.pathFor(Brand.SAMSUNG)).performScrollTo().assertIsDisplayed()
    }
    @Test fun anyOtherPhoneGetsTheGenericPath() {
        ShadowBuild.setManufacturer("Fairphone"); privacy(enabled = true)
        compose.onNodeWithText(PowerButtonHelp.pathFor(Brand.OTHER)).performScrollTo().assertIsDisplayed()
    }
    @Test fun noSuchSettingConfirmsTheStep() { privacy(enabled = true); tap("My phone doesn't have this"); assertTrue(AssistantStep.POWER_BUTTON in saved().assistantConfirmed) }
    @Test fun changedPowerButtonConfirmsTheStep() { privacy(enabled = true); tap("Yes, I changed it"); assertTrue(AssistantStep.POWER_BUTTON in saved().assistantConfirmed) }
    @Test fun copySaysAndroidAsks() { privacy(enabled = true); compose.onNodeWithText("Android asks you", substring = true).assertExists() }

    // Android wouldn't say: the user is asked, and the answer is kept.
    @Test fun unreadableAssistantIsAskedAbout() {
        privacy(enabled = true); tap("Yes, it's None"); assertTrue(AssistantStep.NONE in saved().assistantConfirmed)
    }
    @Test fun readableNoneNeedsNoQuestion() {
        setAssistant(""); privacy(enabled = true)
        assertFalse(shows("Did you set it to None?")); assertFalse(shows("Open Default apps"))
    }
    @Test fun anAssistantAppIsNotAskedAbout() {
        setAssistant("com.other/.Assistant"); privacy(enabled = true)
        assertFalse(shows("Did you set it to None?")); compose.onNodeWithText("Open Default apps").performScrollTo().assertIsDisplayed()
    }
    @Test fun geminiMissingSaysSo() {
        privacy(enabled = true, gemini = false)
        compose.onNodeWithText("Gemini isn't on this phone").performScrollTo().assertIsDisplayed(); assertFalse(shows("Open Gemini’s App info"))
    }
    @Test fun stepsLeftAreCounted() { privacy(enabled = true); compose.onNodeWithText("3 steps left").assertIsDisplayed() }
    @Test fun doneStepsDontCount() { privacy(enabled = true, gemini = false); compose.onNodeWithText("2 steps left").assertIsDisplayed() }
    @Test fun oneStepLeftIsSingular() { setAssistant(""); privacy(enabled = true, gemini = false); compose.onNodeWithText("1 step left").assertIsDisplayed() }
    @Test fun allDoneSaysNoAssistantIsActive() {
        setAssistant(""); privacy(enabled = true, gemini = false, confirmed = setOf(AssistantStep.POWER_BUTTON))
        compose.onNodeWithText("No assistant is active").assertIsDisplayed(); assertFalse(shows("Android asks you", substring = true))
    }
    @Test fun geminiBackOnWarns() { setAssistant(""); privacy(enabled = true, seen = setOf(AssistantStep.GEMINI_OFF)); compose.onNodeWithText("Gemini is back on").assertIsDisplayed() }
    @Test fun anAssistantBackWarns() {
        setAssistant("com.other/.Assistant"); privacy(enabled = true, gemini = false, seen = setOf(AssistantStep.NONE))
        compose.onNodeWithText("An assistant is back").assertIsDisplayed()
    }
    @Test fun offHidesTheSteps() { privacy(enabled = false); assertFalse(shows("Open Default apps")); assertFalse(shows("Android asks you", substring = true)) }
    // Turned off, Gemini switched back on by choice, turned on again: steps to do, not a warning.
    @Test fun switchingOnStartsAfresh() {
        privacy(enabled = false, seen = setOf(AssistantStep.GEMINI_OFF)); tap("No assistant")
        waitFor { saved().noAssistant && shows("steps left", substring = true) }
        assertFalse(shows("Gemini is back on")); assertTrue(AssistantStep.GEMINI_OFF !in saved().assistantSeenDone)
    }
    @Test fun switchingOffSaves() { privacy(enabled = true); tap("No assistant"); assertFalse(saved().noAssistant) }
    @Test fun googleAccountLinkOpensTheBrowser() {
        privacy(enabled = false); tap("Gemini in Gmail, Messages and Chrome")
        val i = started(); assertEquals(Intent.ACTION_VIEW, i.action); assertEquals("https://support.google.com/mail/answer/15604322", i.dataString)
    }
    @Test fun neverStartsAnAssistantNote() { privacy(enabled = false); compose.onNodeWithText("Flex UI never starts an assistant", substring = true).performScrollTo().assertIsDisplayed() }
    @Test fun mainListShowsTheStatus() {
        setAssistant(""); privacy(enabled = true, gemini = false, confirmed = setOf(AssistantStep.POWER_BUTTON), screen = SettingsScreen.MAIN)
        waitFor { shows("No assistant: active") }
    }

    private val opened = mutableListOf<SettingsScreen>()
    private var homeState by mutableStateOf(HomeUiState())
    /** The home screen with the assistant status in [assistant] (Gemini came back when it's BROKEN). */
    private fun home(assistant: State, gemini: Boolean = true) {
        val steps = AssistantStep.entries.map {
            val back = assistant == State.BROKEN && (it == AssistantStep.GEMINI_OFF) == gemini && it != AssistantStep.POWER_BUTTON
            StepStatus(it, done = !back, needsConfirm = false, undone = back)
        }
        homeState = HomeUiState(settings = FlexSettings(noAssistant = true), assistant = AssistantStatus(assistant, steps))
        if (!shown) { shown = true; compose.setContent { FlexTheme(homeState.tokens) { HomeScreen(homeState, HomeActions(onOpenSettings = { opened += it })) } } }
        compose.waitForIdle()
    }
    private var shown = false
    @Test fun brokenShowsFixChipOnHome() {
        home(assistant = State.BROKEN); compose.onNodeWithText("Gemini is back on").assertIsDisplayed()
        compose.onNodeWithText("Fix").assertIsDisplayed().performClick(); assertEquals(listOf(SettingsScreen.PRIVACY), opened)
    }
    @Test fun theChipNamesWhatCameBack() { home(assistant = State.BROKEN, gemini = false); compose.onNodeWithText("An assistant is back").assertIsDisplayed() }
    @Test fun noChipUnlessBroken() {
        (State.entries.filter { it != State.BROKEN }).forEach { st -> home(st); assertFalse(st.name, shows("Fix")) }
        home(State.BROKEN); assertTrue(shows("Fix")) // the same screen does show it
    }
}

@Config(qualifiers = "sw840dp-w840dp-h1200dp")
class PrivacyScreenTabletTest : PrivacyScreenTest()
