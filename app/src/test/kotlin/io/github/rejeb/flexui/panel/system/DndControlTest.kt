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

import android.app.NotificationManager
import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DndControlTest {
    @Test fun withoutAccessAsksAndroid() {
        setDndAccess(false); val d = SystemDndControl(app); assertFalse(d.granted())
        assertEquals(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, d.requestIntent().action)
    }
    @Test fun withAccessSwitchesPriorityOnly() {
        setDndAccess(true); val d = SystemDndControl(app); assertFalse(d.on())
        d.set(true); assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, notificationManager.currentInterruptionFilter); assertTrue(d.on())
        d.set(false); assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, notificationManager.currentInterruptionFilter); assertFalse(d.on())
    }
    @Test fun withoutAccessNothingChanges() { setDndAccess(false); SystemDndControl(app).set(true); assertFalse(SystemDndControl(app).on()) }
}
