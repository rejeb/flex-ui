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

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.rejeb.flexui.apps.addApp
import io.github.rejeb.flexui.apps.serial
import io.github.rejeb.flexui.core.apps.AppCategory
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.core.home.Layers
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.BadgeStyle
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.home.AppCell
import io.github.rejeb.flexui.home.HomeRoute
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.home.HomeViewModel
import io.github.rejeb.flexui.theme.FlexTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
open class BadgeTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val main = MainDispatcherRule()
    private val chat get() = AppKey.of("com.chat", "com.chat.Main", serial(0))

    // ---- one icon, drawn from a state ----
    private var cell by mutableStateOf<HomeUiState?>(null)
    private fun icon(style: BadgeStyle, count: Int, previewText: String? = null, look: Style = Style.PHONE) {
        val state = HomeUiState(
            settings = FlexSettings(badge = style, style = look),
            tokens = Styles.tokens(look, false),
            badges = if (count > 0) mapOf(chat to count) else emptyMap(),
            previews = previewText?.let { mapOf(chat to it) }.orEmpty(),
        )
        if (cell == null) compose.setContent { cell?.let { s -> FlexTheme(s.tokens) { AppCell(AppEntry(chat, "Messages", AppCategory.SOCIAL, 0, null), s, {}, {}) } } }
        cell = state; compose.waitForIdle()
    }
    private fun badge(style: BadgeStyle) = compose.onNodeWithTag("badge-$style", useUnmergedTree = true)

    @Test fun eachStyleDrawsItsMarkOnlyWithNotifications() = BadgeStyle.entries.forEach { s ->
        icon(s, count = 0); badge(s).assertDoesNotExist(); icon(s, count = 2); badge(s).assertExists()
    }
    @Test fun eachStyleDrawsInEveryLook() = Style.entries.forEach { look -> BadgeStyle.entries.forEach { s -> icon(s, 3, look = look); badge(s).assertExists() } }
    @Test fun countShowsTheNumber() { icon(BadgeStyle.COUNT, count = 7); compose.onNodeWithText("7", useUnmergedTree = true).assertIsDisplayed() }
    @Test fun countCapsAt99() { icon(BadgeStyle.COUNT, count = 120); compose.onNodeWithText("99+", useUnmergedTree = true).assertIsDisplayed() }
    @Test fun previewReplacesLabel() {
        icon(BadgeStyle.PREVIEW, count = 1, previewText = "Lunch at 1?")
        compose.onNodeWithText("Lunch at 1?").assertIsDisplayed(); compose.onNodeWithText("Messages").assertDoesNotExist()
    }
    @Test fun previewOnlyInThePreviewStyle() { icon(BadgeStyle.DOT, count = 1, previewText = "Lunch at 1?"); compose.onNodeWithText("Messages").assertIsDisplayed() }
    @Test fun talkBackHearsTheNameAndTheCount() {
        icon(BadgeStyle.DOT, count = 2); compose.onNodeWithText("Messages").assert(hasStateDescription("2 notifications"))
        icon(BadgeStyle.PREVIEW, count = 1, previewText = "Lunch at 1?")
        compose.onNodeWithContentDescription("Messages, Lunch at 1?").assert(hasStateDescription("1 notification"))
    }

    // ---- the home screen, fed by the notification repository ----
    private lateinit var graph: FakeAppGraph
    private lateinit var vm: HomeViewModel
    private val listener = newListener()
    private fun home(settings: FlexSettings = FlexSettings(), vararg notes: Pair<String, android.app.Notification>) {
        addApp("com.chat", "Messages")
        graph = FakeAppGraph(settings = settings)
        graph.catalog.value = listOf(AppEntry(chat, "Messages", AppCategory.SOCIAL, 0, null))
        notes.forEachIndexed { i, (pkg, n) -> listener.shadow.addActiveNotification(pkg, i + 1, n) }
        setNotificationAccess(true); graph.notifications.attach(listener)
        vm = HomeViewModel(graph, io = Dispatchers.Unconfined); compose.setContent { HomeRoute(vm) }
    }
    private fun popupWith(vararg notes: Pair<String, android.app.Notification>) { home(FlexSettings(), *notes); compose.runOnIdle { vm.openPopup(chat) } }

    @Test fun homeIconsCountTheirAppsNotifications() {
        home(FlexSettings(badge = BadgeStyle.COUNT), "com.chat" to note("Ana", "Hi"), "com.chat" to note("Bob", "Yo"), "com.mail" to note("Cy", "Mail"))
        compose.onNodeWithText("2", useUnmergedTree = true).assertIsDisplayed(); assertEquals(mapOf(chat to 2), vm.state.value.badges)
    }
    @Test fun badgesFollowNewNotifications() {
        home(FlexSettings()); badge(BadgeStyle.DOT).assertDoesNotExist()
        listener.post("com.chat", 9, note("Ana", "Hi"), graph.notifications); compose.waitForIdle(); badge(BadgeStyle.DOT).assertExists()
    }
    @Test fun popupListsTheAppsNotifications() {
        popupWith("com.chat" to note("Ana", "Hi"), "com.mail" to note("Cy", "Mail"))
        compose.onNodeWithText("Ana").assertIsDisplayed(); compose.onNodeWithText("Cy").assertDoesNotExist()
    }
    @Test fun popupSaysWhenThereAreNone() { popupWith("com.mail" to note("Cy", "Mail")); compose.onNodeWithText("No notifications").assertIsDisplayed() }
    // Without notification access the popup says nothing about notifications (the settings card explains why).
    @Test fun popupWithoutAccessHasNoNotificationLine() {
        addApp("com.chat", "Messages"); graph = FakeAppGraph(); graph.catalog.value = listOf(AppEntry(chat, "Messages", AppCategory.SOCIAL, 0, null))
        vm = HomeViewModel(graph, io = Dispatchers.Unconfined); compose.setContent { HomeRoute(vm) }; compose.runOnIdle { vm.openPopup(chat) }
        compose.onNodeWithTag("appPopup").assertIsDisplayed(); compose.onNodeWithText("No notifications").assertDoesNotExist()
    }

    @Test fun tappingOneInThePopupOpensIt() {
        popupWith("com.chat" to note("Ana", "Hi", opens = "flex.test.OPEN")); compose.onNodeWithText("Ana").performClick()
        assertEquals("flex.test.OPEN", shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity.action)
        assertEquals(Layers(), vm.state.value.layers)
    }
    @Test fun dismissingOneInThePopupClearsIt() {
        popupWith("com.chat" to note("Ana", "Hi")); compose.onNodeWithContentDescription("Dismiss").performClick()
        compose.onNodeWithText("Ana").assertDoesNotExist(); assertEquals(0, listener.activeNotifications.size)
    }
}

@Config(qualifiers = "sw840dp-w840dp-h1200dp")
class BadgeTabletTest : BadgeTest()

@Config(qualifiers = "sw840dp-w1200dp-h840dp-land")
class BadgeTabletLandscapeTest : BadgeTest()
