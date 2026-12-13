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

package io.github.rejeb.flexui.panel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.PanelSide
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.PanelLayout
import io.github.rejeb.flexui.core.settings.PanelSection
import io.github.rejeb.flexui.core.settings.SectionSetting
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.notify.ListenerState
import io.github.rejeb.flexui.settings.settings
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
open class PanelHostTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val main = MainDispatcherRule()
    private val pushed = mutableListOf<Layer>()
    private var shown by mutableStateOf<Pair<HomeUiState, PanelSide?>?>(null)

    /** The panel for these settings; [order] lists the sections shown, the others are hidden. */
    private fun panel(
        order: List<PanelSection>? = null, allHidden: Boolean = false, layout: PanelLayout = PanelLayout.TILES,
        side: PanelSide? = null, listener: ListenerState = ListenerState.CONNECTED,
    ) {
        val sections = when {
            allHidden -> PanelSection.entries.map { SectionSetting(it, false) }
            order != null -> order.map { SectionSetting(it, true) } + (PanelSection.entries - order.toSet()).map { SectionSetting(it, false) }
            else -> FlexSettings().panelSections
        }
        val state = HomeUiState(settings = FlexSettings(panelLayout = layout, panelSections = sections), tokens = Styles.tokens(Style.PHONE, false), listener = listener)
        val first = shown == null
        shown = state to side
        if (first) compose.setContent {
            shown?.let { (s, sd) -> FlexTheme(s.tokens) { PanelHost(s, sd, HomeActions(onOpenSettings = { pushed += Layer.Settings(it) })) } }
        }
        compose.waitForIdle()
    }
    private fun top(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top
    private fun left(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.left
    private fun assertTagsInOrder(vararg tags: String) = tags.toList().zipWithNext().forEach { (a, b) -> assertTrue("$a above $b", top(a) < top(b)) }

    @Test fun sectionsShowInStoredOrder() {
        panel(order = listOf(PanelSection.MEDIA, PanelSection.TOGGLES)); assertTagsInOrder("section-MEDIA", "section-TOGGLES")
        compose.onNodeWithTag("section-BRIGHTNESS").assertDoesNotExist()
    }
    @Test fun allHiddenShowsCustomizeWhichOpensPanelSettings() {
        panel(allHidden = true); compose.onNodeWithText("Your panel is empty").assertExists()
        compose.onNodeWithText("Customize").performClick(); assertEquals(Layer.Settings(SettingsScreen.PANEL), pushed.last())
    }
    @Test fun theGearOpensPanelSettings() {
        panel(); compose.onNodeWithContentDescription("Customize the panel").performClick(); assertEquals(Layer.Settings(SettingsScreen.PANEL), pushed.last())
    }
    @Test fun eachLayoutRenders() = PanelLayout.entries.forEach { panel(layout = it); compose.onNodeWithTag("panel-$it").assertExists() }
    @Test fun splitPutsControlsLeftOfNotifications() {
        panel(layout = PanelLayout.SPLIT); assertTrue(left("section-TOGGLES") < left("section-NOTIFICATIONS"))
    }
    @Test fun sidesLeftIsTheNotifications() {
        panel(layout = PanelLayout.SIDES, side = PanelSide.LEFT)
        compose.onNodeWithTag("section-NOTIFICATIONS").assertExists(); compose.onNodeWithTag("section-TOGGLES").assertDoesNotExist()
        compose.onNodeWithText("Swipe down on the right half for controls").assertExists()
    }
    @Test fun sidesRightIsTheControls() {
        panel(layout = PanelLayout.SIDES, side = PanelSide.RIGHT)
        compose.onNodeWithTag("section-TOGGLES").assertExists(); compose.onNodeWithTag("section-NOTIFICATIONS").assertDoesNotExist()
        compose.onNodeWithText("Swipe down on the left half for notifications").assertExists()
    }
    @Test fun sidesLeftWithNotificationsHiddenIsEmpty() {
        panel(order = listOf(PanelSection.TOGGLES), layout = PanelLayout.SIDES, side = PanelSide.LEFT); compose.onNodeWithText("Customize").assertExists()
    }
    @Test fun notificationsSectionAsksForAccess() {
        panel(listener = ListenerState.NO_ACCESS); compose.onNodeWithText("Allow notification access").performScrollTo()
    }

    @Test fun settingsMoveUpSaves() {
        val g = compose.settings(SettingsScreen.PANEL); val before = g.store.state.value.panelSections.indexOfFirst { it.section == PanelSection.MEDIA }
        compose.onNodeWithContentDescription("Move Media up").performScrollTo().performClick(); compose.waitForIdle()
        assertEquals(before - 1, g.store.state.value.panelSections.indexOfFirst { it.section == PanelSection.MEDIA })
    }
    @Test fun settingsMoveDownSaves() {
        val g = compose.settings(SettingsScreen.PANEL)
        compose.onNodeWithContentDescription("Move Quick toggles down").performScrollTo().performClick(); compose.waitForIdle()
        assertEquals(PanelSection.TOGGLES, g.store.state.value.panelSections[1].section)
    }
    @Test fun settingsEdgesCannotMoveFurther() {
        compose.settings(SettingsScreen.PANEL)
        compose.onNodeWithContentDescription("Move Quick toggles up").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithContentDescription("Move Next event down").performScrollTo().assertIsNotEnabled()
    }
    @Test fun settingsSwitchHidesASection() {
        val g = compose.settings(SettingsScreen.PANEL); compose.onNodeWithText("Media").performScrollTo().performClick(); compose.waitForIdle()
        assertFalse(g.store.state.value.panelSections.first { it.section == PanelSection.MEDIA }.on)
    }
    @Test fun settingsLayoutSaves() {
        val g = compose.settings(SettingsScreen.PANEL); compose.onNodeWithText("Split").performScrollTo().performClick(); compose.waitForIdle()
        assertEquals(PanelLayout.SPLIT, g.store.state.value.panelLayout)
    }

    @Config(qualifiers = "sw840dp-w1200dp-h840dp-land")
    // The whole width on tablets and unfolded Folds too (owner, 2026-12-13; was a card of at most 480 dp).
    @Test fun tabletPanelCoversTheWidth() { panel(); assertTrue(compose.onNodeWithTag("panel").getUnclippedBoundsInRoot().width > 1160.dp) }
    @Config(qualifiers = "sw840dp-w1200dp-h840dp-land")
    @Test fun tabletTwoSidesCoverTheWidth() {
        panel(layout = PanelLayout.SIDES, side = PanelSide.RIGHT); assertTrue(compose.onNodeWithTag("panel").getUnclippedBoundsInRoot().width > 1160.dp)
        panel(layout = PanelLayout.SIDES, side = PanelSide.LEFT); assertTrue(compose.onNodeWithTag("panel").getUnclippedBoundsInRoot().width > 1160.dp)
    }

    // ---- Swiping up closes the panel (home screen and over other apps alike) ----
    // A panel that fits the window: a longer one scrolls its list first.
    private fun swipeOn(tag: String, up: Boolean): Int {
        var backs = 0
        val fits = PanelSection.entries.map { SectionSetting(it, it == PanelSection.NOTIFICATIONS) }
        val state = HomeUiState(settings = FlexSettings(panelSections = fits), tokens = Styles.tokens(Style.PHONE, false), listener = ListenerState.CONNECTED)
        compose.setContent { FlexTheme(state.tokens) { PanelHost(state, null, HomeActions(onBack = { backs++ })) } }
        compose.onNodeWithTag(tag).performTouchInput { if (up) swipeUp() else swipeDown() }
        compose.waitForIdle()
        return backs
    }

    @Test fun swipeUpOnPanelClosesIt() = assertEquals(1, swipeOn("panel", up = true))
    @Test fun swipeUpOutsideClosesIt() = assertEquals(1, swipeOn("panelScrim", up = true))
    @Test fun swipeDownKeepsIt() = assertEquals(0, swipeOn("panel", up = false))

    // ---- Background: the wallpaper's colours, read once when the panel opens (battery first) ----
    private fun wallpaperPanel(lockScreen: Boolean): io.github.rejeb.flexui.fakes.FakeFlexWallpaper {
        val graph = io.github.rejeb.flexui.fakes.FakeAppGraph()
        (org.robolectric.RuntimeEnvironment.getApplication() as io.github.rejeb.flexui.FlexApplication).graph = graph
        graph.wallpaper.colors = listOf(0xFFD03030.toInt(), 0xFF3050C0.toInt())
        val state = HomeUiState(tokens = Styles.tokens(Style.PHONE, false))
        var tick by mutableStateOf(0)
        compose.setContent { FlexTheme(state.tokens) { tick; PanelHost(state, null, HomeActions(), lockScreen = lockScreen) } }
        compose.waitForIdle(); tick++; compose.waitForIdle()
        return graph.wallpaper
    }

    // ---- Stacks: a tap on an app's stack spreads it inside the panel, it doesn't close the panel ----
    private fun tapStack(layout: PanelLayout, side: PanelSide?, style: io.github.rejeb.flexui.core.settings.CardStyle = io.github.rejeb.flexui.core.settings.CardStyle.STACKS, tag: String = "stack"): Pair<Int, List<String>> {
        var backs = 0
        val opened = mutableListOf<String>()
        val items = (1..3).map {
            io.github.rejeb.flexui.core.notify.NotificationItem("k$it", "com.chat", 0, "Ana", "message $it", 1_000L * it, ongoing = false, media = false, groupSummary = false)
        }
        val state = HomeUiState(
            settings = FlexSettings(panelLayout = layout, cards = style),
            tokens = Styles.tokens(Style.PHONE, false), listener = ListenerState.CONNECTED, notifications = items,
        )
        compose.setContent { FlexTheme(state.tokens) { PanelHost(state, side, HomeActions(onBack = { backs++ }, onOpenNotification = { opened += it })) } }
        compose.onNodeWithTag("$tag-com.chat#0").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Show less").assertExists()
        return backs to opened
    }

    @Test fun tappingAStackSpreadsItInTheTilesPanel() = assertEquals(0 to emptyList<String>(), tapStack(PanelLayout.TILES, null))
    @Test fun tappingAStackSpreadsItInTheTwoSidesPanel() = assertEquals(0 to emptyList<String>(), tapStack(PanelLayout.SIDES, PanelSide.LEFT))
    @Test fun tappingAByAppCardSpreadsItInThePanel() =
        assertEquals(0 to emptyList<String>(), tapStack(PanelLayout.TILES, null, io.github.rejeb.flexui.core.settings.CardStyle.STACKED, "group"))

    @Test fun readsThePhonesWallpaperOnce() = assertEquals(listOf(false), wallpaperPanel(lockScreen = false).asked)
    @Test fun lockScreenReadsTheLockWallpaper() = assertEquals(listOf(true), wallpaperPanel(lockScreen = true).asked)
}
