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

import android.content.Context
import android.provider.Settings
import androidx.core.content.edit

/**
 * Stay awake: the screen timeout at 30 minutes (Pixel's longest), with "Modify system settings". Flex UI keeps the
 * timeout it replaced and puts it back on the second tap. On only while Flex UI's own 30 minutes stand: if the user
 * changes the timeout in Android, the record goes and the tile reads off.
 */
class StayAwake(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("stay_awake", Context.MODE_PRIVATE)
    private var timeout: Int
        get() = Settings.System.getInt(app.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, FALLBACK_MS)
        set(v) { Settings.System.putInt(app.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, v) }

    fun on(): Boolean {
        if (!prefs.contains(PREVIOUS)) return false
        if (timeout == AWAKE_MS) return true
        prefs.edit { remove(PREVIOUS) }
        return false
    }

    fun set(on: Boolean) {
        if (on) {
            if (!on()) prefs.edit { putInt(PREVIOUS, timeout) }
            timeout = AWAKE_MS
        } else {
            val previous = prefs.getInt(PREVIOUS, FALLBACK_MS)
            prefs.edit { remove(PREVIOUS) }
            if (timeout == AWAKE_MS) timeout = previous
        }
    }

    private companion object {
        const val AWAKE_MS = 30 * 60_000
        /** Off with no record left (app data cleared, say): Android's usual minute. */
        const val FALLBACK_MS = 60_000
        const val PREVIOUS = "previous_timeout_ms"
    }
}
