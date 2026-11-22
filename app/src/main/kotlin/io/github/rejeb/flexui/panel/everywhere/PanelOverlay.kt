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

import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.notify.NotificationRules
import io.github.rejeb.flexui.home.HomeUiState
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.rejeb.flexui.AppGraph
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.PanelSide
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeViewModel
import io.github.rejeb.flexui.home.LayerView
import io.github.rejeb.flexui.home.LocalIconRepository
import io.github.rejeb.flexui.home.actions
import io.github.rejeb.flexui.home.toWindowDp
import io.github.rejeb.flexui.settings.SettingsActivity
import io.github.rejeb.flexui.theme.FlexTheme
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Flex UI's panel drawn over the current app, the home screen or the lock screen, covering the screen: its own window, its own home-screen state (built when it opens,
 * dropped when it closes). Back, a tap outside the panel or launching something closes it; settings open in
 * Flex UI's settings screen.
 */
internal class PanelOverlay(
    private val context: Context,
    private val graph: AppGraph,
    val side: PanelSide?,
    locked: Boolean,
    /** Opened over the lock screen (with or without a PIN): the background takes the lock screen wallpaper's colours. */
    val lockScreen: Boolean,
    private val onClosed: () -> Unit,
) {
    /** Opened while locked with a PIN, pattern or password: notifications follow the phone's lock screen choice until it's unlocked. */
    var locked by mutableStateOf(locked)

    /** What the panel shows: while locked, notifications as the phone would show them there, and no message previews. */
    fun visibleState(state: HomeUiState): HomeUiState = if (!locked) state else state.copy(
        notifications = NotificationRules.forLockScreen(state.notifications, lockScreenChoice(context), context.getString(R.string.panel_contents_hidden)),
        previews = emptyMap(),
    )

    private val owner = OverlayOwner()
    private val viewModel = ViewModelProvider(owner, HomeViewModel.factory(graph, context.resources.configuration.toWindowDp(), forPanel = true))[HomeViewModel::class.java]
    val actions: HomeActions = viewModel.actions()
    private val scope = MainScope()
    private val windows = context.getSystemService(WindowManager::class.java)
    private var closed = false
    private val reveal = RevealWatch()

    val root: FrameLayout = object : FrameLayout(context) {
        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                if (event.action == KeyEvent.ACTION_UP) viewModel.pop()
                return true
            }
            return super.dispatchKeyEvent(event)
        }
    }.apply {
        // Compose reads these from the window's top view (lesson from the home preview).
        setViewTreeLifecycleOwner(owner); setViewTreeSavedStateRegistryOwner(owner); setViewTreeViewModelStoreOwner(owner)
    }

    /**
     * The context the panel's sections see: anything they open (a phone screen, an app) closes the panel first,
     * so it doesn't stay drawn over what just opened.
     */
    val uiContext: Context = object : ContextWrapper(context) {
        // Closed on the next frame: the tap that opened it is still being handled.
        override fun startActivity(intent: Intent) { super.startActivity(intent); root.post { close() } }
        override fun startActivity(intent: Intent, options: Bundle?) { super.startActivity(intent, options); root.post { close() } }
    }

    private val compose = ComposeView(uiContext).apply {
        setContent {
            val state by viewModel.state.collectAsState()
            CompositionLocalProvider(LocalIconRepository provides graph.icons) {
                val shown = visibleState(state)
                FlexTheme(shown.tokens) { shown.layers.stack.forEach { LayerView(it, shown, actions, lockScreen = lockScreen) } }
            }
        }
    }

    init {
        val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        // The home wallpaper's colour, on the lock screen too (Tonal is the home's look).
        viewModel.onPhoneLook(dark)
        viewModel.push(Layer.Panel(side))
        viewModel.onResume()
        root.addView(compose)
    }

    fun show() {
        windows.addView(root, WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES })
        hideSystemBars()
        scope.launch {
            viewModel.state.collect { s ->
                when (s.layers.top) {
                    null -> close()
                    is Layer.Settings -> {
                        context.startActivity(Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        close()
                    }
                    else -> Unit
                }
            }
        }
    }

    /**
     * Hides the status and navigation bars while the panel shows (Android 11+), so the first swipe from the bottom
     * only brings them back instead of sending the app away; that swipe closes the panel ([RevealWatch]).
     */
    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        root.setOnApplyWindowInsetsListener { v, insets ->
            if (reveal.onBars(insets.isVisible(WindowInsets.Type.navigationBars()))) root.post { close() }
            v.onApplyWindowInsets(insets)
        }
        root.windowInsetsController?.let {
            it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            it.hide(WindowInsets.Type.systemBars())
        }
    }

    fun close() {
        if (closed) return
        closed = true
        scope.cancel()
        compose.disposeComposition()
        runCatching { windows.removeView(root) }
        owner.destroy()
        onClosed()
    }

    /** Lifecycle, saved state and ViewModels for a window with no activity: resumed while the panel shows. */
    private class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
        private val registry = LifecycleRegistry(this)
        private val saved = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry
        override val viewModelStore = ViewModelStore()
        init { saved.performRestore(null); registry.currentState = Lifecycle.State.RESUMED }
        fun destroy() { registry.currentState = Lifecycle.State.DESTROYED; viewModelStore.clear() }
    }
}
