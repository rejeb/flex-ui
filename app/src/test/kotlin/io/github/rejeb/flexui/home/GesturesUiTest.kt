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

import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.test.swipe
import io.github.rejeb.flexui.core.home.PanelSide
import io.github.rejeb.flexui.core.settings.PanelLayout
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.click
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.Layers
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.fakes.fakeKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
open class GesturesUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val main = MainDispatcherRule()
    private lateinit var graph: FakeAppGraph

    /** No [layout]: the first one, A–Z here (the fakes are installed together): Camera, Clock, Maps, Phone. */
    private fun home(
        labels: List<String> = listOf("Maps", "Clock", "Phone", "Camera"), panel: PanelLayout = PanelLayout.TILES,
        layout: List<AppKey?> = emptyList(), searchBar: Boolean = false,
    ): HomeViewModel {
        graph = FakeAppGraph(labels = labels, settings = FlexSettings(panelLayout = panel, layout = layout, searchBar = searchBar))
        val vm = HomeViewModel(graph, io = Dispatchers.Unconfined); compose.setContent { HomeRoute(vm) }; return vm
    }
    private fun swipeUp() = compose.onRoot().performTouchInput { swipeUp() }
    private fun swipeDown() = compose.onRoot().performTouchInput { swipeDown() }
    private fun pressBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    @Test fun swipeUpOpensSearch() { home(); swipeUp(); compose.onNodeWithTag("appSearch").assertIsDisplayed() }

    @Test fun swipeDownOpensPanelAndBackCloses() {
        home(); swipeDown(); compose.onNodeWithTag("panel").assertIsDisplayed(); pressBack(); compose.onNodeWithTag("panel").assertDoesNotExist()
    }

    // Two sides: a swipe down on the left half opens the notification centre, on the right half the controls.
    @Test fun twoSidesOpenTheirOwnHalf() {
        val vm = home(panel = PanelLayout.SIDES)
        listOf(0.2f to PanelSide.LEFT, 0.8f to PanelSide.RIGHT).forEach { (x, side) ->
            compose.onRoot().performTouchInput { swipe(Offset(width * x, height * 0.1f), Offset(width * x, height * 0.45f)) }
            assertEquals(Layer.Panel(side), vm.state.value.layers.top)
            compose.onNodeWithTag("panel-SIDES").assertIsDisplayed()
            compose.onNodeWithTag("section-NOTIFICATIONS", useUnmergedTree = true).run { if (side == PanelSide.LEFT) assertExists() else assertDoesNotExist() }
            compose.onNodeWithTag("section-TOGGLES", useUnmergedTree = true).run { if (side == PanelSide.RIGHT) assertExists() else assertDoesNotExist() }
            pressBack(); compose.waitForIdle()
        }
    }

    @Test fun searchFindsAndLaunches() {
        val vm = home(searchBar = true); compose.onNodeWithTag("searchBar").performClick()
        compose.onNodeWithTag("appSearchField").performTextInput("clo")
        compose.onAllNodesWithTag("searchResult").assertCountEquals(1)
        compose.onNodeWithTag("searchResult").performClick()
        assertEquals(listOf(fakeKey(1)), graph.launched); assertEquals(Layers(), vm.state.value.layers)
    }

    // A swipe down that starts on an app (top half) opens the panel; it doesn't also launch the app.
    @Test fun swipeOverAnAppDoesNotLaunchIt() {
        home(); compose.onNodeWithText("Maps").performTouchInput { swipeDown(startY = centerY, endY = centerY + 300f) }
        compose.onNodeWithTag("panel").assertIsDisplayed(); assertEquals(emptyList<Any>(), graph.launched)
    }

    // A short swipe that never leaves the app's icon still isn't a tap: no launch.
    @Test fun swipeWithinAnAppDoesNotLaunchIt() {
        home(); compose.onNodeWithText("Maps").performTouchInput { swipeDown(startY = top + 1f, endY = bottom - 1f) }
        assertEquals(emptyList<Any>(), graph.launched)
    }

    @Test fun tapStillLaunches() { home(); compose.onNodeWithText("Maps").performClick(); assertEquals(listOf(fakeKey(0)), graph.launched) }

    private fun longPressEmptySpace() = compose.onNodeWithTag("pages").performTouchInput { longClick(bottomCenter - Offset(0f, 20f)) }

    // Like Android launchers: a small menu where the finger is, not settings straight away.
    @Test fun longPressOnEmptySpaceOpensTheHomeMenu() {
        val vm = home(); longPressEmptySpace()
        assertTrue(vm.state.value.layers.top is Layer.HomeMenu); compose.onNodeWithTag("homeMenu").assertIsDisplayed()
        listOf("Theme", "Wallpaper", "Arrange icons", "Home settings").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        pressBack(); assertEquals(Layers(), vm.state.value.layers)
    }

    // Pressed near the bottom edge, it still fits on screen.
    @Test fun theHomeMenuStaysOnScreen() {
        home(); longPressEmptySpace()
        val menu = compose.onNodeWithTag("homeMenu").fetchSemanticsNode().boundsInRoot
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue("$menu in $root", menu.top >= root.top && menu.bottom <= root.bottom && menu.left >= root.left && menu.right <= root.right)
    }

    @Test fun aTapOutsideClosesTheHomeMenu() {
        val vm = home(); longPressEmptySpace()
        compose.onNodeWithTag("homeMenuScrim").performTouchInput { click(topCenter + Offset(0f, 40f)) }
        assertEquals(Layers(), vm.state.value.layers)
    }

    @Test fun homeSettingsOpensTheSettingsList() {
        val vm = home(); longPressEmptySpace(); compose.onNodeWithText("Home settings").performClick()
        assertEquals(listOf(Layer.Settings(SettingsScreen.MAIN)), vm.state.value.layers.stack); compose.onNodeWithTag("settingsList").assertIsDisplayed()
        pressBack(); assertEquals(Layers(), vm.state.value.layers)
    }

    @Test fun themeOpensTheThemeScreen() {
        val vm = home(); longPressEmptySpace(); compose.onNodeWithText("Theme").performClick()
        assertEquals(listOf(Layer.Settings(SettingsScreen.THEME)), vm.state.value.layers.stack)
    }

    // Android's own picker; the menu closes behind it.
    @Test fun wallpaperOpensAndroidsPicker() {
        val vm = home(); longPressEmptySpace(); compose.onNodeWithText("Wallpaper").performClick()
        assertEquals(1, graph.wallpaper.picks); assertEquals(Layers(), vm.state.value.layers)
    }

    // Arrange icons closes the gaps (an empty cell, an uninstalled app's) and keeps the order: Phone, Maps, then
    // Camera and Clock, which had no cell and were placed after them.
    @Test fun arrangeIconsClosesGaps() {
        val vm = home(layout = listOf(fakeKey(2), null, fakeKey(9), fakeKey(0)))
        longPressEmptySpace(); compose.onNodeWithText("Arrange icons").performClick()
        assertEquals(listOf(2, 0, 3, 1).map(::fakeKey), graph.store.state.value.layout); assertEquals(Layers(), vm.state.value.layers)
    }

    // The settings list's close button: back to the home screen, on the page it was on.
    @Test fun theSettingsCloseButtonGoesBackHome() {
        val vm = home(); longPressEmptySpace(); compose.onNodeWithText("Home settings").performClick()
        compose.onNodeWithContentDescription("Close settings").performClick()
        assertEquals(Layers(), vm.state.value.layers)
    }

    @Test fun longPressOnAnAppDoesNotOpenSettings() {
        val vm = home(); compose.onNodeWithText("Maps").performTouchInput { longClick() }
        assertEquals(false, vm.state.value.layers.top is Layer.Settings)
    }

    @Test fun longPressOnAnAppOpensItsPopup() {
        val vm = home(); compose.onNodeWithText("Maps").performTouchInput { longClick() }
        assertEquals(Layer.Popup(fakeKey(0)), vm.state.value.layers.top); assertEquals(emptyList<Any>(), graph.launched)
    }

    private fun centerOf(label: String) = compose.onNodeWithText(label).fetchSemanticsNode().boundsInRoot.center

    /** Long-press [from], then drag it onto [to] and let go. */
    private fun drag(from: String, to: String) = dragTo(from, centerOf(to))

    /** Long-press [from], then drag it to [b] and let go. */
    private fun dragTo(from: String, b: Offset) {
        val a = centerOf(from)
        compose.onRoot().performTouchInput {
            down(a); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100); moveTo(a + (b - a) / 4f)
            moveTo(a + (b - a) / 2f); moveTo(b); up()
        }
    }

    // Camera, Clock, Maps, Phone. Camera dropped on Maps: the two trade cells, Clock and Phone stay.
    @Test fun dragOntoAnAppSwaps() {
        val vm = home(); drag("Camera", "Maps")
        assertEquals(listOf(fakeKey(0), fakeKey(1), fakeKey(3), fakeKey(2)), graph.store.state.value.layout)
        assertEquals(Layers(), vm.state.value.layers) // the popup closed as the drag began
    }

    // Camera, Clock, Maps, Phone. Camera dropped between Clock and Maps lands there; Clock shifts back into its cell.
    @Test fun dragBetweenTwoAppsShifts() {
        home(); dragTo("Camera", (centerOf("Clock") + centerOf("Maps")) / 2f)
        assertEquals(listOf(fakeKey(1), fakeKey(3), fakeKey(0), fakeKey(2)), graph.store.state.value.layout)
    }

    // Dragged straight up onto the app above it: the two swap, and nothing opens (a held press is not a swipe).
    @Test fun dragUpMovesWithoutOpeningSearch() {
        val labels = ('A'..'H').map { "Item $it" }
        val vm = home(labels = labels); val cols = vm.state.value.grid.cols
        drag(labels[cols], labels[0])
        val keys = labels.indices.map(::fakeKey)
        assertEquals(keys.toMutableList().apply { this[0] = keys[cols]; this[cols] = keys[0] }, graph.store.state.value.layout)
        assertEquals(Layers(), vm.state.value.layers)
    }

    // Held at the right edge, the dragged app turns to the next page, then swaps with the app in its first cell.
    @Test fun dragAcrossPages() {
        val labels = (1..40).map { "App %02d".format(it) }
        val vm = home(labels = labels); val size = vm.state.value.grid.size
        val firstCell = compose.onNodeWithText(labels[0]).fetchSemanticsNode().boundsInRoot.center
        val from = compose.onNodeWithText(labels[1]).fetchSemanticsNode().boundsInRoot.center
        val edge = Offset(compose.onNodeWithTag("pages").fetchSemanticsNode().boundsInRoot.right - 4f, from.y)
        compose.onRoot().performTouchInput {
            down(from); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo((from + edge) / 2f); moveTo(edge); advanceEventTime(1_000); moveBy(Offset(-1f, 0f))
        }
        compose.waitForIdle(); assertEquals(1, vm.state.value.page)
        compose.onRoot().performTouchInput { moveTo(firstCell); up() }
        val keys = labels.indices.map(::fakeKey)
        assertEquals(keys.toMutableList().apply { this[1] = keys[size]; this[size] = keys[1] }, graph.store.state.value.layout)
    }

    @Test fun sidewaysSwipeOpensNothing() { val vm = home(); compose.onRoot().performTouchInput { swipeLeft() }; assertEquals(Layers(), vm.state.value.layers) }
}

@Config(qualifiers = "sw840dp-w840dp-h1200dp")
class GesturesUiTabletPortraitTest : GesturesUiTest()

@Config(qualifiers = "sw840dp-w1200dp-h840dp-land")
class GesturesUiTabletLandscapeTest : GesturesUiTest()
