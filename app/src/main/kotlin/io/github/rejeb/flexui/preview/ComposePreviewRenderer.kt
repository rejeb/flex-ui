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

import android.content.Context
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Parcelable
import android.util.Log
import android.view.SurfaceControlViewHost
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.core.home.WindowDp
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeScreen
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.apps.IconRepository
import io.github.rejeb.flexui.home.LocalIconRepository
import io.github.rejeb.flexui.theme.FlexTheme
import io.github.rejeb.flexui.theme.LocalStillPreview
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/**
 * Draws Flex UI's real home screen, frozen ([LocalStillPreview]), into the picker's surface: laid out at the phone's
 * full screen size and scaled down to the picker's box, so it looks like the phone. Android 11+ (SurfaceControlViewHost).
 */
@RequiresApi(30)
internal object ComposePreviewRenderer {
    private const val TAG = "FlexHomePreview"

    fun render(context: Context, extras: Bundle): Pair<Parcelable, PreviewHost>? = try {
        draw(context, extras)
    } catch (e: Exception) {
        Log.w(TAG, "home preview failed", e); null
    }

    private fun draw(context: Context, extras: Bundle): Pair<Parcelable, PreviewHost>? {
        val token = extras.getBinder(HomePreviewProvider.KEY_HOST_TOKEN) ?: return null
        val width = extras.getInt("width"); val height = extras.getInt("height")
        if (width <= 0 || height <= 0) return null
        val display = context.getSystemService(DisplayManager::class.java).getDisplay(extras.getInt("display_id")) ?: return null
        val screen = context.createDisplayContext(display)
        val bounds = screen.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        val density = screen.resources.displayMetrics.density
        val window = WindowDp((bounds.width() / density).toInt(), (bounds.height() / density).toInt(),
            (minOf(bounds.width(), bounds.height()) / density).toInt())
        val dark = if (extras.containsKey("use_dark_mode")) extras.getBoolean("use_dark_mode")
            else (screen.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val graph = context.appGraph
        // Read once, off the main thread (the picker's call already runs on a binder thread).
        val state = runBlocking(Dispatchers.IO) { buildPreviewState(graph, window, dark) }
        val now = System.currentTimeMillis()

        return onMain {
            val owner = PreviewOwner()
            val root = previewView(screen, state, graph.icons, now, bounds.width(), bounds.height(), width, height, owner)
            val host = SurfaceControlViewHost(screen, display, token)
            host.setView(root, width, height)
            val surface = host.surfacePackage ?: run { host.release(); owner.destroy(); return@onMain null }
            surface to PreviewHost {
                main.post { (root.getChildAt(0) as ComposeView).disposeComposition(); owner.destroy(); host.release() }
            }
        }
    }

    private val main = Handler(Looper.getMainLooper())

    /**
     * The preview's views: the home screen laid out at the full screen size ([screenW] × [screenH] px), scaled to fit
     * the picker's [width] × [height] box. It lives in a window of its own (no activity), so [owner] supplies the lifecycle.
     */
    internal fun previewView(
        context: Context, state: HomeUiState, icons: IconRepository?, now: Long,
        screenW: Int, screenH: Int, width: Int, height: Int, owner: PreviewOwner,
    ): FrameLayout {
        val compose = ComposeView(context).apply {
            layoutParams = FrameLayout.LayoutParams(screenW, screenH)
            val scale = minOf(width / screenW.toFloat(), height / screenH.toFloat())
            pivotX = 0f; pivotY = 0f; scaleX = scale; scaleY = scale
            setContent {
                CompositionLocalProvider(LocalIconRepository provides icons, LocalStillPreview provides now) {
                    FlexTheme(state.tokens) { HomeScreen(state, HomeActions()) }
                }
            }
        }
        // Compose looks for its lifecycle from the window's top view, so the owners go there.
        return FrameLayout(context).apply {
            setViewTreeLifecycleOwner(owner); setViewTreeSavedStateRegistryOwner(owner)
            addView(compose)
        }
    }

    /** Runs [block] on the main thread and waits for it (at most a few seconds). */
    private fun <T> onMain(block: () -> T?): T? {
        if (Looper.myLooper() == Looper.getMainLooper()) return block()
        var result: T? = null
        var error: Throwable? = null
        val done = CountDownLatch(1)
        main.post { try { result = block() } catch (e: Throwable) { error = e } finally { done.countDown() } }
        if (!done.await(5, TimeUnit.SECONDS)) return null
        error?.let { throw it }
        return result
    }

    /** The lifecycle and saved state a ComposeView needs outside an activity: resumed until the preview goes. */
    internal class PreviewOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val saved = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry
        init { saved.performRestore(null); registry.currentState = Lifecycle.State.RESUMED }
        fun destroy() { registry.currentState = Lifecycle.State.DESTROYED }
    }
}
