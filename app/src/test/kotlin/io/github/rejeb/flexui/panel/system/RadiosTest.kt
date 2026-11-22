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

import android.net.wifi.WifiManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RadiosTest {
    @Suppress("DEPRECATION")
    @Test fun wifi() {
        app.getSystemService(WifiManager::class.java).isWifiEnabled = true; assertTrue(Radios(app).wifi())
        app.getSystemService(WifiManager::class.java).isWifiEnabled = false; assertFalse(Radios(app).wifi())
    }
    @Test fun airplane() {
        Settings.Global.putInt(app.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 1); assertTrue(Radios(app).airplane())
        Settings.Global.putInt(app.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0); assertFalse(Radios(app).airplane())
    }
    @Test fun bluetooth() {
        setBluetooth(true); assertTrue(Radios(app).bluetooth())
        setBluetooth(false); assertFalse(Radios(app).bluetooth())
    }
    @Test fun nfc() {
        setNfc(true); setNfcOn(true); assertTrue(Radios(app).nfc())
        setNfcOn(false); assertFalse(Radios(app).nfc())
    }
    @Test fun noNfcIsOff() { setNfc(false); assertFalse(Radios(app).nfc()) }
    // Mobile data switched on, whatever the connection: on Wi-Fi with mobile data off it is off (owner, 2026-12-06).
    @Test fun mobileData() {
        setHasMobileData(true); setInternet(true)
        setMobileData(true); assertTrue(Radios(app).mobileData())
        setMobileData(false); assertFalse(Radios(app).mobileData())
    }
    @Test fun noMobileDataIsOff() { setHasMobileData(false); setMobileData(true); assertFalse(Radios(app).mobileData()) }
    @Test fun hasMobileDataFollowsThePhone() {
        setHasMobileData(true); assertTrue(Radios(app).hasMobileData)
        setHasMobileData(false); assertFalse(Radios(app).hasMobileData)
    }
}
