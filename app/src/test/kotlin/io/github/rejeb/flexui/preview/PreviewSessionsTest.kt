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

package io.github.rejeb.flexui.preview

import android.os.Binder
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** At most one preview lives; it goes when the picker goes, or after five minutes. */
@RunWith(RobolectricTestRunner::class)
class PreviewSessionsTest {
    private class Host : PreviewHost { var released = 0; override fun release() { released++ } }
    private class Token : Binder() {
        var recipient: IBinder.DeathRecipient? = null
        override fun linkToDeath(recipient: IBinder.DeathRecipient, flags: Int) { this.recipient = recipient }
        override fun unlinkToDeath(recipient: IBinder.DeathRecipient, flags: Int) = true.also { this.recipient = null }
    }
    private val sessions = PreviewSessions(handler = Handler(Looper.getMainLooper()))

    @Test fun secondOpenReleasesFirst() {
        val a = Host(); val b = Host()
        sessions.open(a, null); sessions.open(b, null)
        assertEquals(1, a.released); assertEquals(0, b.released)
    }

    @Test fun pickerGoneReleases() {
        val host = Host(); val token = Token()
        sessions.open(host, token)
        token.recipient!!.binderDied()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, host.released)
    }

    @Test fun timeoutReleases() {
        val host = Host()
        sessions.open(host, null)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(4))
        assertEquals(0, host.released)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(1))
        assertEquals(1, host.released)
    }

    // Picker gone, then the timeout, then a new preview: the first host is let go once only.
    @Test fun releaseTwiceIsHarmless() {
        val host = Host(); val token = Token()
        sessions.open(host, token)
        token.recipient!!.binderDied()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(6))
        sessions.open(Host(), null)
        assertEquals(1, host.released)
    }
}
