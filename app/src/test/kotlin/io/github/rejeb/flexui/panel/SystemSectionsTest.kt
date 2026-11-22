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

import android.Manifest
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.rejeb.flexui.FlexApplication
import io.github.rejeb.flexui.core.settings.PanelLayout
import io.github.rejeb.flexui.core.settings.PanelSection
import io.github.rejeb.flexui.core.settings.SectionSetting
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.notify.ListenerState
import io.github.rejeb.flexui.panel.system.FakeCalendar
import io.github.rejeb.flexui.panel.system.VolumeControl
import io.github.rejeb.flexui.panel.system.setCanWrite
import android.media.AudioManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import io.github.rejeb.flexui.panel.system.FakeMediaSource
import io.github.rejeb.flexui.panel.system.MediaNow
import io.github.rejeb.flexui.panel.system.NextEvent
import io.github.rejeb.flexui.panel.system.app
import io.github.rejeb.flexui.theme.FlexTheme
import io.github.rejeb.flexui.core.settings.AppKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
open class SystemSectionsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val fakeMedia = FakeMediaSource()
    private val calendar = FakeCalendar()
    private val launched = mutableListOf<AppKey>()
    private var backs = 0

    /** The panel with only [section] on. */
    private fun panel(
        section: PanelSection, state: HomeUiState = HomeUiState(listener = ListenerState.CONNECTED), layout: PanelLayout = PanelLayout.TILES,
        volume: VolumeControl? = null,
    ) {
        (app as FlexApplication).graph = FakeAppGraph(media = fakeMedia, calendar = calendar, volume = volume)
        val sections = listOf(SectionSetting(section, true)) + PanelSection.entries.filter { it != section }.map { SectionSetting(it, false) }
        val s = state.copy(settings = state.settings.copy(panelLayout = layout, panelSections = sections), tokens = Styles.tokens(Style.PHONE, false))
        compose.setContent { FlexTheme(s.tokens) { PanelHost(s, null, HomeActions(onLaunch = { launched += it }, onBack = { backs++ })) } }
        compose.waitForIdle()
    }
    private fun media(now: MediaNow?, listener: ListenerState = ListenerState.CONNECTED) { fakeMedia.now.value = now; panel(PanelSection.MEDIA, HomeUiState(listener = listener)) }
    private fun nextEvent(granted: Boolean, event: NextEvent? = null) { calendar.granted = granted; calendar.event = event; panel(PanelSection.NEXT_EVENT) }

    @Test fun mediaControlsCallTheSource() {
        media(MediaNow("Song", "Music", playing = true)); compose.onNodeWithText("Song").assertIsDisplayed(); compose.onNodeWithText("Music").assertIsDisplayed()
        compose.onNodeWithContentDescription("Pause").performClick(); assertEquals(1, fakeMedia.playPauseCalls)
        compose.onNodeWithContentDescription("Next").performClick(); assertEquals(1, fakeMedia.nextCalls)
        compose.onNodeWithContentDescription("Previous").performClick(); assertEquals(1, fakeMedia.previousCalls)
    }
    // Split's narrow column keeps every control (under the title).
    @Test fun narrowMediaKeepsEveryControl() {
        fakeMedia.now.value = MediaNow("Song", "Music", playing = true)
        panel(PanelSection.MEDIA, HomeUiState(listener = ListenerState.CONNECTED), layout = PanelLayout.SPLIT)
        listOf("Previous", "Pause", "Next").forEach { compose.onNodeWithContentDescription(it).assertIsDisplayed() }
    }
    @Test fun pausedMediaOffersPlay() { media(MediaNow("Song", "Music", playing = false)); compose.onNodeWithContentDescription("Play").assertExists() }
    @Test fun mediaFollowsTheSource() {
        media(MediaNow("Song", "Music", playing = true)); fakeMedia.now.value = MediaNow("Other song", "Music", playing = true); compose.waitForIdle()
        compose.onNodeWithText("Other song").assertIsDisplayed()
    }
    @Test fun nothingPlaying() { media(null); compose.onNodeWithText("Nothing playing").assertIsDisplayed() }
    @Test fun mediaNeedsNotificationAccess() { media(null, ListenerState.NO_ACCESS); compose.onNodeWithText("Media controls need notification access").assertIsDisplayed() }

    @Test fun calendarAsksForPermission() {
        nextEvent(granted = false); compose.onNodeWithText("Allow calendar").assertIsDisplayed().performClick()
        assertTrue(Manifest.permission.READ_CALENDAR in shadowOf(compose.activity).lastRequestedPermission.requestedPermissions)
    }
    /** The event loads off the main thread, which waitForIdle doesn't wait for. */
    private fun shown(text: String) = compose.waitUntil(5_000) { runCatching { compose.onNodeWithText(text).assertIsDisplayed() }.isSuccess }
    @Test fun calendarShowsTheNextEvent() {
        nextEvent(granted = true, NextEvent("Standup", System.currentTimeMillis() + 3_600_000, allDay = false)); shown("Standup")
    }
    @Test fun anAllDayEventSaysSo() { nextEvent(granted = true, NextEvent("Holiday", System.currentTimeMillis(), allDay = true)); shown("All day") }
    // Owner, 2026-12-06: brightness and volume, both on the main view.
    private fun sliders(canWrite: Boolean = true, volume: VolumeControl? = null) { setCanWrite(canWrite); panel(PanelSection.BRIGHTNESS, volume = volume) }
    private val music get() = app.getSystemService(AudioManager::class.java)
    @Test fun volumeSliderUnderBrightness() {
        sliders(); compose.onNodeWithTag("brightness").assertExists(); compose.onNodeWithTag("volume").assertExists()
        compose.onNodeWithContentDescription("Media volume").assertExists()
    }
    @Test fun volumeSliderWithoutWriteAccess() {
        sliders(canWrite = false); compose.onNodeWithTag("brightness").assertDoesNotExist()
        compose.onNodeWithText("Allow").assertExists(); compose.onNodeWithTag("volume").assertExists()
    }
    @Test fun movingVolumeSetsMediaVolume() {
        sliders(); compose.onNodeWithTag("volume").performSemanticsAction(SemanticsActions.SetProgress) { it(1f) }
        assertEquals(music.getStreamMaxVolume(AudioManager.STREAM_MUSIC), music.getStreamVolume(AudioManager.STREAM_MUSIC))
    }
    @Test fun noVolumeSliderWhenFixed() {
        sliders(volume = object : VolumeControl { override val fixed = true; override val max = 15; override fun level() = 7; override fun set(level: Int) = Unit })
        compose.onNodeWithTag("brightness").assertExists(); compose.onNodeWithTag("volume").assertDoesNotExist()
    }
    @Test fun sectionIsCalledBrightnessAndVolume() = assertEquals("Brightness and volume", app.getString(PanelSection.BRIGHTNESS.label))
    @Test fun calendarWithNothingSoon() { nextEvent(granted = true); shown("Nothing in the next 24 hours") }
}

@Config(qualifiers = "sw840dp-w840dp-h1200dp")
class SystemSectionsTabletTest : SystemSectionsTest()
