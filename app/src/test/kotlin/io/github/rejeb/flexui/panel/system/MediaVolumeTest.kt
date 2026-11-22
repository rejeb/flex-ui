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

import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class MediaVolumeTest {
    private val app = RuntimeEnvironment.getApplication()
    private val audio get() = app.getSystemService(AudioManager::class.java)
    private val volume = SystemVolume(app)

    @Test fun setMovesMediaVolume() { volume.set(5); assertEquals(5, audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    @Test fun levelReadsIt() { audio.setStreamVolume(AudioManager.STREAM_MUSIC, 3, 0); assertEquals(3, volume.level()) }
    @Test fun maxIsTheStreamsMax() = assertEquals(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC), volume.max)
}
