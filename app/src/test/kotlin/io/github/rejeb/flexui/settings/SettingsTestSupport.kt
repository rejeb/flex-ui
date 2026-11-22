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

import io.github.rejeb.flexui.core.apps.BottomRowApp
import kotlinx.coroutines.Dispatchers
import io.github.rejeb.flexui.FlexApplication
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.home.openedFrom
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.fakeKey
import io.github.rejeb.flexui.home.HomeViewModel
import io.github.rejeb.flexui.home.toWindowDp
import io.github.rejeb.flexui.notify.setNotificationAccess
import io.github.rejeb.flexui.theme.FlexTheme
import org.robolectric.RuntimeEnvironment
import io.github.rejeb.flexui.fakes.FakeInfoSource

/** Keys 0–4: Maps, Clock, Phone, Camera, Notes. Phone and Clock are in the bottom row; the home page is Camera, Maps, Notes. */
val SETTINGS_APPS = listOf("Maps", "Clock", "Phone", "Camera", "Notes")

/**
 * Shows [screen] of the settings on a graph of [SETTINGS_APPS]; read what was saved from the graph's store. With
 * [granted], Flex UI has notification access; with [stopped] too, its listener never reconnected. */
fun ComposeContentTestRule.settings(
    screen: SettingsScreen,
    settings: FlexSettings = FlexSettings(),
    granted: Boolean = false,
    stopped: Boolean = false,
    info: FakeInfoSource = FakeInfoSource(),
    onClose: (() -> Unit)? = null,
): FakeAppGraph {
    val graph = FakeAppGraph(labels = SETTINGS_APPS, settings = settings, info = info, defaults = mapOf(BottomRowApp.PHONE to fakeKey(2), BottomRowApp.MESSAGES to fakeKey(1)))
    // Screens that reach the phone through the app graph (wallpaper, the line under the time) get this one.
    (RuntimeEnvironment.getApplication() as FlexApplication).graph = graph
    setNotificationAccess(granted)
    graph.notifications.check()
    if (stopped) graph.notifyScheduler.advanceUntilIdle()
    val vm = HomeViewModel(graph, RuntimeEnvironment.getApplication().resources.configuration.toWindowDp(), io = Dispatchers.Unconfined)
    setContent {
        // Like the app's layers: opening pushes a screen, Back pops one; a screen opened from another starts above it.
        var stack by remember { mutableStateOf(if (screen == SettingsScreen.MAIN) emptyList() else listOf(screen.openedFrom, screen) - SettingsScreen.MAIN) }
        val state by vm.state.collectAsState()
        FlexTheme(state.tokens) {
            SettingsHost(stack.lastOrNull() ?: SettingsScreen.MAIN, state, vm::updateSettings, { stack = stack + it }, onBack = { stack = stack.dropLast(1) }, onClose = onClose)
        }
    }
    return graph
}
