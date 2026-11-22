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

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.rejeb.flexui.apps.LauncherAppsLauncher
import io.github.rejeb.flexui.apps.addApp
import io.github.rejeb.flexui.apps.addDynamicShortcut
import io.github.rejeb.flexui.apps.context
import io.github.rejeb.flexui.apps.serial
import io.github.rejeb.flexui.apps.setHostPermission
import io.github.rejeb.flexui.core.apps.AppCategory
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.Layers
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.fakes.fakeEntries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The popup against Android's real LauncherApps (Robolectric's): shortcuts, host permission, uninstall. */
@RunWith(RobolectricTestRunner::class)
open class AppPopupTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val main = MainDispatcherRule()
    private lateinit var graph: FakeAppGraph
    private lateinit var vm: HomeViewModel
    private val maps get() = AppKey.of("com.maps", "com.maps.Main", serial(0))
    private var shown = false

    @Before fun install() {
        addApp("com.maps", "Maps")
        graph = FakeAppGraph(launcher = LauncherAppsLauncher(context))
        graph.catalog.value = listOf(AppEntry(maps, "Maps", AppCategory.OTHER, 0, null)) + fakeEntries(2)
        vm = HomeViewModel(graph, io = Dispatchers.Unconfined)
    }

    private fun popup(pkg: String) {
        assertEquals("com.maps", pkg)
        if (!shown) { compose.setContent { HomeRoute(vm) }; shown = true }
        compose.runOnIdle { vm.onHomePressed(); vm.openPopup(maps) }
        compose.onNodeWithTag("appPopup").assertIsDisplayed()
    }

    @Test fun shortcutsOnlyAsDefaultHome() {
        addDynamicShortcut("com.maps", "Navigate home"); setHostPermission(false); popup("com.maps")
        compose.onNodeWithText("Navigate home").assertDoesNotExist()
        setHostPermission(true); popup("com.maps"); compose.onNodeWithText("Navigate home").assertIsDisplayed()
    }

    @Test fun uninstallAsksAndroid() {
        popup("com.maps"); compose.onNodeWithText("Uninstall").performClick()
        val i = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(Intent.ACTION_DELETE, i.action); assertEquals("package:com.maps", i.dataString)
        assertEquals(Layers(), vm.state.value.layers)
    }

    // The bottom row is fixed: nothing to add to it or take out of it.
    @Test fun noBottomRowChoices() {
        popup("com.maps")
        compose.onNodeWithText("Add to bottom row").assertDoesNotExist(); compose.onNodeWithText("Remove from bottom row").assertDoesNotExist()
    }

    @Test fun popupOpensOverSearchAndBackReturnsToIt() {
        if (!shown) { compose.setContent { HomeRoute(vm) }; shown = true }
        compose.runOnIdle { vm.push(Layer.Search); vm.openPopup(maps) }
        assertEquals(Layers(listOf(Layer.Search, Layer.Popup(maps))), vm.state.value.layers)
        compose.waitForIdle() // Back reaches the screen once it shows the popup
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        assertEquals(Layers(listOf(Layer.Search)), vm.state.value.layers)
    }
}

@Config(qualifiers = "sw840dp-w840dp-h1200dp")
class AppPopupTabletTest : AppPopupTest()
