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

import android.app.KeyguardManager
import android.content.Intent
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import io.github.rejeb.flexui.FlexApplication
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.home.HomeVisibility
import io.github.rejeb.flexui.settings.SettingsActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController

/** The strip over the status bar and the panel it opens over the current app. */
@RunWith(RobolectricTestRunner::class)
class PanelAccessibilityServiceTest {
    private val app = RuntimeEnvironment.getApplication()
    private val graph = FakeAppGraph(apps = 6)
    private lateinit var controller: ServiceController<PanelAccessibilityService>
    private lateinit var service: PanelAccessibilityService

    @Before fun start() {
        (app as FlexApplication).graph = graph
        HomeVisibility.shown.value = false
        controller = Robolectric.buildService(PanelAccessibilityService::class.java).create()
        service = controller.get()
        service.onServiceConnected()
        idle()
    }

    @After fun stop() { runCatching { controller.destroy() } }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
    private fun windows(): List<View> =
        (org.robolectric.shadow.api.Shadow.extract<org.robolectric.shadows.ShadowWindowManagerImpl>(service.getSystemService(WindowManager::class.java))).views
    private fun strip(): View? = service.strip
    private fun density() = app.resources.displayMetrics.density

    private fun drag(dy: Float, x: Float = 200f) {
        val s = strip()!!; val t = SystemClock.uptimeMillis()
        s.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, 10f, 0))
        s.dispatchTouchEvent(MotionEvent.obtain(t, t + 50, MotionEvent.ACTION_MOVE, x, 10f + dy, 0))
        s.dispatchTouchEvent(MotionEvent.obtain(t, t + 80, MotionEvent.ACTION_UP, x, 10f + dy, 0))
        idle()
    }

    @Test fun connectAddsStrip() {
        val lp = strip()!!.layoutParams as WindowManager.LayoutParams
        assertEquals(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, lp.type)
        assertEquals(WindowManager.LayoutParams.MATCH_PARENT, lp.width)
        assert(lp.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE != 0)
        assertEquals(1, windows().size)
    }

    // On the home screen and the lock screen too (owner, 2026-11-22): the strip is always there.
    @Test fun stripStaysOverHome() {
        HomeVisibility.shown.value = true; idle()
        assertEquals(View.VISIBLE, strip()!!.visibility)
        drag(80 * density()); assertNotNull(service.panel)
    }

    @Test fun stripStaysWhileLocked() {
        locked(true)
        app.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF)); app.sendBroadcast(Intent(Intent.ACTION_SCREEN_ON)); idle()
        assertEquals(View.VISIBLE, strip()!!.visibility)
        drag(80 * density()); assertNotNull(service.panel)
    }

    // Locked, then unlocked inside an app: Android still says "locked" at the unlock signal. The swipe keeps working.
    @Test fun swipeWorksAfterUnlockingInAnApp() {
        locked(true); app.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF)); idle()
        app.sendBroadcast(Intent(Intent.ACTION_USER_PRESENT)); idle()
        locked(false)
        assertEquals(View.VISIBLE, strip()!!.visibility)
        drag(80 * density()); assertNotNull(service.panel)
    }

    // The screen goes off: the panel closes (it never stays drawn while the phone sleeps).
    @Test fun screenOffClosesPanel() {
        drag(80 * density())
        app.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF)); idle()
        assertNull(service.panel)
    }

    // Over the lock screen, notifications follow the phone's lock screen choice; unlocking shows them in full.
    @Test fun lockScreenPanelHidesPrivateContentUntilUnlocked() {
        locked(true)
        drag(80 * density())
        val item = io.github.rejeb.flexui.core.notify.NotificationItem("k", "a", 0, "Ana", "See you", 0, false, false, false)
        val key = io.github.rejeb.flexui.core.settings.AppKey("a/a.Main#0")
        val state = io.github.rejeb.flexui.home.HomeUiState(notifications = listOf(item), previews = mapOf(key to "See you"))
        assertEquals("Contents hidden", service.panel!!.visibleState(state).notifications.single().title)
        assertEquals(emptyMap<Any, String>(), service.panel!!.visibleState(state).previews)
        locked(false); app.sendBroadcast(Intent(Intent.ACTION_USER_PRESENT)); idle()
        assertEquals("Ana", service.panel!!.visibleState(state).notifications.single().title)
    }

    private fun locked(on: Boolean) = shadowOf(app.getSystemService(KeyguardManager::class.java)).run { setKeyguardLocked(on); setIsDeviceLocked(on) }

    // A swipe-only lock screen (no PIN): the phone shows notifications in full there, and so does the panel.
    @Test fun swipeOnlyLockShowsEverything() {
        shadowOf(app.getSystemService(KeyguardManager::class.java)).setKeyguardLocked(true)
        drag(80 * density())
        assertEquals(false, service.panel!!.locked)
    }

    @Test fun shortDragOpensNothing() { drag(5 * density()); assertNull(service.panel) }

    @Test fun dragOpensPanel() {
        drag(80 * density())
        assertNotNull(service.panel); assertEquals(2, windows().size)
    }

    @Test fun backClosesPanel() {
        drag(80 * density())
        service.panel!!.root.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)); idle()
        assertNull(service.panel); assertEquals(1, windows().size)
    }

    @Test fun launchClosesPanel() {
        drag(80 * density())
        val key = graph.catalog.value.first().key
        service.panel!!.actions.onLaunch(key); idle()
        assertEquals(listOf(key), graph.launched); assertNull(service.panel); assertEquals(1, windows().size)
    }

    @Test fun settingsOpenSettingsActivity() {
        drag(80 * density())
        service.panel!!.actions.onOpenSettings(SettingsScreen.PANEL); idle()
        assertEquals(SettingsActivity::class.java.name, shadowOf(app).nextStartedActivity.component?.className)
        assertNull(service.panel)
    }

    // Turned off in Android's settings while the panel shows: nothing stays drawn.
    @Test fun destroyRemovesWindows() {
        drag(80 * density())
        controller.destroy(); idle()
        assertEquals(0, windows().size)
    }

    // A section opening one of the phone's screens (Wi-Fi, Bluetooth…): the panel steps away so the screen shows.
    @Test fun openingAScreenClosesPanel() {
        drag(80 * density())
        service.panel!!.uiContext.startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); idle()
        assertEquals(android.provider.Settings.ACTION_WIFI_SETTINGS, shadowOf(app).nextStartedActivity.action)
        assertNull(service.panel)
    }

    // ---- A quick swipe: the phone takes it for its own menu; Flex UI's panel opens and the phone's menu closes ----
    private val dismiss = android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE
    private fun dismissals() = shadowOf(service).globalActionsPerformed.count { it == dismiss }

    private fun phoneTakesSwipe(x: Float = 200f) {
        val s = strip()!!; val t = SystemClock.uptimeMillis()
        s.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, 10f, 0))
        s.dispatchTouchEvent(MotionEvent.obtain(t, t + 30, MotionEvent.ACTION_CANCEL, x, 10f, 0))
        idle()
    }

    @Test fun phoneTakingTheSwipeOpensFlexPanel() {
        phoneTakesSwipe()
        assertNotNull(service.panel)
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2))
        assert(dismissals() >= 2) { "the phone's menu is closed again until the finger is surely up: ${dismissals()}" }
    }

    @Test fun phoneMenuClosedAgainWhenPanelCloses() {
        phoneTakesSwipe()
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2))
        val before = dismissals()
        service.panel!!.actions.onBack(); idle()
        assertNull(service.panel); assertEquals(before + 1, dismissals())
    }

    @Test fun sidesLayoutTakesTheSideTheSwipeStartedOn() {
        kotlinx.coroutines.runBlocking { graph.settings.update { it.copy(panelLayout = io.github.rejeb.flexui.core.settings.PanelLayout.SIDES) } }; idle()
        phoneTakesSwipe(x = app.resources.displayMetrics.widthPixels - 20f)
        assertEquals(io.github.rejeb.flexui.core.home.PanelSide.RIGHT, service.panel!!.side)
    }

    // Held, then dragged: Flex UI's strip kept the touch, the phone's menu never opened; nothing to close.
    @Test fun heldSwipeClosesNothing() {
        drag(80 * density())
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2))
        service.panel!!.actions.onBack(); idle()
        assertEquals(0, dismissals())
    }

    // Swiped from the bottom and Android went home anyway: the panel doesn't stay drawn over the home screen.
    @Test fun homeComingUpClosesPanel() {
        drag(80 * density())
        HomeVisibility.shown.value = true; idle()
        assertNull(service.panel)
    }

    // Over the lock screen (with or without a PIN), the panel's background takes the lock screen wallpaper's colours.
    @Test fun lockScreenPanelUsesLockWallpaper() {
        shadowOf(app.getSystemService(KeyguardManager::class.java)).setKeyguardLocked(true)
        drag(80 * density())
        assertTrue(service.panel!!.lockScreen)
    }

    @Test fun appPanelUsesThePhonesWallpaper() {
        drag(80 * density())
        assertEquals(false, service.panel!!.lockScreen)
    }
}
