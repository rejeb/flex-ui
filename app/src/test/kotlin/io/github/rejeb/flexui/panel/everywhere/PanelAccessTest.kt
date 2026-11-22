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

package io.github.rejeb.flexui.panel.everywhere

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.pm.PackageManager
import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class PanelAccessTest {
    private val app = RuntimeEnvironment.getApplication()
    private val component = ComponentName(app, PanelAccessibilityService::class.java)

    @Test fun offByDefault() = assertFalse(AndroidPanelAccess(app).isOn())

    @Test fun isOnReadsEnabledServices() {
        Settings.Secure.putString(app.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, "other/.Svc:" + component.flattenToString())
        assertTrue(AndroidPanelAccess(app).isOn())
    }

    @Test fun openShowsAndroidsAccessibilityScreen() {
        assertTrue(AndroidPanelAccess(app).open())
        assertEquals(Settings.ACTION_ACCESSIBILITY_SETTINGS, shadowOf(app).nextStartedActivity.action)
    }

    @Test fun openFallsBackFalse() {
        shadowOf(app).checkActivities(true)
        assertFalse(AndroidPanelAccess(app).open())
    }

    @Test fun manifestDeclaresService() {
        val info = app.packageManager.getServiceInfo(component, PackageManager.GET_META_DATA)
        assertEquals("android.permission.BIND_ACCESSIBILITY_SERVICE", info.permission)
        assertNotNull(info.metaData?.get(AccessibilityService.SERVICE_META_DATA))
    }
}
