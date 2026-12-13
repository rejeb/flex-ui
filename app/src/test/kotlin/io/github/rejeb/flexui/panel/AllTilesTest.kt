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

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.compose.ui.unit.height
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import io.github.rejeb.flexui.FlexApplication
import io.github.rejeb.flexui.core.home.PanelSide
import io.github.rejeb.flexui.notify.ListenerState
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.PanelLayout
import io.github.rejeb.flexui.core.settings.PanelSection
import io.github.rejeb.flexui.core.settings.SectionSetting
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.panel.system.addBackCamera
import io.github.rejeb.flexui.panel.system.app
import io.github.rejeb.flexui.panel.system.setCanWrite
import io.github.rejeb.flexui.panel.system.setHasMobileData
import io.github.rejeb.flexui.panel.system.setNfc
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The panel's two steps (owner, 2026-12-06): the first slide's short row and All tiles, then every tile in pages of
 * 16, reached by the button or a second slide down.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h900dp")
class AllTilesTest {
    @get:Rule val compose = createComposeRule()
    private var asks = 0
    private var backs = 0

    private fun panel(
        allTiles: Boolean = false, layout: PanelLayout = PanelLayout.TILES, side: PanelSide? = null,
        flash: Boolean = true, hasMobileData: Boolean = true, sections: List<PanelSection> = PanelSection.entries,
    ) {
        if (flash) addBackCamera("0")
        setNfc(true); setHasMobileData(hasMobileData); setCanWrite(true)
        (app as FlexApplication).graph = FakeAppGraph()
        val settings = FlexSettings(panelLayout = layout, panelSections = PanelSection.entries.map { SectionSetting(it, it in sections) })
        val state = HomeUiState(settings = settings, tokens = Styles.tokens(Style.PHONE, false), listener = ListenerState.CONNECTED)
        val actions = HomeActions(onAllTiles = { asks++ }, onBack = { backs++ })
        compose.setContent { FlexTheme(state.tokens) { PanelHost(state, side, actions, allTiles = allTiles) } }
        compose.waitForIdle()
    }
    private val tile = SemanticsMatcher("a tile") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("toggle-") == true }
    private fun tags() = compose.onAllNodes(tile).fetchSemanticsNodes().map { it.config[SemanticsProperties.TestTag].removePrefix("toggle-") }
    /** The tiles on screen now (all pages are there for TalkBack; one shows). */
    private fun onScreen() = tags().filter { compose.onNodeWithTag("toggle-$it").isDisplayed() }
    private fun swipeDownOn(tag: String) { compose.onNodeWithTag(tag).performTouchInput { swipeDown() }; compose.waitForIdle() }

    private val firstSix = listOf("WIFI", "MOBILE_DATA", "BLUETOOTH", "FLASHLIGHT", "DND", "AUTO_ROTATE")
    private val pageOne = firstSix + listOf(
        "AIRPLANE", "BATTERY_SAVER", "LOCATION", "DARK_THEME", "VOLUME", "NFC", "HOTSPOT", "NIGHT_LIGHT", "DATA_SAVER", "AUTO_SYNC",
    )
    private val pageTwo = listOf("STAY_AWAKE", "CAST", "LIVE_CAPTION")

    // ---- The first slide ----
    @Test fun firstSlideShowsTheFirstSixAndAllTiles() {
        panel(); assertEquals(firstSix, tags()); compose.onNodeWithTag("allTilesButton").assertExists()
    }
    // No torch, no SIM: the next tiles move up.
    @Test fun shortRowSkipsMissingTiles() {
        panel(flash = false, hasMobileData = false)
        assertEquals(listOf("WIFI", "BLUETOOTH", "DND", "AUTO_ROTATE", "AIRPLANE", "BATTERY_SAVER"), tags())
    }
    @Test fun tilesShortRowIsOneRow() {
        panel(); val tops = firstSix.map { compose.onNodeWithTag("toggle-$it").fetchSemanticsNode().boundsInRoot.top }.toSet()
        assertEquals(1, tops.size)
    }
    @Test fun listLayoutShortRowIsSixRows() {
        panel(layout = PanelLayout.LIST); assertEquals(firstSix, tags())
        val section = compose.onNodeWithTag("section-TOGGLES").fetchSemanticsNode().boundsInRoot.width
        firstSix.forEach { assertTrue(it, compose.onNodeWithTag("toggle-$it").fetchSemanticsNode().boundsInRoot.width > section * 0.8f) }
    }
    // Every tile stays a 48 dp touch target (Android's guideline): six in a row on a usual phone, two rows of three
    // on a narrow one (a small phone, a foldable's cover screen).
    private fun shortRow() = firstSix.map { compose.onNodeWithTag("toggle-$it").fetchSemanticsNode().boundsInRoot }
    @Config(qualifiers = "w360dp-h800dp")
    @Test fun usualPhoneKeepsOneRowOf48dpTiles() {
        panel(); val row = shortRow(); assertEquals(1, row.map { it.top }.toSet().size)
        row.forEach { assertTrue("$it", it.width >= 48f && it.height >= 48f) }
    }
    @Config(qualifiers = "w320dp-h640dp")
    @Test fun narrowPhoneShowsTwoRowsOfThree() {
        panel(); val row = shortRow(); assertEquals(listOf(3, 3), row.groupBy { it.top }.values.map { it.size })
        row.forEach { assertTrue("$it", it.width >= 48f && it.height >= 48f) }
    }
    // Tiles are 48 dp on every phone (owner, 2026-12-13): they grew with the screen (huge on a POCO C75, a Pixel Fold).
    private fun assertAll48(row: List<DpRect>) = row.forEach { assertEquals("$it", 48f, it.width.value, 0.5f); assertEquals("$it", 48f, it.height.value, 0.5f) }
    private fun shortRowDp() = firstSix.map { compose.onNodeWithTag("toggle-$it").getUnclippedBoundsInRoot() }
    private fun panelDp() = compose.onNodeWithTag("panel").getUnclippedBoundsInRoot()
    @Config(qualifiers = "w320dp-h640dp")
    @Test fun narrowPhoneTilesAre48dp() { panel(); assertAll48(shortRowDp()) }
    @Config(qualifiers = "w360dp-h800dp")
    @Test fun usualPhoneTilesAre48dp() { panel(); assertAll48(shortRowDp()) }
    @Config(qualifiers = "w412dp-h915dp")
    @Test fun largePhoneTilesAre48dp() { panel(); assertAll48(shortRowDp()) }
    @Config(qualifiers = "w412dp-h915dp")
    @Test fun iconOnlyTilesAre48dp() { panel(layout = PanelLayout.SIDES, side = PanelSide.RIGHT); assertAll48(shortRowDp()) }

    // An unfolded Fold (as wide as a tablet): the panel covers the width, the short row stays six 48 dp tiles, centred.
    @Config(qualifiers = "w790dp-h820dp")
    @Test fun unfoldedFoldPanelCoversTheWidth() { panel(); assertTrue("${panelDp()}", panelDp().width > 760.dp) }
    @Config(qualifiers = "w790dp-h820dp")
    @Test fun unfoldedFoldShortRowIsSix48dpTilesCentred() {
        panel(); val row = shortRowDp(); assertAll48(row); assertEquals(1, row.map { it.top }.toSet().size)
        val p = panelDp()
        assertEquals((p.left + p.right).value / 2, (row.first().left + row.last().right).value / 2, 1f)
        assertTrue("$row", row.last().right - row.first().left < 48.dp * 6 + 16.dp * 5 + 1.dp)
    }
    @Config(qualifiers = "w790dp-h820dp")
    @Test fun unfoldedFoldTilePagesAreCentred() {
        panel(allTiles = true); val row = pageOne.take(4).map { compose.onNodeWithTag("toggle-$it").getUnclippedBoundsInRoot() }
        assertEquals(1, row.map { it.top }.toSet().size)
        val p = panelDp()
        assertEquals((p.left + p.right).value / 2, (row.first().left + row.last().right).value / 2, 1f)
        assertTrue("$row", row.last().right - row.first().left < 400.dp)
    }

    @Test fun allTilesButtonAsksForAllTiles() { panel(); compose.onNodeWithTag("allTilesButton").performClick(); assertEquals(1, asks) }

    // ---- The second slide down ----
    @Test fun slideDownOnThePanelAsksForAllTiles() { panel(); swipeDownOn("panel"); assertEquals(1, asks); assertEquals(0, backs) }
    @Test fun slideDownOutsideAsksToo() {
        panel(sections = listOf(PanelSection.TOGGLES))
        compose.onNodeWithTag("panelScrim").performTouchInput { swipe(Offset(centerX, height * 0.6f), Offset(centerX, height * 0.95f)) }
        compose.waitForIdle(); assertEquals(1, asks)
    }
    @Test fun noSecondSlideWithTogglesOff() {
        panel(sections = listOf(PanelSection.NOTIFICATIONS)); swipeDownOn("panel"); assertEquals(0, asks)
        compose.onNodeWithTag("allTilesButton").assertDoesNotExist()
    }
    @Test fun noSecondSlideOnSidesLeftHalf() { panel(layout = PanelLayout.SIDES, side = PanelSide.LEFT); swipeDownOn("panel"); assertEquals(0, asks) }
    @Test fun noThirdSlide() { panel(allTiles = true); swipeDownOn("panel"); assertEquals(0, asks) }

    // ---- All tiles ----
    @Test fun allTilesShowsSixteenThenTheRest() {
        panel(allTiles = true); assertEquals(pageOne, onScreen())
        compose.onNodeWithTag("tilePages").performTouchInput { swipeLeft() }; compose.waitForIdle()
        assertEquals(pageTwo, onScreen())
    }
    @Test fun dotGoesToItsPage() {
        panel(allTiles = true); compose.onNodeWithTag("tilesDot-1").performClick(); compose.waitForIdle(); assertEquals(pageTwo, onScreen())
    }
    @Test fun allTilesHasBothSliders() {
        panel(allTiles = true); compose.onNodeWithTag("brightness").assertExists(); compose.onNodeWithTag("volume").assertExists()
    }
    // Even with the section switched off on the first slide.
    @Test fun allTilesKeepsTheSlidersWhenTheirSectionIsOff() {
        panel(allTiles = true, sections = listOf(PanelSection.TOGGLES)); compose.onNodeWithTag("volume").assertExists()
    }
    // A short screen (landscape, small phones): the last rows are below the panel's edge. A drag up on the tiles
    // scrolls the panel to them (the pages only take sideways drags) and doesn't go back.
    @Config(qualifiers = "w320dp-h470dp")
    @Test fun shortScreenScrollsToTheLastRow() {
        panel(allTiles = true); compose.onNodeWithTag("toggle-AUTO_SYNC").assertIsNotDisplayed()
        compose.onNodeWithTag("tilePages").performTouchInput { swipe(Offset(centerX, bottom - 10f), Offset(centerX, top + 10f), durationMillis = 800) }
        compose.waitForIdle()
        compose.onNodeWithTag("toggle-AUTO_SYNC").assertIsDisplayed(); assertEquals(0, backs)
    }
    // TalkBack tells controls apart by name: the media slider isn't the sound / vibrate tile.
    @Test fun everyControlOnAllTilesHasItsOwnName() {
        panel(allTiles = true)
        val control = hasClickAction() or SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)
        val names = compose.onAllNodes(control).fetchSemanticsNodes().map {
            it.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: it.config.getOrNull(SemanticsProperties.Text)?.joinToString { t -> t.text }.orEmpty()
        }
        assertEquals(names.toString(), names.distinct(), names)
        assertTrue(names.toString(), "Media volume" in names)
    }
    @Test fun backButtonGoesBack() { panel(allTiles = true); compose.onNodeWithTag("allTilesBack").performClick(); assertEquals(1, backs) }
    @Test fun swipeUpOnAllTilesGoesBack() {
        panel(allTiles = true); compose.onNodeWithTag("panel").performTouchInput { swipeUp() }; compose.waitForIdle(); assertEquals(1, backs)
    }
}
