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

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.info.InfoGlyph
import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.info.InfoValue
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.FakeInfoSource
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** "Info line": which items follow the date, in which order, with a preview of the line on this phone. */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class InfoSettingsTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val main = MainDispatcherRule()
    private lateinit var graph: FakeAppGraph
    private fun saved() = graph.store.state.value

    private fun open(settings: FlexSettings = FlexSettings(), info: FakeInfoSource = FakeInfoSource()) {
        graph = compose.settings(SettingsScreen.INFO, settings, info = info)
        compose.waitForIdle()
    }

    private fun row(item: InfoItem) = compose.onNodeWithTag("infoSettingsList").performScrollToNode(hasTestTag("infoRow-$item"))
    private fun toggle(item: InfoItem) { row(item); compose.onNodeWithTag("infoSwitch-$item", useUnmergedTree = true).performClick(); compose.waitForIdle() }

    // The title says it all (owner): no "The line under the clock" note under it.
    @Test fun screenIsCalledInfoLineWithNoNote() {
        open()
        compose.onNodeWithText("Info line").assertExists()
        compose.onNodeWithText("The line under the clock").assertDoesNotExist()
    }

    @Test fun switchingOnAppendsInOrder() {
        open(); toggle(InfoItem.WEEK)
        assertEquals(listOf(InfoItem.BATTERY, InfoItem.ALARM, InfoItem.WEEK), saved().info)
    }

    @Test fun switchingOffRemoves() { open(); toggle(InfoItem.BATTERY); assertEquals(listOf(InfoItem.ALARM), saved().info) }

    @Test fun moveUpReorders() {
        open(); row(InfoItem.ALARM)
        compose.onNodeWithContentDescription("Move Next alarm up").performClick()
        assertEquals(listOf(InfoItem.ALARM, InfoItem.BATTERY), saved().info)
    }

    @Test fun previewShowsChosenValues() {
        open(info = FakeInfoSource(listOf(InfoValue(InfoItem.BATTERY, "84%", InfoGlyph.BATTERY))))
        compose.onNodeWithTag("infoPreview").assertExists()
        compose.onNode(hasTestTag("infoText") and hasText("84%"), useUnmergedTree = true).assertExists()
    }

    // On a small phone a long list doesn't fit: the rows that won't show say so.
    @Config(qualifiers = "w320dp-h640dp")
    @Test fun misfitRowsSayDoesntFit() {
        val many = listOf(InfoItem.WEEK, InfoItem.STORAGE, InfoItem.ALARM, InfoItem.CONNECTION, InfoItem.BATTERY)
        val values = many.map { InfoValue(it, "a fairly long value ${it.ordinal}") }
        open(FlexSettings(info = many), FakeInfoSource(values))
        compose.onNodeWithTag("infoSettingsList").performScrollToNode(hasText("Doesn't fit on this screen"))
        assertTrue(compose.onAllNodesWithText("Doesn't fit on this screen").fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun missingAccessShowsAllow() {
        open(FlexSettings(info = listOf(InfoItem.EVENT)), FakeInfoSource(missing = setOf(InfoItem.EVENT)))
        row(InfoItem.EVENT); compose.onNodeWithTag("infoAllow-EVENT").assertExists()
    }

    @Test fun countdownFieldsAppearWhenOnAndSave() {
        open(FlexSettings(info = listOf(InfoItem.COUNTDOWN)))
        compose.onNodeWithTag("infoSettingsList").performScrollToNode(hasTestTag("countdownLabel"))
        compose.onNodeWithTag("countdownLabel").performTextInput("Holiday")
        compose.waitForIdle()
        assertEquals("Holiday", saved().infoCountdownLabel)
        compose.onNodeWithTag("infoSettingsList").performScrollToNode(hasTestTag("countdownDate"))
        compose.onNodeWithTag("countdownDate").performClick()
        compose.onNodeWithText("OK").performClick()
        compose.waitForIdle()
        assertEquals(LocalDate.now().toString(), saved().infoCountdownDate)
    }

    @Test fun zoneFieldsAppearWhenOn() {
        open(FlexSettings(info = listOf(InfoItem.ZONE)))
        compose.onNodeWithTag("infoSettingsList").performScrollToNode(hasTestTag("zoneLabel"))
        compose.onNodeWithTag("zonePick").assertExists()
        compose.onNodeWithTag("zoneLabel").performTextInput("NYC")
        compose.waitForIdle()
        assertEquals("NYC", saved().infoZoneLabel)
    }

    @Test fun zonePickerSavesTheZone() {
        open(FlexSettings(info = listOf(InfoItem.ZONE)))
        compose.onNodeWithTag("infoSettingsList").performScrollToNode(hasTestTag("zonePick"))
        compose.onNodeWithTag("zonePick").performClick()
        compose.onNodeWithTag("zoneSearch").performTextInput("New_York")
        compose.onNodeWithText("America/New_York").performClick()
        compose.waitForIdle()
        assertEquals("America/New_York", saved().infoZone)
    }
}
