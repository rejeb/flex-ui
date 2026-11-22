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

import android.provider.Settings
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.rejeb.flexui.apps.context
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.settings.BadgeStyle
import io.github.rejeb.flexui.core.settings.CardStyle
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.settings.settings
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild

@RunWith(RobolectricTestRunner::class)
open class NotificationSettingsTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val main = MainDispatcherRule()
    private fun started() = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
    private fun click(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test fun accessCardOpensAndroidScreen() {
        compose.settings(SettingsScreen.NOTIFICATIONS, granted = false); click("Allow notification access")
        assertEquals(NotificationAccess.settingsIntent(context).action, started().action)
    }

    @Test fun grantedAccessShowsOnAndManages() {
        compose.settings(SettingsScreen.NOTIFICATIONS, granted = true)
        compose.onNodeWithText("Allow notification access").assertDoesNotExist(); click("Notification access")
        assertEquals(NotificationAccess.settingsIntent(context).action, started().action)
    }

    @Test fun stoppedListenerShowsTheBatteryCard() {
        ShadowBuild.setManufacturer("Xiaomi")
        compose.settings(SettingsScreen.NOTIFICATIONS, granted = true, stopped = true)
        compose.onNodeWithText("Your phone paused Flex UI's notifications").assertIsDisplayed()
        compose.onNodeWithText("On Xiaomi phones, also turn on Autostart for Flex UI.").assertIsDisplayed()
        click("Open battery settings"); assertEquals(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, started().action)
    }

    @Test fun noMakerHintForOtherPhones() {
        ShadowBuild.setManufacturer("Fairphone")
        compose.settings(SettingsScreen.NOTIFICATIONS, granted = true, stopped = true)
        compose.onNodeWithText("Your phone paused Flex UI's notifications").assertIsDisplayed()
        compose.onNodeWithText("Autostart", substring = true).assertDoesNotExist()
    }

    @Test fun sixBadgeStylesAreSaved() {
        val g = compose.settings(SettingsScreen.NOTIFICATIONS)
        listOf("Dot", "Count", "Ring", "Glow", "Underline", "Preview").zip(BadgeStyle.entries).forEach { (name, style) ->
            click(name); compose.waitForIdle(); assertEquals(style, g.store.state.value.badge)
        }
    }

    @Test fun fiveCardStylesAreSaved() {
        val g = compose.settings(SettingsScreen.NOTIFICATIONS)
        listOf("Compact", "Bubbles", "By app", "Minimal", "Stacks").zip(CardStyle.entries).reversed().forEach { (name, style) ->
            click(name); compose.waitForIdle(); assertEquals(style, g.store.state.value.cards)
        }
    }

    private fun preview(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true)
    private fun assertEveryPreview() {
        BadgeStyle.entries.forEach { preview("preview-badge-$it").assertExists() }
        CardStyle.entries.forEach { preview("preview-cards-$it").assertExists() }
    }

    @Test fun everyOptionHasItsPreview() {
        compose.settings(SettingsScreen.NOTIFICATIONS); assertEveryPreview()
    }

    @Test fun everyOptionHasItsPreviewInBigBoard() {
        compose.settings(SettingsScreen.NOTIFICATIONS, FlexSettings(style = Style.BOARD)); assertEveryPreview()
    }

    @Test fun previewsAreSilent() {
        compose.settings(SettingsScreen.NOTIFICATIONS)
        // The Count preview draws "3": TalkBack must still hear only the option's name and note.
        val row = compose.onNode(hasText("Count") and isSelectable()).fetchSemanticsNode()
        assertEquals(listOf("Count", "How many are waiting."), row.config[SemanticsProperties.Text].map { it.text })
    }

    @Test fun tappingThePreviewPicksTheOption() {
        val g = compose.settings(SettingsScreen.NOTIFICATIONS)
        preview("preview-cards-STACKS").performScrollTo().performClick(); compose.waitForIdle()
        assertEquals(CardStyle.STACKS, g.store.state.value.cards)
    }

    @Test fun mainListShowsTheAccessStatus() {
        compose.settings(SettingsScreen.MAIN, granted = false)
        compose.onNodeWithText("Needs notification access").performScrollTo().assertIsDisplayed()
    }
}

@Config(qualifiers = "sw840dp-w840dp-h1200dp")
class NotificationSettingsTabletTest : NotificationSettingsTest()

@Config(qualifiers = "sw840dp-w1200dp-h840dp-land")
class NotificationSettingsTabletLandscapeTest : NotificationSettingsTest()
