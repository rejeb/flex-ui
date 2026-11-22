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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.WindowDp
import io.github.rejeb.flexui.core.home.Grid
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.fakes.fakeKey
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class LargeScreenHomeTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val main = MainDispatcherRule()
    private fun key(i: Int) = fakeKey(i)

    @Config(qualifiers = "sw800dp-w1280dp-h800dp-land")
    @Test fun tabletUsesTheLargeGrid() { compose.showHome(apps = 60, largeCols = 8, largeRows = 5); compose.onAllNodesWithTag("cell-page0").assertCountEquals(40) }

    @Config(qualifiers = "sw411dp-w411dp-h891dp")
    @Test fun phoneUsesThePhoneGrid() { compose.showHome(apps = 60); compose.onAllNodesWithTag("cell-page0").assertCountEquals(30) }

    @Config(qualifiers = "sw411dp-w891dp-h411dp-land")
    @Test fun phoneInLandscapeSwapsTheGrid() { compose.showHome(apps = 60, cols = 4, rows = 6); compose.onAllNodesWithTag("cell-page0").assertCountEquals(24) }

    @Config(qualifiers = "sw800dp-w1280dp-h800dp-land")
    @Test fun largeScreensHoldSix() { compose.showHome(apps = 10, docked = 6); compose.onAllNodesWithTag("dockApp").assertCountEquals(6) }

    @Config(qualifiers = "sw800dp-w1280dp-h800dp-land")
    @Test fun dockIsCentredAndCapped() {
        compose.showHome(apps = 10, docked = 6)
        val dock = compose.onNodeWithTag("dock").getUnclippedBoundsInRoot(); val bar = compose.onNodeWithTag("searchBar").getUnclippedBoundsInRoot()
        assertTrue(dock.width <= 600.dp); assertTrue(bar.width <= 600.dp)
        assertEquals((1280.dp - dock.right).value, dock.left.value, 1f) // centred
    }

    @Config(qualifiers = "sw411dp-w411dp-h891dp")
    @Test fun phoneDockUsesTheWholeWidth() { compose.showHome(apps = 10, docked = 4); assertTrue(compose.onNodeWithTag("dock").getUnclippedBoundsInRoot().width > 380.dp) }

    // Unfolding: 5×6 = 30 apps a page on the phone, 8×5 = 40 on the open foldable. Page 2 starts at the 31st app,
    // which is on page 1 once unfolded; staying on "page 2" would show apps 41–50 instead.
    @Test fun unfoldKeepsTheSameApps() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 50, settings = FlexSettings(largeCols = 8, largeRows = 5)), io = Dispatchers.Unconfined)
        // Each window reaches the state through combine, which may hand over later (it yields): wait for its grid.
        vm.onWindowChanged(WindowDp(411, 891, 411)); vm.state.first { it.grid == Grid(5, 6) && it.pages.size == 2 }; vm.setPage(1)
        val first = vm.state.value.pages[1].first()!!.key; vm.onWindowChanged(WindowDp(884, 1104, 884))
        val unfolded = vm.state.first { it.grid == Grid(8, 5) }
        assertEquals(0, unfolded.page); assertTrue(unfolded.pages[unfolded.page].any { it?.key == first })
    }

    @Test fun rightClickOpensThePopup() {
        val pushed = mutableListOf<Layer>(); val launched = mutableListOf<AppKey>()
        compose.showHome(apps = 3, onPopup = { pushed += Layer.Popup(it) }, onLaunch = { launched += it })
        compose.onNodeWithText("App 1").performMouseInput { rightClick() }
        assertEquals(Layer.Popup(key(1)), pushed.last()); assertTrue(launched.isEmpty())
    }

    @Test fun mouseWheelTurnsPages() {
        val pages = mutableListOf<Int>()
        compose.showHome(apps = 25, cols = 4, rows = 5, onPage = { pages += it })
        // The test mouse starts at the window's corner (the time and date): put it on the pages first.
        compose.onNodeWithTag("pages").performMouseInput { moveTo(center); scroll(1f) }
        compose.waitForIdle(); assertEquals(1, pages.last())
    }
}
