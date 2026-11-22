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

import io.github.rejeb.flexui.R
import org.robolectric.RuntimeEnvironment
import androidx.compose.ui.geometry.Offset
import io.github.rejeb.flexui.core.settings.IconStyle
import io.github.rejeb.flexui.wallpaper.FlexWall
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.FakeFlexWallpaper
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Theme screen: Phone and Big Board, how each looks, and nothing that changes the layout. */
@RunWith(RobolectricTestRunner::class)
open class ThemeSettingsTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val main = MainDispatcherRule()
    private var settings by mutableStateOf(FlexSettings())
    private var opened: SettingsScreen? = null
    private val wallpaper = FakeFlexWallpaper()
    /** The screen's lifecycle, moved by hand (returning from Android's preview resumes it). */
    private val lifecycle = object : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry
        fun handleLifecycleEvent(e: Lifecycle.Event) = registry.handleLifecycleEvent(e)
    }

    private fun theme(style: Style = Style.PHONE) {
        settings = settings.copy(style = style)
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycle) {
                FlexTheme(Styles.tokens(Style.PHONE, false)) { ThemeSettings(settings, { t -> settings = t(settings) }, onOpen = { opened = it }, wallpaper = wallpaper) }
            }
        }
        compose.waitForIdle()
    }

    // ---- One background: Big Board's grid is the phone's wallpaper, added and set through Android's preview ----

    @Test fun pickingBoardOffersTheWallpaper() {
        theme(); compose.onNodeWithTag("theme-BOARD").performScrollTo().performClick()
        assertEquals(Style.BOARD, settings.style); assertEquals(1, wallpaper.offers)
    }

    @Test fun noOfferWhenAlreadyActive() {
        wallpaper.active = true
        theme(); compose.onNodeWithTag("theme-BOARD").performScrollTo().performClick()
        assertEquals(Style.BOARD, settings.style); assertEquals(0, wallpaper.offers)
    }

    // Back to Phone: Android keeps whatever wallpaper is set.
    @Test fun pickingPhoneLeavesWallpaperAlone() {
        wallpaper.active = true
        theme(Style.BOARD); compose.onNodeWithTag("theme-PHONE").performScrollTo().performClick()
        assertEquals(Style.PHONE, settings.style); assertEquals(0, wallpaper.offers)
    }

    // Backed out of Android's preview: Big Board stays, and a row offers the wallpaper again until it is set.
    @Test fun backedOutShowsUseWallpaperRow() {
        theme(Style.BOARD)
        compose.onNodeWithText("Use the Big Board wallpaper").performScrollTo().performClick()
        assertEquals(1, wallpaper.offers)
        wallpaper.active = true
        compose.runOnIdle { lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE); lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_RESUME) }
        compose.waitForIdle()
        compose.onNodeWithText("Use the Big Board wallpaper").assertDoesNotExist()
    }

    @Test fun phoneNeverShowsUseWallpaperRow() { theme(Style.PHONE); compose.onNodeWithText("Use the Big Board wallpaper").assertDoesNotExist() }

    private fun y(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y

    /** A theme card; the shape chips are selectable too, but they aren't the theme choice. */
    private val themeCard = SemanticsMatcher("theme card") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("theme-") == true }

    @Test fun themesInOrder() {
        theme(); assertTrue(y("theme-PHONE") < y("theme-BOARD")); assertTrue(y("theme-BOARD") < y("theme-TONAL")); assertTrue(y("theme-TONAL") < y("theme-INK")); assertTrue(y("theme-INK") < y("theme-GLASS"))
        compose.onAllNodes(isSelectable() and themeCard).assertCountEquals(Style.entries.size)
    }

    // Tonal is coloured from the user's own wallpaper: nothing to offer.
    @Test fun pickingTonalLeavesTheWallpaperAlone() {
        theme(); compose.onNodeWithTag("theme-TONAL").performScrollTo().performClick()
        assertEquals(Style.TONAL, settings.style); assertEquals(0, wallpaper.offers)
    }
    @Test fun tonalNeverShowsUseWallpaperRow() { theme(Style.TONAL); compose.onNodeWithText("Use the Big Board wallpaper").assertDoesNotExist() }
    // The Tonal card's small home is in the wallpaper's colour: the home wallpaper's colours are read for it.
    @Test fun tonalCardUsesTheWallpaperColour() {
        wallpaper.colors = listOf(0xFF00AA00.toInt()); theme(); assertTrue(false in wallpaper.asked)
    }
    // ---- Ink's paper: offered like Big Board's grid ----
    @Test fun pickingInkOffersThePaper() {
        theme(); compose.onNodeWithTag("theme-INK").performScrollTo().performClick()
        assertEquals(Style.INK, settings.style); assertEquals(listOf(FlexWall.INK), wallpaper.offered)
    }
    @Test fun inkOffersThePaperOverTheGrid() {
        wallpaper.current = FlexWall.BOARD
        theme(Style.BOARD); compose.onNodeWithTag("theme-INK").performScrollTo().performClick(); assertEquals(listOf(FlexWall.INK), wallpaper.offered)
    }
    @Test fun noOfferWhenThePaperIsSet() {
        wallpaper.current = FlexWall.INK
        theme(); compose.onNodeWithTag("theme-INK").performScrollTo().performClick(); assertEquals(emptyList<FlexWall>(), wallpaper.offered)
    }
    @Test fun noPreviewKeepsTheRow() {
        wallpaper.canOffer = false
        theme(Style.INK); compose.onNodeWithText("Use the Ink paper wallpaper").performScrollTo().performClick()
        compose.onNodeWithText("Use the Ink paper wallpaper").assertExists()
    }
    @Test fun pickingTonalLeavesThePaperAlone() {
        wallpaper.current = FlexWall.INK
        theme(Style.INK); compose.onNodeWithTag("theme-TONAL").performScrollTo().performClick(); assertEquals(emptyList<FlexWall>(), wallpaper.offered)
    }
    // Glass sits on the user's own wallpaper: nothing to offer, the row never shows.
    @Test fun pickingGlassLeavesTheWallpaperAlone() {
        theme(); compose.onNodeWithTag("theme-GLASS").performScrollTo().performClick()
        assertEquals(Style.GLASS, settings.style); assertEquals(emptyList<FlexWall>(), wallpaper.offered)
    }
    // The Icons row names the shape and the style in use: each theme's own until others are picked for it.
    @Test fun phoneIconsRowNamesCircleNormal() { theme(); compose.onNodeWithText("Circle · Normal").assertExists() }
    @Test fun glassIconsRowNamesCircleNormal() { theme(Style.GLASS); compose.onNodeWithText("Circle · Normal").assertExists() }
    @Test fun inkIconsRowNamesNoneNormal() { theme(Style.INK); compose.onNodeWithText("None · Normal").assertExists() }
    @Test fun tonalIconsRowNamesSquircleNormal() { theme(Style.TONAL); compose.onNodeWithText("Squircle · Normal").assertExists() }
    @Test fun boardIconsRowNamesNoneBigBoard() { theme(Style.BOARD); compose.onNodeWithText("None · Big Board").assertExists() }

    @Test fun pickingSaves() {
        theme(); compose.onNodeWithTag("theme-BOARD").performScrollTo().performClick(); assertEquals(Style.BOARD, settings.style)
    }

    @Test fun theChosenThemeIsMarked() {
        theme(Style.BOARD); compose.onNodeWithTag("theme-BOARD").assertIsSelected(); compose.onNodeWithTag("theme-PHONE").assertIsNotSelected()
    }

    @Test fun eachThemeHasAPreview() { theme(); compose.onAllNodesWithTag("themePreview", useUnmergedTree = true).assertCountEquals(Style.entries.size) }

    // What Phone can't follow (theme stores, icon packs, themed icons) belongs to the phone's own home screen.
    @Test fun phoneExplainsWhatStaysWithThePhone() {
        theme()
        val note = compose.onNodeWithText("stay with that home screen", substring = true).fetchSemanticsNode().positionInRoot.y
        assertTrue(note > y("theme-PHONE") && note < y("theme-BOARD"))
    }

    // Scanlines stay out of Big Board for good.
    @Test fun noScanlines() { theme(Style.BOARD); compose.onNodeWithText("Scanlines").assertDoesNotExist() }

    // The style is picked on the Icons screen (owner, 2026-11-28): no switch here, on any Android version.
    @Test fun noThemedIconsSwitch() { theme(); compose.onNodeWithText("Themed icons").assertDoesNotExist() }

    // ---- Icons: one row opening its own screen, for the shape and the style (owner, 2026-11-28) ----

    @Test fun noShapeOrStyleChips() {
        theme(); compose.onAllNodes(SemanticsMatcher("shape or style chip") { n -> n.config.getOrNull(SemanticsProperties.TestTag)?.let { it.startsWith("shape-") || it.startsWith("style-") } == true }).assertCountEquals(0)
    }

    @Test fun iconsRowNamesShapeAndStyle() {
        settings = settings.copy(iconStyles = mapOf(Style.TONAL to IconStyle.GLASS)); theme(Style.TONAL)
        compose.onNodeWithText("Icons").assertExists(); compose.onNodeWithText("Squircle · Glass").assertExists()
        settings = settings.copy(iconShapes = mapOf(Style.TONAL to IconShape.CIRCLE)); compose.waitForIdle()
        compose.onNodeWithText("Circle · Glass").assertExists()
    }

    @Test fun iconsRowOpensIcons() {
        theme(); compose.onNodeWithTag("iconsRow").performScrollTo().performClick(); assertEquals(SettingsScreen.ICONS, opened)
    }

    @Test fun iconsRowSitsUnderTheThemes() { theme(); assertTrue(y("iconsRow") > y("theme-BOARD")) }

    // The arrow at the row's end points forward: right, or left in right-to-left languages.
    @Test fun chevronPointsForward() {
        val ltr = chevronLines(10f, 20f, rtl = false); val rtl = chevronLines(10f, 20f, rtl = true)
        assertEquals(Offset(10f, 10f), ltr[0].second); assertEquals(Offset(0f, 10f), rtl[0].second)
    }

    // Big Board starts without tiles (owner, 2026-11-28): its card doesn't promise them (final review).
    @Test fun boardNoteDoesNotPromiseTiles() {
        theme(); compose.onNodeWithText("glyph icons", substring = true).assertExists()
        compose.onNodeWithText("outlined icons", substring = true).assertDoesNotExist()
    }

    // Five radio buttons on the whole screen, one per theme card (deferred minor, plan 1: the old matcher counted the
    // cards it had picked by their tag, so it couldn't fail).
    @Test fun themeCardsAreTheOnlyThemeChoice() {
        theme()
        val radios = compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)).fetchSemanticsNodes()
        assertEquals(Style.entries.map { "theme-${it.name}" }, radios.map { it.config.getOrNull(SemanticsProperties.TestTag) })
    }

    @Test fun mainListShowsTheTheme() {
        compose.settings(SettingsScreen.MAIN)
        compose.onNodeWithTag("settingsList").performScrollToNode(hasText("Theme"))
        compose.onNodeWithText("Theme").assertIsDisplayed()
        compose.onNodeWithText("Phone").assertIsDisplayed()
        compose.onNodeWithText("Theme").performClick()
        compose.onNodeWithTag("theme-PHONE").assertExists()
    }

    // The note under Phone lists what Phone follows: the icon shape stays Flex UI's, under Icons (plan 6's review: the
    // note said "…and icon shape", the more text said the opposite).
    @Test fun phoneNoteLeavesTheShapeToIcons() {
        val note = RuntimeEnvironment.getApplication().getString(R.string.theme_phone_note)
        assertEquals("Your phone's colours, dark mode and font.", note)
    }
}
