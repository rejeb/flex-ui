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

import android.hardware.camera2.CameraCharacteristics
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TorchTest {
    @Test fun setSwitchesTheTorch() {
        addBackCamera("0"); val t = CameraTorch(app); t.set(true)
        assertTrue(shadowOf(cameraManager).getTorchMode("0")); shadowOf(Looper.getMainLooper()).idle(); assertTrue(t.on.value)
        t.set(false); assertFalse(shadowOf(cameraManager).getTorchMode("0"))
    }
    @Test fun theBackCameraIsTheTorch() {
        addCamera("1", facing = CameraCharacteristics.LENS_FACING_FRONT); addCamera("0")
        CameraTorch(app).set(true); assertTrue(shadowOf(cameraManager).getTorchMode("0")); assertFalse(runCatching { shadowOf(cameraManager).getTorchMode("1") }.getOrDefault(false)) // never switched
    }
    // Most tablets have no flash at all: no torch, and nothing breaks.
    @Test fun noFlashNoTorch() {
        addCamera("0", flash = false); val t = CameraTorch(app); assertFalse(t.available); t.set(true); assertFalse(t.on.value)
    }
    @Test fun noCameraNoTorch() = assertFalse(CameraTorch(app).available)

    // Android tells Flex UI about the torch only while the panel shows it (Android asks apps to unregister once done):
    // a camera app opening doesn't wake Flex UI otherwise. Shown again, Android reports the torch as it is on
    // registering (CameraManager's own code); Robolectric's shadow doesn't, so this checks the listening only.
    @Test fun followsTheTorchOnlyWhileShown() = runTest {
        addBackCamera("0"); val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
        val t = CameraTorch(app, scope); fun idle() = shadowOf(Looper.getMainLooper()).idle()
        val shown = scope.launch { t.on.collect { } }; idle()
        cameraManager.setTorchMode("0", true); idle(); assertTrue("followed while shown", t.on.value)
        shown.cancel(); idle()
        cameraManager.setTorchMode("0", false); idle(); assertTrue("not listening once closed", t.on.value)
        scope.cancel()
    }
}
