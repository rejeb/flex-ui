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

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Build
import android.telephony.TelephonyManager

/** Whether the radios Android keeps are on. Flex UI only reads them: switching them is Android's (see [QuickToggle.opensAndroid]). */
class Radios(context: Context) {
    private val app = context.applicationContext

    /** No permission: Android keeps it in its global settings. */
    fun airplane(): Boolean = Settings.Global.getInt(app.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1

    /** Needs ACCESS_WIFI_STATE (install-time). */
    fun wifi(): Boolean = app.getSystemService(WifiManager::class.java)?.isWifiEnabled == true

    /** Android 12+ asks no permission for it; Android 10–11 the install-time BLUETOOTH one (declared up to API 30). */
    fun bluetooth(): Boolean = try {
        app.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
    } catch (_: SecurityException) {
        false
    }

    /** No permission; a phone without NFC has no adapter. */
    fun nfc(): Boolean = runCatching { NfcAdapter.getDefaultAdapter(app)?.isEnabled == true }.getOrDefault(false)

    /** A SIM's mobile data: Android 13+ says so with FEATURE_TELEPHONY_DATA, older versions with FEATURE_TELEPHONY. */
    val hasMobileData: Boolean
        get() = app.packageManager.hasSystemFeature(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) PackageManager.FEATURE_TELEPHONY_DATA else PackageManager.FEATURE_TELEPHONY,
        )

    /**
     * Mobile data switched on, whatever the connection: on Wi-Fi with it off, off (owner, 2026-12-06). Android accepts
     * ACCESS_NETWORK_STATE (install-time) for it; a refusal or a phone without mobile data reads as off.
     */
    fun mobileData(): Boolean {
        if (!hasMobileData) return false
        return try {
            app.getSystemService(TelephonyManager::class.java)?.isDataEnabled == true
        } catch (_: SecurityException) {
            false
        } catch (_: UnsupportedOperationException) {
            false
        }
    }
}
