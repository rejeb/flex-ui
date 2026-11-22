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

import android.app.AppOpsManager
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.nfc.NfcAdapter
import android.telephony.TelephonyManager
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Process
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowCameraCharacteristics
import org.robolectric.shadows.ShadowNetworkCapabilities

internal val app get() = RuntimeEnvironment.getApplication()
internal val cr get() = app.contentResolver
internal val cameraManager: CameraManager get() = app.getSystemService(CameraManager::class.java)
internal val notificationManager: NotificationManager get() = app.getSystemService(NotificationManager::class.java)

/** A camera with (or without) a flash, facing back unless [facing] says otherwise. */
internal fun addCamera(id: String, facing: Int = CameraCharacteristics.LENS_FACING_BACK, flash: Boolean = true) {
    val c = ShadowCameraCharacteristics.newCameraCharacteristics()
    Shadow.extract<ShadowCameraCharacteristics>(c).apply { set(CameraCharacteristics.LENS_FACING, facing); set(CameraCharacteristics.FLASH_INFO_AVAILABLE, flash) }
    shadowOf(cameraManager).addCamera(id, c)
}
internal fun addBackCamera(id: String) = addCamera(id)

/** "Modify system settings" granted or not (Android keeps it as an app op). */
internal fun setCanWrite(on: Boolean) = shadowOf(app.getSystemService(AppOpsManager::class.java))
    .setMode(AppOpsManager.OPSTR_WRITE_SETTINGS, Process.myUid(), app.packageName, if (on) AppOpsManager.MODE_ALLOWED else AppOpsManager.MODE_ERRORED)

internal fun setDndAccess(on: Boolean) = shadowOf(notificationManager).setNotificationPolicyAccessGranted(on)

internal fun setNfc(on: Boolean) = shadowOf(app.packageManager).setSystemFeature(PackageManager.FEATURE_NFC, on)

/** NFC switched on or off (the phone must have NFC: [setNfc]). */
internal fun setNfcOn(on: Boolean) = shadowOf(NfcAdapter.getDefaultAdapter(app)).setEnabled(on)

internal fun setBluetooth(on: Boolean) { shadowOf(app.getSystemService(BluetoothManager::class.java).adapter).setEnabled(on) }

/** A phone with a SIM's mobile data (or a tablet without), and that mobile data switched on or off. */
internal fun setHasMobileData(has: Boolean) = shadowOf(app.packageManager).setSystemFeature(PackageManager.FEATURE_TELEPHONY_DATA, has)
internal fun setMobileData(on: Boolean) = shadowOf(app.getSystemService(TelephonyManager::class.java)).setDataEnabled(on)

/** Online (a default network that carries the internet) or offline (no default network). */
internal fun setInternet(on: Boolean) {
    val cm = app.getSystemService(ConnectivityManager::class.java)
    shadowOf(cm).setDefaultNetworkActive(on)
    cm.activeNetwork?.let { n ->
        val caps = ShadowNetworkCapabilities.newInstance().also { shadowOf(it).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) }
        shadowOf(cm).setNetworkCapabilities(n, caps)
    }
}

/** Android's network callbacks, as when the phone goes online or offline. */
internal fun announceNetwork() {
    val cm = app.getSystemService(ConnectivityManager::class.java)
    val n = cm.activeNetwork
    shadowOf(cm).networkCallbacks.forEach { if (n != null) it.onAvailable(n) else it.onLost(cm.allNetworks.firstOrNull() ?: return@forEach) }
}

/** Media in memory, counting the controls it receives. */
class FakeMediaSource(initial: MediaNow? = null) : MediaSource {
    override val now = kotlinx.coroutines.flow.MutableStateFlow(initial)
    var playPauseCalls = 0; var nextCalls = 0; var previousCalls = 0
    override fun playPause() { playPauseCalls++ }
    override fun next() { nextCalls++ }
    override fun previous() { previousCalls++ }
    override fun refresh() = Unit
}

class FakeCalendar(var granted: Boolean = true, var event: NextEvent? = null) : CalendarSource {
    override fun granted() = granted
    override fun next(nowMs: Long) = if (granted) event else null
}
