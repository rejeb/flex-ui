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

import io.github.rejeb.flexui.appGraph

import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.os.PowerManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect

/**
 * Calls [onChange] each time Android says a toggle's state may have moved (switched in Android's sheet, by a volume
 * key, a network coming or going…), only while the panel shows. The caller reads the state again from Android.
 */
@Composable
internal fun WatchToggles(onChange: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val autoSync = LocalContext.current.appGraph.autoSync
    val latest by rememberUpdatedState(onChange)
    LifecycleStartEffect(context) {
        val main = Handler(Looper.getMainLooper())
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { latest() }
        }
        val filter = IntentFilter().apply {
            listOf(
                WifiManager.WIFI_STATE_CHANGED_ACTION, BluetoothAdapter.ACTION_STATE_CHANGED, NfcAdapter.ACTION_ADAPTER_STATE_CHANGED,
                AudioManager.RINGER_MODE_CHANGED_ACTION, NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED,
                Intent.ACTION_AIRPLANE_MODE_CHANGED, PowerManager.ACTION_POWER_SAVE_MODE_CHANGED, LocationManager.MODE_CHANGED_ACTION,
                ConnectivityManager.ACTION_RESTRICT_BACKGROUND_CHANGED, Intent.ACTION_CONFIGURATION_CHANGED,
                Intent.ACTION_MANAGED_PROFILE_AVAILABLE, Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE,
            ).forEach(::addAction)
        }
        // Only Android itself sends these (protected broadcasts), so the receiver can be open to them, as the clock's is.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val network = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(n: Network) { latest() }
            override fun onLost(n: Network) { latest() }
            override fun onCapabilitiesChanged(n: Network, caps: NetworkCapabilities) { latest() }
        }
        // On the main thread, like the receiver: the caller sets Compose state.
        cm?.registerDefaultNetworkCallback(network, main)
        // Auto-sync switched in Android: its listener runs on a binder thread.
        val sync = autoSync.watch { main.post { latest() } }
        onStopOrDispose {
            context.unregisterReceiver(receiver)
            cm?.unregisterNetworkCallback(network)
            sync.close()
        }
    }
}
