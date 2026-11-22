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

import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.fakes.fakeKey
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
open class HomeScreenTest {
    @get:Rule val compose = createComposeRule()
    private fun key(i: Int) = fakeKey(i)

    // 20 apps a page on phones and on large screens, so the tablet runs below count the same pages.
    @Test fun oneDotPerPage() { compose.showHome(apps = 25, cols = 4, rows = 5, largeCols = 5, largeRows = 4); compose.onAllNodesWithTag("pageDot").assertCountEquals(2) }

    @Test fun noDotsForOnePage() { compose.showHome(apps = 3); compose.onAllNodesWithTag("pageDot").assertCountEquals(0) }

    // The dock shows icons without labels (the prototype's look), named for TalkBack: count names and labels.
    @Test fun dockAppAppearsOnce() {
        compose.showHome(apps = 10, docked = 1)
        compose.onAllNodes(hasText("App 0") or hasContentDescription("App 0")).assertCountEquals(1)
        compose.onAllNodesWithText("App 0").assertCountEquals(0)
    }

    @Test fun searchBarHidden() { compose.showHome(apps = 3, searchBar = false); compose.onNodeWithTag("searchBar").assertDoesNotExist() }

    @Test fun searchBarOpensSearch() { var opened = 0; compose.showHome(apps = 3, onSearch = { opened++ }); compose.onNodeWithTag("searchBar").performClick(); assertEquals(1, opened) }

    @Test fun tapLaunches() {
        val launched = mutableListOf<AppKey>(); compose.showHome(apps = 3, onLaunch = { launched += it })
        compose.onNodeWithText("App 1").performClick(); assertEquals(listOf(key(1)), launched)
    }

    // The bottom row is fixed: only the apps it holds, no empty slot to fill, and no row when the phone has none of them.
    @Test fun bottomRowHoldsOnlyItsApps() {
        compose.showHome(apps = 5, docked = 2); compose.onAllNodesWithTag("dockApp").assertCountEquals(2)
        compose.onAllNodesWithContentDescription("Add an app to the bottom row").assertCountEquals(0)
    }
    @Test fun noBottomRowWithoutItsApps() { compose.showHome(apps = 3); compose.onNodeWithTag("dock").assertDoesNotExist() }

    // Both themes show the apps by their names.
    private fun showsApps(style: Style) { compose.showHome(apps = 3, style = style); compose.onNodeWithText("App 2").assertExists() }
    @Test fun phoneShowsTheApps() = showsApps(Style.PHONE)
    @Test fun boardShowsTheApps() = showsApps(Style.BOARD)
    @Test fun tonalShowsTheApps() = showsApps(Style.TONAL)
    @Test fun inkShowsTheApps() = showsApps(Style.INK)
    @Test fun glassShowsTheApps() = showsApps(Style.GLASS)

    // Glass draws the whole home over the wallpaper: the time, the search bar and the bottom row.
    @Test fun glassShowsTheHome() {
        compose.showHome(apps = 3, docked = 1, style = Style.GLASS)
        listOf("glance", "searchBar", "dock").forEach { compose.onNodeWithTag(it).assertExists() }
    }

    // Ink draws the whole home: the time, the search bar and the bottom row.
    @Test fun inkShowsTheHome() {
        compose.showHome(apps = 3, docked = 1, style = Style.INK)
        listOf("glance", "searchBar", "dock").forEach { compose.onNodeWithTag(it).assertExists() }
    }

    // Tonal draws the whole home: the time, the search bar and the bottom row.
    @Test fun tonalShowsTheHome() {
        compose.showHome(apps = 3, docked = 1, style = Style.TONAL)
        listOf("glance", "searchBar", "dock").forEach { compose.onNodeWithTag(it).assertExists() }
    }

    // Big Board starts on None (owner, 2026-11-28): its glyphs stand alone. A picked shape puts them on the
    // prototype's outlined dark tiles. Phone's icons are the apps' own.
    @Test fun bigBoardStartsWithoutTiles() {
        compose.showHome(apps = 3, style = Style.BOARD)
        compose.onAllNodesWithTag("iconTile", useUnmergedTree = true).assertCountEquals(0)
    }
    @Test fun bigBoardIconsSitOnTilesOnceAShapeIsPicked() {
        compose.showHome(apps = 3, style = Style.BOARD, iconShapes = mapOf(Style.BOARD to IconShape.SQUIRCLE))
        compose.onAllNodesWithTag("iconTile", useUnmergedTree = true).assertCountEquals(3)
    }
    @Test fun phoneIconsHaveNoTile() {
        compose.showHome(apps = 3, style = Style.PHONE)
        compose.onAllNodesWithTag("iconTile", useUnmergedTree = true).assertCountEquals(0)
    }

    // Big Board draws app names as written (the text laid out on screen, not only what TalkBack reads).
    @Test fun bigBoardShowsNamesAsWritten() {
        compose.showHome(apps = 3, style = Style.BOARD)
        val drawn = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("App 2", useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(drawn)
        assertEquals("App 2", drawn.first().layoutInput.text.text)
    }
}

/** The spec runs every home screen test at tablet size too, in portrait and landscape. */
@Config(qualifiers = "sw840dp-w840dp-h1200dp")
class HomeScreenTabletPortraitTest : HomeScreenTest()

@Config(qualifiers = "sw840dp-w1200dp-h840dp-land")
class HomeScreenTabletLandscapeTest : HomeScreenTest()
