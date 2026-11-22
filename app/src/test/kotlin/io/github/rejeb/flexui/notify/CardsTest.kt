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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import io.github.rejeb.flexui.core.notify.NotificationItem
import io.github.rejeb.flexui.core.settings.CardStyle
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.panel.PanelHost
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
open class CardsTest {
    @get:Rule val compose = createComposeRule()
    private val opened = mutableListOf<String>()
    private val dismissed = mutableListOf<List<String>>()
    private var shown by mutableStateOf<Pair<CardStyle, List<NotificationItem>>?>(null)

    private fun n(app: String, key: String = "${app}${seq++}", at: Long = 100L - seq, title: String = "Title $key") =
        NotificationItem(key, app, 0, title, "Text $key", at, false, false, false)
    private var seq = 1
    /** a1 (the newest), a2, a3. */
    private fun threeFrom(app: String) = (1..3).map { n(app, key = "$app$it", at = 10L - it) }

    private fun cards(style: CardStyle, items: List<NotificationItem>) {
        val first = shown == null
        shown = style to items
        if (first) compose.setContent {
            shown?.let { (s, list) -> FlexTheme(Styles.tokens(Style.PHONE, false)) { Cards(s, list, { opened += it }, { dismissed += it }) } }
        }
        compose.waitForIdle()
    }

    @Test fun emptySaysSo() = CardStyle.entries.forEach { cards(it, emptyList()); compose.onNodeWithText("No notifications").assertIsDisplayed() }
    @Test fun ongoingAndMediaStayOut() = CardStyle.entries.forEach {
        cards(it, listOf(NotificationItem("m", "a", 0, "Song", "", 1, false, true, false), NotificationItem("o", "a", 0, "Upload", "", 2, true, false, false)))
        compose.onNodeWithText("No notifications").assertIsDisplayed()
    }
    @Test fun everyStyleShowsTheNewestTitle() = CardStyle.entries.forEach { cards(it, threeFrom("a")); compose.onNodeWithText("Title a1").assertIsDisplayed() }
    @Test fun tapOpens() { cards(CardStyle.COMPACT, listOf(n("a", key = "k1"))); compose.onNodeWithText("Title k1").performClick(); assertEquals(listOf("k1"), opened) }
    @Test fun tapOpensInEveryStyle() = CardStyle.entries.forEach { s ->
        opened.clear(); cards(s, listOf(n("a", key = "k$s"))); compose.onNodeWithText("Title k$s").performClick(); assertEquals(listOf("k$s"), opened)
    }
    @Test fun crossDismissesOne() { cards(CardStyle.COMPACT, listOf(n("a", key = "k1"))); compose.onNodeWithContentDescription("Dismiss").performClick(); assertEquals(listOf(listOf("k1")), dismissed) }
    @Test fun swipeDismissesEitherWay() {
        cards(CardStyle.COMPACT, listOf(n("a", key = "k1"), n("b", key = "k2")))
        compose.onNodeWithTag("card-k1").performTouchInput { swipeLeft() }; compose.onNodeWithTag("card-k2").performTouchInput { swipeRight() }; compose.waitForIdle()
        assertEquals(listOf(listOf("k1"), listOf("k2")), dismissed)
    }
    @Test fun aShortSwipeKeepsTheCard() {
        cards(CardStyle.MINIMAL, listOf(n("a", key = "k1"))); compose.onNodeWithTag("card-k1").performTouchInput { swipeLeft(centerX, centerX - 20f) }; compose.waitForIdle()
        assertEquals(emptyList<Any>(), dismissed); compose.onNodeWithText("Title k1").assertIsDisplayed()
    }
    @Test fun bubblesShowTheSendersInitial() { cards(CardStyle.BUBBLES, listOf(n("a", key = "k1", title = "@ana"))); compose.onNodeWithText("A").assertIsDisplayed() }
    @Test fun stackedShowsPlusMore() { cards(CardStyle.STACKED, listOf(n("a"), n("a"), n("a"))); compose.onNodeWithText("+2 more").assertIsDisplayed() }
    @Test fun stackedClearDismissesTheApp() { cards(CardStyle.STACKED, threeFrom("a")); compose.onNodeWithContentDescription("Clear").performClick(); assertEquals(listOf(listOf("a1", "a2", "a3")), dismissed) }

    @Test fun stacksPeekTwoBehindTheNewest() {
        cards(CardStyle.STACKS, threeFrom("a")); compose.onAllNodesWithTag("peek", useUnmergedTree = true).assertCountEquals(2)
        compose.onNodeWithText("Title a2").assertDoesNotExist()
    }
    @Test fun byAppSpreadsOnTapAndFolds() {
        cards(CardStyle.STACKED, threeFrom("a")); compose.onNodeWithTag("group-a#0").performClick()
        compose.onNodeWithText("Title a3").assertIsDisplayed(); compose.onNodeWithText("+2 more").assertDoesNotExist()
        assertEquals(emptyList<String>(), opened)
        compose.onNodeWithText("Show less").performClick()
        compose.onNodeWithText("Title a3").assertDoesNotExist(); compose.onNodeWithText("+2 more").assertIsDisplayed()
    }
    @Test fun aSingleByAppCardOpensOnTap() {
        cards(CardStyle.STACKED, listOf(n("a", key = "k1"))); compose.onNodeWithTag("group-a#0").performClick(); assertEquals(listOf("k1"), opened)
    }
    @Test fun talkBackHearsThatTapShowsAll() {
        cards(CardStyle.STACKED, threeFrom("a"))
        assertEquals("Show all", compose.onNodeWithTag("group-a#0").fetchSemanticsNode().config[SemanticsActions.OnClick].label)
    }
    @Test fun spreadByAppCardsOpenAndDismissOneByOne() {
        cards(CardStyle.STACKED, threeFrom("a")); compose.onNodeWithTag("group-a#0").performClick()
        compose.onNodeWithText("Title a2").performClick(); assertEquals(listOf("a2"), opened)
        compose.onAllNodesWithContentDescription("Dismiss")[1].performClick(); assertEquals(listOf(listOf("a2")), dismissed)
    }
    @Test fun spreadByAppClearDismissesTheApp() {
        cards(CardStyle.STACKED, threeFrom("a")); compose.onNodeWithTag("group-a#0").performClick()
        compose.onNodeWithTag("clear-a#0").performClick(); assertEquals(listOf(listOf("a1", "a2", "a3")), dismissed)
    }
    @Test fun aSingleStackHasNoPeeksAndOpensOnTap() {
        cards(CardStyle.STACKS, listOf(n("a", key = "k1"))); compose.onAllNodesWithTag("peek", useUnmergedTree = true).assertCountEquals(0)
        compose.onNodeWithTag("stack-a#0").performClick(); assertEquals(listOf("k1"), opened)
    }
    @Test fun stacksFanOutAndFold() {
        cards(CardStyle.STACKS, threeFrom("a")); compose.onNodeWithTag("stack-a#0").performClick()
        compose.onNodeWithText("Title a3").assertIsDisplayed(); compose.onNodeWithText("Show less").performClick()
        compose.onNodeWithText("Show less").assertDoesNotExist(); compose.onNodeWithText("Title a3").assertDoesNotExist()
    }
    @Test fun fannedOutCardsOpenOneByOne() {
        cards(CardStyle.STACKS, threeFrom("a")); compose.onNodeWithTag("stack-a#0").performClick()
        compose.onNodeWithText("Title a2").performClick(); assertEquals(listOf("a2"), opened)
    }
    @Test fun clearStackDismissesAllItsKeys() { cards(CardStyle.STACKS, threeFrom("a")); compose.onNodeWithTag("clear-a#0").performClick(); assertEquals(listOf(listOf("a1", "a2", "a3")), dismissed) }
    @Test fun talkBackHearsHowManyAreStacked() { cards(CardStyle.STACKS, threeFrom("a")); compose.onNodeWithContentDescription("3 notifications", substring = true).assertExists() }

    // ---- the panel's Notifications section ----
    @Test fun panelSectionShowsTheCardsAndClearsAll() {
        val state = HomeUiState(settings = FlexSettings(cards = CardStyle.MINIMAL), tokens = Styles.tokens(Style.PHONE, false), listener = ListenerState.CONNECTED, notifications = threeFrom("a"))
        compose.setContent { FlexTheme(state.tokens) { PanelHost(state, null, HomeActions(onOpenNotification = { opened += it }, onDismissNotification = { dismissed += listOf(it) })) } }
        compose.onNodeWithText("Title a1").performScrollTo().performClick(); assertEquals(listOf("a1"), opened)
        compose.onNodeWithText("Clear all").performScrollTo().performClick(); assertEquals(listOf("a1", "a2", "a3"), dismissed.flatten())
    }
}
