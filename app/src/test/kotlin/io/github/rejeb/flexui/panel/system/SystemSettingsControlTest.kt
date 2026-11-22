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

@RunWith(RobolectricTestRunner::class)
class SystemSettingsControlTest {
    private fun control() = SystemSettings(app)

    @Test fun noAccessMeansRequestIntent() {
        setCanWrite(false); assertFalse(control().canWrite())
        control().requestIntent().run { assertEquals(Settings.ACTION_MANAGE_WRITE_SETTINGS, action); assertEquals("package:${app.packageName}", dataString) }
    }
    @Test fun accessGranted() { setCanWrite(true); assertTrue(control().canWrite()) }
    @Test fun autoRotateAndBrightnessWrite() {
        setCanWrite(true); control().setAutoRotate(true); assertEquals(1, Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION)); assertTrue(control().autoRotate())
        control().setBrightness(128); assertEquals(128, Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS)); assertEquals(128, control().brightness())
    }
    @Test fun autoBrightnessWrites() {
        setCanWrite(true); control().setAutoBrightness(true)
        assertEquals(Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC, Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE)); assertTrue(control().autoBrightness())
        control().setAutoBrightness(false); assertFalse(control().autoBrightness())
    }
    @Test fun brightnessStaysInRange() {
        setCanWrite(true); control().setBrightness(9999); assertEquals(control().maxBrightness, control().brightness()); control().setBrightness(-4); assertEquals(0, control().brightness())
    }
    @Test fun withoutAccessNothingIsWritten() {
        setCanWrite(false); Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0)
        control().setAutoRotate(true); assertEquals(0, Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION))
    }
}
