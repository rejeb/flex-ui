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

import android.os.Handler
import android.os.IBinder
import android.os.Looper

/** One drawn preview; [release] lets go of everything it holds. */
fun interface PreviewHost { fun release() }

/**
 * Keeps at most one preview alive: a new one lets go of the previous, and each goes when the picker that asked for it
 * goes ([token] dies) or after [timeoutMs], whichever comes first. Letting go twice is harmless.
 */
class PreviewSessions(
    private val timeoutMs: Long = 5 * 60_000L,
    private val handler: Handler = Handler(Looper.getMainLooper()),
) {
    private var current: Session? = null

    @Synchronized
    fun open(host: PreviewHost, token: IBinder?) {
        current?.release()
        current = Session(host, token).also { s ->
            runCatching { token?.linkToDeath(s, 0) }
            handler.postDelayed(s, timeoutMs)
        }
    }

    private inner class Session(private val host: PreviewHost, private val token: IBinder?) : IBinder.DeathRecipient, Runnable {
        private var released = false

        fun release() = synchronized(this@PreviewSessions) {
            if (released) return@synchronized
            released = true
            handler.removeCallbacks(this)
            runCatching { token?.unlinkToDeath(this, 0) }
            if (current === this) current = null
            host.release()
        }

        override fun binderDied() = release()
        override fun run() = release()
    }
}
