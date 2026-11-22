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

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The flashlight. */
interface Torch {
    /** False when no camera has a flash (most tablets). */
    val available: Boolean
    val on: StateFlow<Boolean>
    fun set(on: Boolean)
}

/**
 * The torch of the back camera's flash (or any flash), through [CameraManager]; no permission needed. With [scope],
 * Android's torch callback is registered only while something shows [on] (the panel): Android asks apps to unregister
 * once done, and a camera app opening then doesn't wake Flex UI. Registering again, Android reports the torch as it
 * is at once. Without [scope], registered from creation.
 */
class CameraTorch(context: Context, scope: CoroutineScope? = null) : Torch {
    private val cameras = context.applicationContext.getSystemService(CameraManager::class.java)
    private val id: String? by lazy { findFlash() }
    private val state = MutableStateFlow(false)

    override val available: Boolean get() = id != null
    override val on: StateFlow<Boolean> = state.asStateFlow()

    // Android tells every app when the torch changes, including from its own quick settings.
    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) { if (cameraId == id) state.value = enabled }
        override fun onTorchModeUnavailable(cameraId: String) { if (cameraId == id) state.value = false }
    }

    private val main = Handler(Looper.getMainLooper())
    private var listening = false

    init {
        if (scope == null) listen(true)
        else scope.launch {
            // On the main thread, where the callback arrives.
            state.subscriptionCount.map { it > 0 }.distinctUntilChanged().collect { shown ->
                main.post { listen(shown && state.subscriptionCount.value > 0) }
            }
        }
    }

    private fun listen(on: Boolean) {
        if (on == listening) return
        listening = on
        runCatching { if (on) cameras?.registerTorchCallback(callback, main) else cameras?.unregisterTorchCallback(callback) }
    }

    override fun set(on: Boolean) {
        val c = id ?: return
        try {
            cameras?.setTorchMode(c, on)
            state.value = on
        } catch (_: CameraAccessException) {
            // The camera is in use by another app: the torch stays as it is.
        } catch (_: IllegalArgumentException) {
        }
    }

    private fun findFlash(): String? {
        val m = cameras ?: return null
        val ids = try { m.cameraIdList.toList() } catch (_: CameraAccessException) { return null }
        val withFlash = ids.mapNotNull { id ->
            val c = try { m.getCameraCharacteristics(id) } catch (_: Exception) { return@mapNotNull null }
            if (c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) id to c.get(CameraCharacteristics.LENS_FACING) else null
        }
        return (withFlash.firstOrNull { it.second == CameraCharacteristics.LENS_FACING_BACK } ?: withFlash.firstOrNull())?.first
    }
}
