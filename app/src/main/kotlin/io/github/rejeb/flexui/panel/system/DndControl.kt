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

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** Do Not Disturb, which Android lets an app switch once it has Do Not Disturb access. */
interface DndControl {
    fun granted(): Boolean
    /** Android's Do Not Disturb access screen. */
    fun requestIntent(): Intent
    fun on(): Boolean
    fun set(on: Boolean)
}

/** On means priority only, as Android's own tile does; off lets everything through. */
class SystemDndControl(context: Context) : DndControl {
    private val nm = context.applicationContext.getSystemService(NotificationManager::class.java)

    override fun granted(): Boolean = nm?.isNotificationPolicyAccessGranted == true
    override fun requestIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    override fun on(): Boolean {
        val filter = nm?.currentInterruptionFilter ?: return false
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL && filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }

    override fun set(on: Boolean) {
        if (!granted()) return
        try {
            nm?.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL)
        } catch (_: SecurityException) {
        }
    }
}
