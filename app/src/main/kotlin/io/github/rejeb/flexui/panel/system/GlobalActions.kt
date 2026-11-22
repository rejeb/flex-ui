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
import io.github.rejeb.flexui.panel.everywhere.PanelAccessibilityService

/**
 * Screenshot, Lock screen and Power menu: Android's global actions, which only an accessibility service may run.
 * Flex UI's ("Open from any app") runs them, so the tiles show only while it's on.
 */
interface GlobalActions {
    fun available(): Boolean
    /** Runs [t]'s action; the caller closes the panel first. */
    fun perform(t: QuickToggle)
}

class ServiceGlobalActions : GlobalActions {
    override fun available(): Boolean = PanelAccessibilityService.running != null

    override fun perform(t: QuickToggle) {
        val service = PanelAccessibilityService.running ?: return
        when (t) {
            // After the panel has gone, so the screenshot shows what was under it.
            QuickToggle.SCREENSHOT -> service.runSoon(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT, SCREENSHOT_DELAY_MS)
            QuickToggle.LOCK_SCREEN -> service.runSoon(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN, 0)
            QuickToggle.POWER_MENU -> service.runSoon(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG, 0)
            else -> Unit
        }
    }

    private companion object {
        const val SCREENSHOT_DELAY_MS = 600L
    }
}
