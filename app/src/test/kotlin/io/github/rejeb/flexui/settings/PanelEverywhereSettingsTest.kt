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

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.FakePanelAccess
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Panel settings' "Open from any app": off by default, Flex UI's disclosure before Android's accessibility screen. */
@RunWith(RobolectricTestRunner::class)
class PanelEverywhereSettingsTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val main = MainDispatcherRule()
    private val access = FakePanelAccess()
    private var settings by mutableStateOf(FlexSettings())
    private val lifecycle = object : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry
    }

    private fun panel() {
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycle) {
                FlexTheme(Styles.tokens(Style.PHONE, false)) {
                    PanelSettings(HomeUiState(settings = settings), { t -> settings = t(settings) }, access = access)
                }
            }
        }
        compose.waitForIdle()
    }

    private fun row() = compose.onNodeWithTag("panelEverywhere").performScrollTo()

    @Test fun rowShowsOff() { panel(); compose.onNodeWithText("Open from any app").assertExists(); compose.onNodeWithText("Off").assertExists() }

    @Test fun turningOnShowsDisclosureFirst() {
        panel(); row().performClick()
        compose.onNodeWithTag("panelEverywhereDisclosure").assertExists()
        assertEquals(0, access.opens)
        compose.onNodeWithText("Continue").performClick()
        assertEquals(1, access.opens)
        compose.onNodeWithTag("panelEverywhereDisclosure").assertDoesNotExist()
    }

    @Test fun cancelOpensNothing() {
        panel(); row().performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(0, access.opens); compose.onNodeWithTag("panelEverywhereDisclosure").assertDoesNotExist()
    }

    // Apps can't switch their own accessibility service off: Android's screen opens straight away.
    @Test fun turningOffOpensAndroidDirectly() {
        access.on = true; panel()
        compose.onNodeWithText("On").assertExists()
        row().performClick()
        assertEquals(1, access.opens); compose.onNodeWithTag("panelEverywhereDisclosure").assertDoesNotExist()
    }

    // Back from Android's accessibility screen: the row shows what was chosen there.
    @Test fun rowRechecksOnResume() {
        panel(); access.on = true
        compose.runOnIdle { lifecycle.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE); lifecycle.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME) }
        compose.waitForIdle()
        compose.onNodeWithText("On").assertExists()
    }
}
