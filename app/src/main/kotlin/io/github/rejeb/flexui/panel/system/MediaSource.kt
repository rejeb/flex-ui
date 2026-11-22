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

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import io.github.rejeb.flexui.notify.NotificationAccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What is playing: its title, the app playing it, and whether it plays now (else paused). */
data class MediaNow(val title: String, val app: String, val playing: Boolean)

interface MediaSource {
    /** Null when nothing plays, or without notification access (Android shares media sessions with listeners only). */
    val now: StateFlow<MediaNow?>
    fun playPause()
    fun next()
    fun previous()
    /** Looks again (notification access may have been granted meanwhile). */
    fun refresh()
}

/**
 * The phone's media sessions, through Flex UI's notification listener: the playing session, else the most recent
 * one with something to show. Follows sessions starting and stopping, and the chosen one's track and state, only
 * while something shows [now] (the panel, the home's line): when the last one stops, it stops listening, so music
 * changing tracks with the screen off doesn't wake Flex UI. The last track stays meanwhile (the panel's first frame
 * isn't "Nothing playing"); shown again, it reads the phone afresh.
 * [scope] watches who shows it (none: it listens from creation, as before).
 */
class SessionMediaSource(context: Context, scope: CoroutineScope? = null) : MediaSource {
    private val app = context.applicationContext
    private val manager = app.getSystemService(MediaSessionManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val state = MutableStateFlow<MediaNow?>(null)
    override val now: StateFlow<MediaNow?> = state.asStateFlow()

    private var controller: MediaController? = null
    /** The chosen session's track and state, as Android last reported them (asking the session again costs a call). */
    private var metadata: MediaMetadata? = null
    private var playback: PlaybackState? = null
    private var listening = false
    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { pick(it.orEmpty()) }
    private val changes = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(s: PlaybackState?) { playback = s; show() }
        override fun onMetadataChanged(m: MediaMetadata?) { metadata = m; show() }
        override fun onSessionDestroyed() = refresh()
    }

    init {
        refresh()
        scope?.launch {
            var shown = false
            state.subscriptionCount.map { it > 0 }.distinctUntilChanged().collect { now ->
                // On the main thread, where Android's callbacks arrive: one thread touches the session.
                if (now && !shown) main.post { refresh() } else if (!now && shown) main.post { if (state.subscriptionCount.value == 0) quiet() }
                shown = now
            }
        }
    }

    override fun refresh() {
        val m = manager
        if (m == null || !NotificationAccess.granted(app)) return stop()
        val component = NotificationAccess.component(app)
        val sessions = try {
            if (!listening) { m.addOnActiveSessionsChangedListener(sessionsChanged, component, main); listening = true }
            m.getActiveSessions(component)
        } catch (_: SecurityException) {
            return stop()
        }
        pick(sessions)
    }

    override fun playPause() {
        val c = controller?.transportControls ?: return
        if (state.value?.playing == true) c.pause() else c.play()
    }
    override fun next() { controller?.transportControls?.skipToNext() }
    override fun previous() { controller?.transportControls?.skipToPrevious() }

    private fun stop() {
        quiet()
        show()
    }

    /** Stops listening to Android; what was last shown stays. */
    private fun quiet() {
        if (listening) runCatching { manager?.removeOnActiveSessionsChangedListener(sessionsChanged) }
        listening = false
        controller?.unregisterCallback(changes)
        controller = null
    }

    private fun pick(sessions: List<MediaController>) {
        val shown = sessions.filter { titleOf(it).isNotBlank() }
        use(shown.firstOrNull { it.isPlaying() } ?: shown.firstOrNull())
    }

    private fun use(c: MediaController?) {
        if (c?.sessionToken != controller?.sessionToken || c == null) {
            controller?.unregisterCallback(changes)
            controller = c
            c?.registerCallback(changes, main)
        }
        metadata = c?.metadata
        playback = c?.playbackState
        show()
    }

    private fun show() {
        val c = controller
        state.value = c?.let { MediaNow(titleOf(metadata), labelOf(it.packageName), isPlaying(playback)) }
    }

    private fun titleOf(c: MediaController): String = titleOf(c.metadata)

    private fun titleOf(m: MediaMetadata?): String = m?.let {
        it.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: it.getString(MediaMetadata.METADATA_KEY_TITLE)
    }.orEmpty()

    /** The last app named: a track or play/pause change asks Android for nothing again. */
    private var label: Pair<String, String>? = null

    private fun labelOf(pkg: String): String = label?.takeIf { it.first == pkg }?.second ?: try {
        app.packageManager.run { getApplicationLabel(getApplicationInfo(pkg, 0)).toString() }
    } catch (_: PackageManager.NameNotFoundException) {
        pkg
    }.also { label = pkg to it }

    private fun MediaController.isPlaying() = isPlaying(playbackState)

    private fun isPlaying(s: PlaybackState?) = s?.state in PLAYING

    private companion object {
        /** States where a pause button makes sense. */
        val PLAYING = setOf(
            PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING,
            PlaybackState.STATE_FAST_FORWARDING, PlaybackState.STATE_REWINDING,
            PlaybackState.STATE_SKIPPING_TO_NEXT, PlaybackState.STATE_SKIPPING_TO_PREVIOUS, PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM,
        )
    }
}
