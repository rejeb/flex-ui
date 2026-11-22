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

/** The panel's volume slider: media volume, which any app may set (owner, 2026-12-06: on the main view). */
interface VolumeControl {
    /** Some makers fix the volume (a car unit, a TV box): the slider then hides. */
    val fixed: Boolean
    val max: Int
    fun level(): Int
    /** [level] in 0..[max], without Android's volume bar. */
    fun set(level: Int)
}

class SystemVolume(context: Context) : VolumeControl {
    private val audio = context.applicationContext.getSystemService(AudioManager::class.java)

    override val fixed: Boolean get() = audio?.isVolumeFixed == true
    override val max: Int get() = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 0
    override fun level(): Int = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
    override fun set(level: Int) { audio?.setStreamVolume(AudioManager.STREAM_MUSIC, level.coerceIn(0, max), 0) }
}
