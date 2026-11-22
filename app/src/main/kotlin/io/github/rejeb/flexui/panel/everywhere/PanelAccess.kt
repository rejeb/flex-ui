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

package io.github.rejeb.flexui.panel.everywhere

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * "Open from any app": Flex UI's accessibility service, which only catches a swipe down from the top of the screen.
 * Android owns the switch (an app can't turn its own service on or off), so on/off is whether it's enabled there.
 */
interface PanelAccess {
    fun isOn(): Boolean
    /** Opens Android's accessibility screen; false when this phone has none. */
    fun open(): Boolean
}

class AndroidPanelAccess(context: Context) : PanelAccess {
    private val app = context.applicationContext
    private val component = ComponentName(app, PanelAccessibilityService::class.java)

    override fun isOn(): Boolean {
        val enabled = Settings.Secure.getString(app.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == component }
    }

    override fun open(): Boolean = try {
        app.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
