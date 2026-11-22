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

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.core.home.PanelSide
import io.github.rejeb.flexui.core.settings.PanelLayout
import io.github.rejeb.flexui.home.HomeVisibility
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * "Open from any app": an invisible strip over the status bar; a swipe down on it opens Flex UI's panel over the
 * current app, the home screen or the lock screen (owner, 2026-11-22). Asks Android for no events and no screen content.
 */
class PanelAccessibilityService : AccessibilityService() {
    internal var strip: StripView? = null
        private set
    internal var panel: PanelOverlay? = null
        private set
    private var scope = MainScope()
    private var layout = PanelLayout.TILES
    private val windows by lazy { getSystemService(WindowManager::class.java) }
    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                // The panel never stays drawn while the phone sleeps.
                Intent.ACTION_SCREEN_OFF -> panel?.close()
                // Unlocked while the panel shows over the lock screen: notifications in full now.
                Intent.ACTION_USER_PRESENT -> panel?.locked = false
            }
        }
    }

    public override fun onServiceConnected() {
        super.onServiceConnected()
        if (strip != null) return
        running = this
        scope = MainScope()
        val view = StripView(this, { layout }, ::openPanel, ::onPhoneTookSwipe)
        windows.addView(view, WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, statusBarHeight(),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSPARENT,
        ).apply {
            gravity = Gravity.TOP
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        })
        strip = view
        ContextCompat.registerReceiver(this, screen, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
        scope.launch { appGraph.settings.settings.collect { layout = it.panelLayout } }
        scope.launch {
            var before = HomeVisibility.shown.value
            HomeVisibility.shown.collect { shown ->
                // The home screen came up (a swipe from the bottom Android took anyway): the panel closes with the app.
                if (shown && !before) panel?.close()
                before = shown
            }
        }
    }

    private fun openPanel(side: PanelSide?) {
        if (panel != null) return
        try {
            panel = PanelOverlay(this, appGraph, side, keyguard.isDeviceLocked, keyguard.isKeyguardLocked, ::onPanelClosed).also { it.show() }
        } catch (e: Exception) {
            // Never take the phone down with it: the swipe just does nothing, and the log says why.
            android.util.Log.e("FlexPanel", "panel failed", e)
            panel = null
        }
    }

    /** The status bar's height on this screen (Android 11+), else Android's usual 24 dp. */
    private fun statusBarHeight(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windows.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
                .takeIf { it > 0 } ?: fallbackHeight()
        } else fallbackHeight()

    private fun fallbackHeight() = (24 * resources.displayMetrics.density).toInt()

    private fun stop() {
        handler.removeCallbacks(dismissPhoneMenu)
        panel?.close()
        strip?.let { runCatching { windows.removeView(it) } }
        strip = null
        runCatching { unregisterReceiver(screen) }
        scope.cancel()
        if (running === this) running = null
    }

    override fun onUnbind(intent: Intent?): Boolean { stop(); return super.onUnbind(intent) }
    override fun onDestroy() { stop(); super.onDestroy() }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    /** True when this panel replaced the phone's menu (it may still be open underneath). */
    private var replacedPhoneMenu = false
    private val dismissPhoneMenu = Runnable { closePhoneMenu() }

    /** One of Android's global actions after [delayMs] (the panel's Screenshot, Lock screen and Power menu tiles). */
    fun runSoon(action: Int, delayMs: Long) { handler.postDelayed({ performGlobalAction(action) }, delayMs) }

    /**
     * The phone took a quick swipe for its own menu: Flex UI's panel opens in its place and the phone's menu is
     * closed, again a few times while the finger may still be dragging it (Android ignores it until then).
     */
    private fun onPhoneTookSwipe(side: PanelSide?) {
        if (panel != null) return
        replacedPhoneMenu = true
        openPanel(side)
        handler.removeCallbacks(dismissPhoneMenu)
        CLOSE_AGAIN_MS.forEach { handler.postDelayed(dismissPhoneMenu, it) }
    }

    private fun closePhoneMenu() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
    }

    private fun onPanelClosed() {
        panel = null
        handler.removeCallbacks(dismissPhoneMenu)
        if (replacedPhoneMenu) closePhoneMenu()
        replacedPhoneMenu = false
    }

    // No event types are asked for: Flex UI reads nothing from other apps.
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    internal companion object {
        /** The service while Android has it on (the panel's Screenshot, Lock screen and Power menu tiles use it). */
        @Volatile var running: PanelAccessibilityService? = null
            private set

        /** When the phone's menu is closed again after it took a swipe: soon, and once the finger is surely up. */
        private val CLOSE_AGAIN_MS = longArrayOf(0, 250, 500, 800, 1_200, 1_600)
    }
}
