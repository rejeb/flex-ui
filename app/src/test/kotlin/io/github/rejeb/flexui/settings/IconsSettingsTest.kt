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

import io.github.rejeb.flexui.core.settings.AppKey

import io.github.rejeb.flexui.core.apps.AppCategory

import io.github.rejeb.flexui.core.apps.AppEntry

import io.github.rejeb.flexui.core.style.Styles
import org.junit.Assert.assertNull
import androidx.compose.ui.test.assertTextEquals
import io.github.rejeb.flexui.core.settings.IconStyle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.fakes.fakeEntries
import io.github.rejeb.flexui.home.HomeUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The Icons screen (owner, 2026-11-28), like Wallpaper & style › Icons: a preview of the home, the four shapes drawn
 * and named, then the six styles drawn as the camera, unnamed. Each theme starts on its own shape and style and keeps
 * the ones picked for it.
 */
@RunWith(RobolectricTestRunner::class)
open class IconsSettingsTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val main = MainDispatcherRule()
    private fun open(s: FlexSettings = FlexSettings(style = Style.BOARD)) = compose.settings(SettingsScreen.ICONS, s)
    private fun y(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y
    private fun shape(s: IconShape) = compose.onNodeWithTag("shape-${s.name}")

    private fun style(s: IconStyle) = compose.onNodeWithTag("style-${s.name}")

    @Test fun previewThenShapesThenStyles() { open(); assertTrue(y("iconsPreview") < y("shape-CIRCLE")); assertTrue(y("shape-CIRCLE") < y("style-NORMAL")) }

    @Test fun groupsAreTitledShapeAndStyle() { open(); compose.onNodeWithText("Shape").assertExists(); compose.onNodeWithText("Style").assertExists() }

    // The preview shows the shape and the style: TalkBack says so (plan 6's review: it said "this shape").
    @Test fun previewNamesTheIcons() { open(); compose.onNodeWithTag("iconsPreview").assertContentDescriptionEquals("Your home screen with these icons") }

    // TalkBack reaches the shapes and the styles by their group's heading (deferred minor, plan 1: "Circle" alone).
    @Test fun groupTitlesAreHeadings() {
        open(); listOf("Shape", "Style").forEach { compose.onNodeWithText(it).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)) }
    }

    // No wallpaper colours from Android: the preview sits on the theme's own background, else a dark stand-in, so the
    // white names read (deferred minor, plan 2: it fell back to the near-white settings surface).
    @Test fun previewBackdropWithoutWallpaperColours() {
        val dark = androidx.compose.ui.graphics.Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0xFF2B2D31), androidx.compose.ui.graphics.Color(0xFF16171A)))
        assertEquals(dark, previewBackdrop(Styles.tokens(Style.PHONE, false), null))
        assertEquals(dark, previewBackdrop(Styles.tokens(Style.TONAL, false), emptyList()))
        val ink = Styles.tokens(Style.INK, false)
        assertEquals(androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color(ink.background!!)), previewBackdrop(ink, null))
        val phone = Styles.tokens(Style.PHONE, false)
        assertEquals(io.github.rejeb.flexui.panel.panelBackdrop(phone, listOf(0xFF102030.toInt())), previewBackdrop(phone, listOf(0xFF102030.toInt())))
    }

    // Six styles, no text: the camera drawn in each, named for TalkBack; one choice, in one group.
    @Test fun sixStylesInOrderNamedForTalkBack() {
        open()
        val names = listOf("Normal", "Phone", "Big Board", "Tonal", "Ink", "Glass")
        assertEquals(names.size, IconStyle.entries.size)
        IconStyle.entries.zip(names).forEach { (st, name) ->
            style(st).assertContentDescriptionEquals(name)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        }
        val xs = IconStyle.entries.map { style(it).fetchSemanticsNode().positionInRoot.x }
        assertEquals(xs.sorted(), xs)
        style(IconStyle.NORMAL).onParent().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup))
    }

    @Test fun eachThemeStartsOnItsOwnStyle() {
        open(); style(IconStyle.BOARD).assertIsSelected(); style(IconStyle.NORMAL).assertIsNotSelected()
    }
    @Test fun tonalStartsOnNormal() { open(FlexSettings(style = Style.TONAL)); style(IconStyle.NORMAL).assertIsSelected() }

    @Test fun pickingAStyleSavesItForThisThemeOnly() {
        val graph = open(FlexSettings(style = Style.TONAL, iconStyles = mapOf(Style.PHONE to IconStyle.INK)))
        style(IconStyle.GLASS).performScrollTo().performClick()
        assertEquals(mapOf(Style.PHONE to IconStyle.INK, Style.TONAL to IconStyle.GLASS), graph.store.state.value.iconStyles)
        style(IconStyle.GLASS).assertIsSelected()
    }

    // Under None the styles no longer look alike (owner, 2026-11-29): no note, the options drawn as the home draws them.
    @Test fun noneHasNoStylesNote() { open(FlexSettings(style = Style.INK)); compose.onNodeWithTag("noneStylesNote").assertDoesNotExist() }

    // The sample (owner, 2026-11-29: every camera looked alike): Flex UI's own icon, else the bottom row's first app,
    // else the first home app.
    @Test fun sampleIsFlexUiThenTheBottomRowThenHome() {
        val (phone, notes) = fakeEntries(listOf("Phone", "Notes"))
        val flex = AppEntry(AppKey.of("io.github.rejeb.flexui", "io.github.rejeb.flexui.settings.SettingsActivity", 0), "Flex UI", AppCategory.OTHER, 0, null)
        val own = "io.github.rejeb.flexui"
        assertEquals(flex, styleSample(HomeUiState(apps = listOf(phone, flex, notes), dock = listOf(phone), pages = listOf(listOf(notes))), own))
        assertEquals(phone, styleSample(HomeUiState(apps = listOf(phone, notes), dock = listOf(phone), pages = listOf(listOf(notes))), own))
        assertEquals(notes, styleSample(HomeUiState(pages = listOf(listOf(notes))), own))
        assertNull(styleSample(HomeUiState(), own))
    }

    // One picture for TalkBack: no app names read one by one (previewNamesTheIcons checks its words).
    @Test fun previewIsOnePictureForTalkBack() { open(); compose.onNodeWithText("Notes").assertDoesNotExist() }

    // The first home page's first eight apps, then the bottom row.
    @Test fun previewShowsTheFirstHomeAppsThenTheBottomRow() {
        val home = fakeEntries(12); val dock = fakeEntries(listOf("Phone", "Messages"))
        assertEquals(home.take(8) to dock, previewApps(HomeUiState(pages = listOf(home), dock = dock)))
        assertEquals(emptyList<Any>() to dock, previewApps(HomeUiState(dock = dock)))
    }

    // No Phone's shape (owner, 2026-11-28).
    @Test fun fourShapesInOrderWithNames() {
        open()
        assertEquals(4, IconShape.entries.size)
        IconShape.entries.zip(listOf("Circle", "Squircle", "Square", "None")).forEach { (s, name) -> shape(s).assert(hasText(name)) }
        compose.onNodeWithText("Phone's").assertDoesNotExist()
        val xs = IconShape.entries.map { shape(it).fetchSemanticsNode().positionInRoot.x }
        assertEquals(xs.sorted(), xs)
    }

    // One shape at a time: radio buttons in one group for TalkBack, each read with its name.
    @Test fun shapesAreOneChoiceWithNames() {
        open()
        IconShape.entries.forEach { shape(it).assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)) }
        shape(IconShape.CIRCLE).onParent().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup))
    }

    @Test fun phoneStartsOnCircle() { open(FlexSettings()); shape(IconShape.CIRCLE).assertIsSelected() }
    @Test fun glassStartsOnCircle() { open(FlexSettings(style = Style.GLASS)); shape(IconShape.CIRCLE).assertIsSelected() }
    @Test fun inkStartsOnNone() { open(FlexSettings(style = Style.INK)); shape(IconShape.NONE).assertIsSelected() }
    @Test fun tonalStartsOnSquircle() { open(FlexSettings(style = Style.TONAL)); shape(IconShape.SQUIRCLE).assertIsSelected() }

    @Test fun theThemesOwnIsPicked() { open(); shape(IconShape.NONE).assertIsSelected(); shape(IconShape.CIRCLE).assertIsNotSelected() }

    @Test fun pickingAShapeSavesForThisThemeOnly() {
        val graph = open(FlexSettings(style = Style.BOARD, iconShapes = mapOf(Style.PHONE to IconShape.SQUARE)))
        shape(IconShape.CIRCLE).performScrollTo().performClick()
        assertEquals(mapOf(Style.PHONE to IconShape.SQUARE, Style.BOARD to IconShape.CIRCLE), graph.store.state.value.iconShapes)
        shape(IconShape.CIRCLE).assertIsSelected()
    }

    @Test fun noteSaysEachThemeKeepsItsPicks() {
        open(); compose.onNodeWithTag("iconsNote").performScrollTo().assertTextEquals("Each theme starts on its own shape and style, and keeps the ones you pick for it.")
    }
}

@Config(qualifiers = "sw840dp-w840dp-h1200dp")
class IconsSettingsTabletTest : IconsSettingsTest()
