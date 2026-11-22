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

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Looper
import io.github.rejeb.flexui.notify.setNotificationAccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class MediaSourceTest {
    private val sessions get() = shadowOf(app.getSystemService(MediaSessionManager::class.java))

    private fun addController(pkg: String, title: String, playing: Boolean = true): MediaController {
        val c = MediaController(app, MediaSession(app, "test-$pkg").sessionToken)
        shadowOf(c).apply {
            setPackageName(pkg)
            setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, title).build())
            setPlaybackState(PlaybackState.Builder().setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, 0, 1f).build())
        }
        sessions.addController(c)
        return c
    }
    private fun install(pkg: String, label: String) = shadowOf(app.packageManager).installPackage(
        PackageInfo().apply { packageName = pkg; applicationInfo = ApplicationInfo().apply { packageName = pkg; nonLocalizedLabel = label } },
    )

    @Test fun activeSessionShows() {
        setNotificationAccess(true); addController("com.music", title = "Song")
        SessionMediaSource(app).now.value!!.run { assertEquals("Song", title); assertTrue(playing) }
    }
    @Test fun noAccessIsNull() { addController("com.music", title = "Song"); assertNull(SessionMediaSource(app).now.value) }
    @Test fun thePlayingSessionWins() {
        setNotificationAccess(true); addController("com.a", "Paused song", playing = false); addController("com.b", "Playing song")
        assertEquals("Playing song", SessionMediaSource(app).now.value?.title)
    }
    @Test fun aPausedSessionStillShows() {
        setNotificationAccess(true); addController("com.a", "Paused song", playing = false)
        SessionMediaSource(app).now.value!!.run { assertEquals("Paused song", title); assertFalse(playing) }
    }
    @Test fun theAppIsNamed() {
        setNotificationAccess(true); install("com.music", "Music"); addController("com.music", "Song")
        assertEquals("Music", SessionMediaSource(app).now.value?.app)
    }
    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    // Listens only while something shows what's playing (the panel, the home's line): music changing tracks with
    // the screen off doesn't wake Flex UI. The last track stays meanwhile, so the panel's first frame isn't "Nothing
    // playing"; shown again, it reads the phone afresh.
    @Test fun listensOnlyWhileShown() = runTest {
        setNotificationAccess(true); val c = addController("com.a", "First")
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
        val m = SessionMediaSource(app, scope)
        val shown = scope.launch { m.now.collect { } }
        assertEquals("First", m.now.value?.title)
        shown.cancel(); idle()
        shadowOf(c).executeOnMetadataChanged(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, "Second").build()); idle()
        assertEquals("not listening once closed", "First", m.now.value?.title)
        val again = scope.launch { m.now.collect { } }; idle()
        assertEquals("Second", m.now.value?.title)
        again.cancel(); scope.cancel()
    }
    // While shown, a new track shows (from the change Android reports).
    @Test fun aTrackChangeShows() = runTest {
        setNotificationAccess(true); val c = addController("com.a", "First")
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
        val m = SessionMediaSource(app, scope); val shown = scope.launch { m.now.collect { } }
        shadowOf(c).executeOnMetadataChanged(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, "Second").build()); idle()
        assertEquals("Second", m.now.value?.title)
        shadowOf(c).executeOnPlaybackStateChanged(PlaybackState.Builder().setState(PlaybackState.STATE_PAUSED, 0, 1f).build()); idle()
        assertFalse(m.now.value!!.playing)
        shown.cancel(); scope.cancel()
    }

    @Test fun accessGrantedLaterShowsOnRefresh() {
        addController("com.music", "Song"); val m = SessionMediaSource(app); assertNull(m.now.value)
        setNotificationAccess(true); m.refresh(); shadowOf(Looper.getMainLooper()).idle(); assertEquals("Song", m.now.value?.title)
    }
}
