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
import android.media.AudioManager
import android.os.Vibrator

/** The ringer, which Flex UI switches between sound and vibrate itself: Android asks no permission for those two. */
interface RingerControl {
    /** On means sound; vibrate and silent are off. */
    fun on(): Boolean
    /** Sound goes to vibrate (silent on a phone with no vibrator), anything else back to sound. False when Android refuses. */
    fun toggle(): Boolean
}

class SystemRinger(context: Context) : RingerControl {
    private val app = context.applicationContext
    private val audio = app.getSystemService(AudioManager::class.java)

    override fun on(): Boolean = audio?.ringerMode == AudioManager.RINGER_MODE_NORMAL

    override fun toggle(): Boolean {
        val audio = audio ?: return false
        val before = audio.ringerMode
        val next = when {
            before != AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_NORMAL
            app.getSystemService(Vibrator::class.java)?.hasVibrator() == true -> AudioManager.RINGER_MODE_VIBRATE
            else -> AudioManager.RINGER_MODE_SILENT
        }
        // Leaving or entering silent needs Do Not Disturb access; some phones also ignore the change without a word.
        return try {
            audio.ringerMode = next
            audio.ringerMode != before
        } catch (_: SecurityException) {
            false
        }
    }
}
