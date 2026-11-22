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

package io.github.rejeb.flexui.panel.system

import android.location.LocationManager
import android.net.ConnectivityManager
import android.os.PowerManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class PhoneModesTest {
    private val app = RuntimeEnvironment.getApplication()
    private val modes get() = PhoneModes(app)

    @Test fun batterySaver() {
        shadowOf(app.getSystemService(PowerManager::class.java)).setIsPowerSaveMode(true); assertTrue(modes.batterySaver())
        shadowOf(app.getSystemService(PowerManager::class.java)).setIsPowerSaveMode(false); assertFalse(modes.batterySaver())
    }
    @Test fun location() {
        shadowOf(app.getSystemService(LocationManager::class.java)).setLocationEnabled(true); assertTrue(modes.location())
        shadowOf(app.getSystemService(LocationManager::class.java)).setLocationEnabled(false); assertFalse(modes.location())
    }
    @Test fun darkTheme() {
        RuntimeEnvironment.setQualifiers("+night"); assertTrue(modes.darkTheme())
        RuntimeEnvironment.setQualifiers("+notnight"); assertFalse(modes.darkTheme())
    }
    // Data saver on: Android restricts background data (for Flex UI too, unless the user let it through).
    @Test fun dataSaver() {
        val cm = shadowOf(app.getSystemService(ConnectivityManager::class.java))
        cm.setRestrictBackgroundStatus(ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED); assertTrue(modes.dataSaver())
        cm.setRestrictBackgroundStatus(ConnectivityManager.RESTRICT_BACKGROUND_STATUS_WHITELISTED); assertTrue(modes.dataSaver())
        cm.setRestrictBackgroundStatus(ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED); assertFalse(modes.dataSaver())
    }
}
