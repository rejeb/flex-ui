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

import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Stay awake: the screen timeout at 30 minutes (Pixel's longest), the previous one put back on the second tap. */
@RunWith(RobolectricTestRunner::class)
class StayAwakeTest {
    private val awake = StayAwake(app)
    private var timeout: Int
        get() = Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT)
        set(v) { Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, v) }

    @Test fun onSetsThirtyMinutes() { timeout = 60_000; awake.set(true); assertEquals(1_800_000, timeout); assertTrue(awake.on()) }
    @Test fun offPutsThePreviousBack() { timeout = 120_000; awake.set(true); awake.set(false); assertEquals(120_000, timeout); assertFalse(awake.on()) }
    // The user changed the timeout in Android meanwhile: the tile reads off, and off leaves their choice alone.
    @Test fun userChangeForgetsTheRecord() {
        timeout = 60_000; awake.set(true); timeout = 300_000
        assertFalse(awake.on()); awake.set(false); assertEquals(300_000, timeout)
    }
    @Test fun offWithoutRecordUsesOneMinute() { timeout = 1_800_000; awake.set(false); assertEquals(60_000, timeout) }
    // Thirty minutes chosen in Android, not by Flex UI: off.
    @Test fun thirtyMinutesOfTheUsersOwnIsOff() { timeout = 1_800_000; assertFalse(awake.on()) }
}
