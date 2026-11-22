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

package io.github.rejeb.flexui.theme

import android.content.Context
import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.Layers
import io.github.rejeb.flexui.core.style.StyleTokens

/**
 * Glass's search is open (popups over them included): they show the wallpaper through their tint, so the
 * home, drawn in the same window and never blurred by Android, isn't drawn under them (final review).
 */
fun frostedLayerOpen(t: StyleTokens, layers: Layers): Boolean =
    t.frosted && layers.stack.any { it == Layer.Search }

/**
 * Whether Android should blur the wallpaper behind the home's window: while Glass's search is open
 * ([frostedLayerOpen]) and the phone [canBlur]. A popup over the home has a solid card, and the panel and settings
 * opaque backdrops: nothing to blur.
 */
fun blurBehindWanted(t: StyleTokens, layers: Layers, canBlur: Boolean): Boolean = canBlur && frostedLayerOpen(t, layers)

/** Whether the home's window blurs behind it now: read once, by HomeActivity, so the window and the layers' tint agree. */
val LocalCanBlur = compositionLocalOf { false }

/** Android's blur behind a window (Android 12+), on when the phone allows it: battery saver and some phones turn it off. */
internal object WindowBlur {
    /** The blur's radius, in px (spec "Glass"). */
    const val RADIUS = 60

    /** Tests: stands in for Android's cross-window blur switch (Robolectric has none); null reads Android's. */
    @VisibleForTesting
    var enabledForTest: Boolean? = null

    fun canBlur(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (enabledForTest ?: (context.getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled == true))

    /** Turns the blur behind [window] on, with [RADIUS], or off (one attributes update each way); nothing before Android 12. */
    fun apply(window: Window, on: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (on) {
            window.attributes = window.attributes.also {
                it.flags = it.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                it.blurBehindRadius = RADIUS
            }
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        }
    }
}

/**
 * Whether this phone can blur behind a window now, read again on each return and whenever [key] changes (HomeActivity
 * passes the top layer): battery saver, from the shade, changes it without pausing the home.
 */
@Composable
fun rememberCanBlur(key: Any?): Boolean {
    val context = LocalContext.current
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(context) { resumes++; onPauseOrDispose {} }
    return remember(context, key, resumes) { WindowBlur.canBlur(context) }
}
