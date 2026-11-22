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

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupMemory
import io.github.rejeb.flexui.core.setup.SetupStep
import io.github.rejeb.flexui.core.setup.WalkMode
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import androidx.compose.ui.semantics.SemanticsActions
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The walkthrough's frame, popups and fix, with the Home app, Look and All set steps. */
@RunWith(RobolectricTestRunner::class)
class SetupScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val main = MainDispatcherRule()

    private fun popup(need: Need) = compose.onNodeWithTag("setupPopup-$need")
    private fun inPopup(need: Need, text: String) = compose.onNode(hasText(text, substring = true) and hasAnyAncestorTag("setupPopup-$need"))
    private fun hasAnyAncestorTag(tag: String) = androidx.compose.ui.test.hasAnyAncestor(hasTestTag(tag))

    // One tap (owner, 2026-11-29): Next opens Android's home app dialog itself, no popup of Flex UI's first.
    @Test fun firstStepIsTheHomeAppAndNextOpensAndroidsDialog() {
        val t = compose.setupScreen(WalkMode.SETUP, on = emptySet())
        compose.onNodeWithText("Make Flex UI your home app").assertExists()
        compose.onNodeWithText("Welcome to Flex UI · 7 short steps").assertExists()
        compose.onNodeWithTag("setupProgress").assertTextContains("Step 1 of 7")
        compose.onNodeWithTag("setupHint-HOME").assertExists(); compose.onNodeWithTag("setupHint-POST").assertExists()
        compose.onNodeWithTag("setupBack").assertDoesNotExist()
        compose.onNodeWithTag("setupNext").performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.HOME), t.launched); popup(Need.HOME).assertDoesNotExist()
    }

    // Refused: Flex UI's popup shows then, saying so, with Try again and Cancel.
    @Test fun backFromAndroidStillOffSaysSoAndOffersTryAgain() {
        val t = compose.setupScreen(WalkMode.SETUP, on = emptySet())
        compose.onNodeWithTag("setupNext").performClick()
        t.back(emptySet())
        inPopup(Need.HOME, "Set Flex UI as your home app").assertExists()
        compose.onNodeWithTag("setupStillOff").assertTextContains("Flex UI can’t be your home screen without it.", substring = true)
        compose.onNodeWithTag("popupNotNow").assertDoesNotExist()
        compose.onNodeWithTag("popupAllow").assertTextContains("Try again").performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.HOME, Need.HOME), t.launched)
    }

    @Test fun cancelOnTheHomeAppStaysOnTheStep() {
        val t = compose.setupScreen(WalkMode.SETUP, on = emptySet())
        compose.onNodeWithTag("setupNext").performClick(); t.back(emptySet()); compose.onNodeWithTag("popupCancel").performClick()
        popup(Need.HOME).assertDoesNotExist(); compose.onNodeWithText("Make Flex UI your home app").assertExists()
    }

    // Owner, 2026-12-06: Flex UI's notifications right after the home app, straight in Android's dialog.
    @Test fun notificationsOpenRightAfterTheHomeApp() {
        val t = compose.setupScreen(WalkMode.SETUP, on = ALL - Need.HOME - Need.POST)
        compose.onNodeWithTag("setupNext").performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.HOME), t.launched)
        t.back(ALL - Need.POST)
        assertEquals(listOf(Need.HOME, Need.POST), t.launched); popup(Need.POST).assertDoesNotExist()
        t.answer(ALL)
        compose.onNodeWithText("Choose a look").assertExists()
    }

    // "Don't allow" is the user's answer: the walkthrough goes on, and the home step's line asks again.
    @Test fun refusedNotificationsMoveOnAndTheHomeStepAsksAgain() {
        val t = compose.setupScreen(WalkMode.SETUP, on = ALL - Need.HOME - Need.POST)
        compose.onNodeWithTag("setupNext").performClick(); t.back(ALL - Need.POST); t.answer(ALL - Need.POST)
        compose.onNodeWithText("Choose a look").assertExists(); popup(Need.POST).assertDoesNotExist()
        compose.onNodeWithTag("setupBack").performClick()
        compose.onNodeWithTag("setupLater-POST").assertTextContains("Not allowed yet", substring = true)
        compose.onNodeWithTag("setupHint").assertDoesNotExist()
    }

    // Flex UI already the home app: no home app step, so Look's Next asks for them.
    @Test fun lookAsksForNotificationsWhenFlexUiIsAlreadyHome() {
        val t = compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.POST)
        compose.onNodeWithText("Choose a look").assertExists(); compose.onNodeWithTag("setupHint-POST").assertExists()
        compose.onNodeWithTag("setupNext").performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.POST), t.launched)
    }

    // Each step opens at its top, wherever the step before was scrolled to.
    @Test fun theNextStepOpensAtItsTop() {
        compose.setupScreen(WalkMode.REVIEW, at = SetupStep.HOME_SCREEN)
        compose.onNodeWithText("Week number").performScrollTo()
        compose.onNodeWithTag("setupNext").performClick()
        compose.onNode(hasText("Notifications") and androidx.compose.ui.test.isHeading()).assertIsDisplayed()
    }

    @Test fun grantedHomeMovesToLook() {
        val t = compose.setupScreen(WalkMode.SETUP, on = ALL - Need.HOME)
        compose.onNodeWithTag("setupNext").performClick()
        t.back(ALL)
        popup(Need.HOME).assertDoesNotExist()
        compose.onNodeWithText("Choose a look").assertExists()
        compose.onNodeWithTag("setupBack").assertExists()
    }

    @Test fun bigBoardOpensItsBackgroundOnNextPhoneDoesNot() {
        val t = compose.setupScreen(WalkMode.REVIEW, settings = FlexSettings(style = Style.BOARD), on = ALL - Need.BOARD_WALLPAPER)
        compose.onNodeWithText("Choose a look").assertExists()
        compose.onNodeWithTag("setupHint-BOARD_WALLPAPER").assertTextContains("Big Board background", substring = true)
        compose.onNodeWithTag("setupNext").performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.BOARD_WALLPAPER), t.launched); popup(Need.BOARD_WALLPAPER).assertDoesNotExist()
        // Back from the preview without setting it: the popup, with Try again.
        t.back(ALL - Need.BOARD_WALLPAPER)
        inPopup(Need.BOARD_WALLPAPER, "Needs your action").assertExists()
        compose.onNodeWithTag("popupAllow").assertTextContains("Try again")
        compose.onNodeWithTag("popupNotNow").performClick()
        compose.onNodeWithText("Home screen").assertExists()
        compose.onNodeWithTag("setupBack").performClick()
        // Put off: a line under the choice asks again; Next doesn't.
        compose.onNodeWithTag("setupLater-BOARD_WALLPAPER").assertTextContains("Not set yet", substring = true)
        compose.onNodeWithTag("setupHint").assertDoesNotExist()
        compose.onNodeWithTag("theme-PHONE").performClick()
        compose.waitUntil { t.graph.store.state.value.style == Style.PHONE }
        compose.onNodeWithTag("setupLater-BOARD_WALLPAPER").assertDoesNotExist()
        compose.onNodeWithTag("setupNext").performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.BOARD_WALLPAPER), t.launched); popup(Need.BOARD_WALLPAPER).assertDoesNotExist()
    }

    @Test fun inkOpensItsPaperOnNext() {
        val t = compose.setupScreen(WalkMode.REVIEW, settings = FlexSettings(style = Style.INK), on = ALL - Need.INK_WALLPAPER)
        compose.onNodeWithTag("setupHint-INK_WALLPAPER").assertTextContains("Ink paper background", substring = true)
        compose.onNodeWithTag("setupNext").performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.INK_WALLPAPER), t.launched)
        t.back(ALL - Need.INK_WALLPAPER)
        compose.onNodeWithTag("popupNotNow").performClick(); compose.onNodeWithTag("setupBack").performClick()
        compose.onNodeWithTag("setupLater-INK_WALLPAPER").assertTextContains("Not set yet", substring = true)
    }

    @Test fun setupPaperWithNothingToOpen() {
        compose.setupScreen(
            WalkMode.REVIEW, settings = FlexSettings(style = Style.INK), on = ALL - Need.INK_WALLPAPER, at = SetupStep.LOOK,
            unopenable = setOf(Need.INK_WALLPAPER),
        )
        compose.onNodeWithTag("setupNext").performClick()
        compose.onNodeWithTag("setupNoScreen").assertTextContains("This phone didn’t open anything", substring = true)
        compose.onNodeWithTag("setupPopup-INK_WALLPAPER").assertExists()
    }

    // A put-off need's line asks again straight in Android, no popup first.
    @Test fun aPutOffLineOpensAndroidAtOnce() {
        val t = compose.setupScreen(WalkMode.REVIEW, settings = FlexSettings(style = Style.BOARD), on = ALL - Need.BOARD_WALLPAPER)
        compose.onNodeWithTag("setupNext").performClick(); t.back(ALL - Need.BOARD_WALLPAPER); compose.onNodeWithTag("popupNotNow").performClick()
        compose.onNodeWithTag("setupBack").performClick()
        compose.onNodeWithText("Set").performScrollTo().performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.BOARD_WALLPAPER, Need.BOARD_WALLPAPER), t.launched); popup(Need.BOARD_WALLPAPER).assertDoesNotExist()
    }

    @Test fun popupCountsWhenSeveral() {
        val t = compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.WRITE_SETTINGS - Need.DND, at = SetupStep.PANEL)
        compose.onNodeWithTag("setupNext").performClick(); t.back(ALL - Need.WRITE_SETTINGS - Need.DND)
        inPopup(Need.WRITE_SETTINGS, "Needs your permission · 1 of 2").assertExists()
        compose.onNodeWithTag("popupNotNow").performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.WRITE_SETTINGS, Need.DND), t.launched)
        t.back(ALL - Need.WRITE_SETTINGS - Need.DND)
        inPopup(Need.DND, "Needs your permission · 2 of 2").assertExists()
    }

    // Owner, 2026-12-06: each screen opens by itself on return; "Open from any app" keeps its popup (Play).
    @Test fun panelOpensItsScreensOneAfterTheOther() {
        val t = compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.WRITE_SETTINGS - Need.DND - Need.ANY_APP, at = SetupStep.PANEL)
        compose.onNodeWithTag("setupNext").performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.WRITE_SETTINGS), t.launched)
        t.back(ALL - Need.DND - Need.ANY_APP)
        assertEquals(listOf(Need.WRITE_SETTINGS, Need.DND), t.launched); popup(Need.DND).assertDoesNotExist()
        t.back(ALL - Need.ANY_APP)
        assertEquals(listOf(Need.WRITE_SETTINGS, Need.DND), t.launched)
        inPopup(Need.ANY_APP, "invisible strip over the status bar").assertExists()
        compose.onNodeWithTag("popupAllow").performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.WRITE_SETTINGS, Need.DND, Need.ANY_APP), t.launched)
        t.back(ALL)
        compose.onNode(hasText("Privacy") and androidx.compose.ui.test.isHeading()).assertExists()
    }

    // Back from a screen still off is often being lost there: the popup helps.
    @Test fun aScreenStillOffShowsThePopupWithTryAgain() {
        val t = compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.NOTIFICATIONS, at = SetupStep.NOTIFICATIONS)
        compose.onNodeWithTag("setupNext").performClick(); t.back(ALL - Need.NOTIFICATIONS)
        compose.onNodeWithTag("setupStillOff").assertExists()
        compose.onNodeWithTag("popupAllow").assertTextContains("Try again")
        compose.onNodeWithTag("popupNotNow").performClick()
        compose.onNode(hasText("Pull-down panel") and androidx.compose.ui.test.isHeading()).assertExists()
    }

    // Refused for good, Android would only open App info: the popup explains first.
    @Test fun refusedForGoodShowsThePopupBeforeAppInfo() {
        val t = compose.setupScreen(
            WalkMode.REVIEW, settings = FlexSettings(info = listOf(io.github.rejeb.flexui.core.info.InfoItem.EVENT)), on = ALL - Need.CALENDAR,
            at = SetupStep.HOME_SCREEN, viaAppInfo = setOf(Need.CALENDAR),
        )
        compose.onNodeWithTag("setupNext").performClick()
        popup(Need.CALENDAR).assertExists(); assertEquals(emptyList<Need>(), t.launched)
        compose.onNodeWithTag("popupAllow").performClick(); compose.waitForIdle()
        assertEquals(listOf(Need.CALENDAR), t.launched)
    }

    // Before Next: each permission it opens, what it's for and what to do in Android.
    @Test fun linesBeforeNextSayWhatAndroidShows() {
        compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.WRITE_SETTINGS - Need.DND, at = SetupStep.PANEL)
        compose.onNode(hasText("Next opens these in Android") and hasAnyAncestorTag("setupHint")).assertExists()
        compose.onNodeWithTag("setupHint-WRITE_SETTINGS").assertTextContains("Android opens “Modify system settings”", substring = true)
        compose.onNodeWithTag("setupHint-WRITE_SETTINGS").assertTextContains("For the brightness slider", substring = true)
        compose.onNodeWithTag("setupHint-DND").assertExists()
        compose.onNodeWithTag("setupHint-ANY_APP").assertDoesNotExist()
    }

    // Opened by mistake: the arrow beside the title goes back to the settings, as Back does, on any step.
    @Test fun theTitleArrowLeavesTheWalkthrough() {
        val t = compose.setupScreen(WalkMode.REVIEW, at = SetupStep.PANEL)
        compose.onNodeWithContentDescription("Back to settings").performClick()
        assertNull(t.vm.walk.value)
    }

    @Test fun lastStepSaysCloseAndAsksForNothing() {
        compose.setupScreen(WalkMode.SETUP, on = ALL - Need.POST, at = SetupStep.DONE)
        compose.onNodeWithText("All set").assertExists()
        compose.onNodeWithTag("setupNext").assertDoesNotExist()
        compose.onNodeWithTag("setupHint").assertDoesNotExist()
        compose.onNodeWithText("Still off: Flex UI notifications.", substring = true).assertExists()
        compose.onNodeWithTag("setupClose").assertTextContains("Close")
    }

    @Test fun lastStepNamesWhatIsStillOff() {
        compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.DND - Need.POST, at = SetupStep.DONE)
        compose.onNodeWithText("Flex UI is set up.").assertExists()
        compose.onNodeWithText("Still off: Do Not Disturb access, Flex UI notifications.", substring = true).assertExists()
    }

    @Test fun closingTheFirstSetupSavesItAndClosesSettings() {
        val t = compose.setupScreen(WalkMode.SETUP, asksPost = false, at = SetupStep.DONE)
        compose.onNodeWithText("Everything Flex UI uses is on.").assertExists()
        compose.onNodeWithTag("setupClose").performClick()
        compose.waitUntil { t.graph.setupStore.state.value.setupDone }
        assertTrue(t.vm.closeSettings.value); assertEquals(null, t.vm.walk.value)
    }

    @Test fun closingAReviewStaysInSettings() {
        val t = compose.setupScreen(WalkMode.REVIEW, setup = SetupMemory(setupDone = true), at = SetupStep.DONE)
        compose.onNodeWithTag("setupClose").performClick()
        assertFalse(t.vm.closeSettings.value); assertEquals(null, t.vm.walk.value)
    }

    @Test fun fixShowsOnlyBrokenRowsAndOpensTheFirstPopup() {
        compose.setupScreen(
            WalkMode.FIX, on = ALL - Need.NOTIFICATIONS - Need.ANY_APP,
            setup = SetupMemory(setupDone = true, allowed = setOf(Need.HOME, Need.NOTIFICATIONS, Need.ANY_APP)),
        )
        // Drawn under the open popup, out of TalkBack's reach: the unmerged tree.
        compose.onNodeWithText("Fix Flex UI", useUnmergedTree = true).assertExists()
        compose.onAllNodes(SemanticsMatcher("a fix row") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("fixRow-") == true }, useUnmergedTree = true)
            .assertCountEquals(2)
        compose.onNodeWithTag("fixRow-NOTIFICATIONS", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("fixRow-ANY_APP", useUnmergedTree = true).assertExists()
        inPopup(Need.NOTIFICATIONS, "Notifications · 1 of 2").assertExists()
        inPopup(Need.NOTIFICATIONS, "This was on and is off now.").assertExists()
        compose.onNodeWithTag("popupKeepOff").assertExists(); compose.onNodeWithTag("popupNotNow").assertDoesNotExist()
    }

    @Test fun keepItOffForgetsIt() {
        val t = compose.setupScreen(
            WalkMode.FIX, on = ALL - Need.NOTIFICATIONS - Need.ANY_APP,
            setup = SetupMemory(setupDone = true, allowed = setOf(Need.NOTIFICATIONS, Need.ANY_APP), notified = setOf(Need.NOTIFICATIONS, Need.ANY_APP)),
        )
        compose.onNodeWithTag("popupKeepOff").performClick()
        compose.waitUntil { Need.NOTIFICATIONS !in t.graph.setupStore.state.value.allowed }
        assertFalse(Need.NOTIFICATIONS in t.graph.setupStore.state.value.notified)
        popup(Need.ANY_APP).assertExists()
        compose.onNode(hasText("Kept off") and hasAnyAncestorTag("fixRow-NOTIFICATIONS"), useUnmergedTree = true).assertExists()
    }

    @Test fun aFixedFixSaysSoAndDoneClosesSettings() {
        val t = compose.setupScreen(WalkMode.FIX, on = ALL - Need.DND, setup = SetupMemory(setupDone = true, allowed = setOf(Need.DND)))
        compose.onNodeWithTag("popupAllow").performClick(); t.back(ALL)
        compose.onNodeWithText("Fixed").assertExists()
        compose.onNodeWithTag("fixRow-DND").assertTextContains("Back on", substring = true)
        compose.onNodeWithTag("fixDone").performClick()
        assertTrue(t.vm.closeSettings.value)
    }

    @Test fun restrictedHelpOnlyForAccessibilityAndNotificationAccess() {
        val t = compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.NOTIFICATIONS, at = SetupStep.NOTIFICATIONS)
        compose.onNodeWithTag("setupNext").performClick()
        t.back(ALL - Need.NOTIFICATIONS)
        compose.onNodeWithTag("setupRestrictedHelp").assertExists()
        compose.onNodeWithText("Open App info").assertExists()
    }

    @Test fun noRestrictedHelpForTheCalendar() {
        val t = compose.setupScreen(WalkMode.REVIEW, settings = FlexSettings(info = listOf(io.github.rejeb.flexui.core.info.InfoItem.EVENT)), on = ALL - Need.CALENDAR, at = SetupStep.HOME_SCREEN)
        compose.onNodeWithTag("setupNext").performClick()
        t.back(ALL - Need.CALENDAR)
        compose.onNodeWithTag("setupStillOff").assertExists()
        compose.onNodeWithTag("setupRestrictedHelp").assertDoesNotExist()
    }

    @Test fun backClosesThePopupAndStays() {
        val t = compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.WRITE_SETTINGS, at = SetupStep.PANEL)
        compose.onNodeWithTag("setupNext").performClick(); t.back(ALL - Need.WRITE_SETTINGS); popup(Need.WRITE_SETTINGS).assertExists()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        popup(Need.WRITE_SETTINGS).assertDoesNotExist(); compose.onNodeWithText("Pull-down panel").assertExists()
    }

    @Test fun tappingOutsideThePopupClosesIt() {
        val t = compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.WRITE_SETTINGS, at = SetupStep.PANEL)
        compose.onNodeWithTag("setupNext").performClick(); t.back(ALL - Need.WRITE_SETTINGS)
        compose.onNodeWithTag("setupScrim").performTouchInput { click(Offset(centerX, 4f)) }
        popup(Need.WRITE_SETTINGS).assertDoesNotExist()
    }

    // ---- the deferred minors ----

    // Allowed but switched off (or the Setup channel blocked): no dialog would show, so the popup says what opens.
    @Test fun notificationsAllowedButSwitchedOffSayTheirSettingsOpen() {
        val t = compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.POST, postDialog = false, at = SetupStep.LOOK)
        compose.onNodeWithTag("setupNext").performClick(); t.back(ALL - Need.POST)
        inPopup(Need.POST, "Flex UI’s notification settings").assertExists()
        inPopup(Need.POST, "tap “Allow”").assertDoesNotExist()
    }

    @Test fun notificationsNotYetAllowedSayAndroidAsks() {
        compose.setupScreen(WalkMode.FIX, on = ALL - Need.POST, setup = SetupMemory(setupDone = true, allowed = setOf(Need.POST)))
        inPopup(Need.POST, "tap “Allow”").assertExists()
    }

    // This phone has no screen to open (here: no live wallpaper preview): the popup says so instead of doing nothing.
    @Test fun allowWithNothingToOpenSaysSo() {
        compose.setupScreen(
            WalkMode.REVIEW, settings = FlexSettings(style = Style.BOARD), on = ALL - Need.BOARD_WALLPAPER, at = SetupStep.LOOK,
            unopenable = setOf(Need.BOARD_WALLPAPER),
        )
        compose.onNodeWithTag("setupNext").performClick()
        compose.onNodeWithTag("setupNoScreen").assertTextContains("This phone didn’t open anything", substring = true)
        compose.onNodeWithTag("popupAllow").assertTextContains("Try again").performClick()
        compose.onNodeWithTag("setupNoScreen").assertExists()
        compose.onNodeWithTag("setupPopup-BOARD_WALLPAPER").assertExists()
    }

    // The popup is modal for TalkBack too: the step under the scrim (and the scrim itself) can't be reached.
    @Test fun anOpenPopupHidesTheStepFromTalkBack() {
        val t = compose.setupScreen(WalkMode.REVIEW, on = ALL - Need.WRITE_SETTINGS, at = SetupStep.PANEL)
        compose.onNodeWithTag("setupNext").performClick(); t.back(ALL - Need.WRITE_SETTINGS)
        compose.onNodeWithTag("setupPopup-WRITE_SETTINGS").assertExists()
        compose.onNodeWithTag("setupProgress").assertDoesNotExist()
        compose.onNodeWithTag("setupNext").assertDoesNotExist()
        compose.onNodeWithTag("setupScrim").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("setupProgress").assertExists()
    }

    // Back from Android's wallpaper preview, the Look step reads the wallpaper's colour again for Tonal's card
    // (deferred minor, plan 2: it read it once).
    @Test fun lookReadsTheWallpaperColourAgainOnReturn() {
        val t = compose.setupScreen(WalkMode.REVIEW, at = SetupStep.LOOK)
        compose.waitForIdle()
        val before = t.graph.wallpaper.asked.size
        compose.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        compose.waitForIdle()
        assertTrue("read ${t.graph.wallpaper.asked.size} times, $before before", t.graph.wallpaper.asked.size > before)
    }
}
