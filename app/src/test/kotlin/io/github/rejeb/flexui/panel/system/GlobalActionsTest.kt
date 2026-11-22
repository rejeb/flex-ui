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

import android.accessibilityservice.AccessibilityService
import android.os.Looper
import io.github.rejeb.flexui.FlexApplication
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.panel.everywhere.PanelAccessibilityService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import java.time.Duration

/** Screenshot, Lock screen and Power menu: Android's global actions, through Flex UI's accessibility service. */
@RunWith(RobolectricTestRunner::class)
class GlobalActionsTest {
    private var controller: ServiceController<PanelAccessibilityService>? = null
    private fun service(): PanelAccessibilityService {
        (app as FlexApplication).graph = FakeAppGraph()
        val c = Robolectric.buildService(PanelAccessibilityService::class.java).create().also { controller = it }
        return c.get().also { it.onServiceConnected(); idle() }
    }
    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
    private fun performed(s: PanelAccessibilityService) = shadowOf(s).globalActionsPerformed

    @After fun stop() { runCatching { controller?.destroy() } }

    @Test fun unavailableWithoutTheService() = assertFalse(ServiceGlobalActions().available())

    @Test fun performMapsEachTile() {
        val s = service(); val actions = ServiceGlobalActions(); assertTrue(actions.available())
        actions.perform(QuickToggle.LOCK_SCREEN); idle(); assertEquals(listOf(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN), performed(s))
        actions.perform(QuickToggle.POWER_MENU); idle(); assertEquals(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG, performed(s).last())
    }

    // The panel goes first, so the screenshot shows what was under it.
    @Test fun screenshotWaitsForThePanelToGo() {
        val s = service(); ServiceGlobalActions().perform(QuickToggle.SCREENSHOT)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500)); assertTrue(performed(s).isEmpty())
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200)); assertEquals(listOf(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT), performed(s))
    }
}
