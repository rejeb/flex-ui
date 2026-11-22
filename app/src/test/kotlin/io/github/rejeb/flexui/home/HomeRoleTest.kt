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

import android.app.role.RoleManager
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.rejeb.flexui.settings.SettingsMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class HomeRoleTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = RuntimeEnvironment.getApplication()
    private val roles get() = shadowOf(context.getSystemService(RoleManager::class.java))

    @Test fun notDefaultUntilRoleHeld() {
        val role = HomeRole(context); assertFalse(role.isDefault())
        roles.addHeldRole(RoleManager.ROLE_HOME); assertTrue(role.isDefault())
    }

    @Test fun requestAsksForTheHomeRoleWhenAvailable() {
        roles.addAvailableRole(RoleManager.ROLE_HOME)
        assertEquals(REQUEST_ROLE, HomeRole(context).requestIntent().action)
    }

    // Some phones don't offer the role dialog: Android's own home-app screen works everywhere.
    @Test fun requestFallsBackToHomeSettings() {
        // Robolectric starts with no role available, like those phones.
        assertEquals(Settings.ACTION_HOME_SETTINGS, HomeRole(context).requestIntent().action)
        assertEquals(Settings.ACTION_HOME_SETTINGS, HomeRole(context).settingsIntent().action)
    }

    @Test fun settingsShowsSetAsHomeCardOnlyWhenNotDefault() {
        var isDefault by mutableStateOf(false)
        var taps = 0
        compose.setContent { SettingsMain(HomeUiState(), isDefault = isDefault, onSetAsHome = { taps++ }, onOpen = {}) }
        compose.onNodeWithText("Set Flex UI as your home app").performClick()
        assertEquals(1, taps)
        isDefault = true
        compose.onNodeWithText("Set Flex UI as your home app").assertDoesNotExist()
    }
}

// RoleManager.ACTION_REQUEST_ROLE is hidden from the public SDK.
private const val REQUEST_ROLE = "android.app.role.action.REQUEST_ROLE"
