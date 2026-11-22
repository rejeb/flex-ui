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

package io.github.rejeb.flexui.home

import io.github.rejeb.flexui.core.settings.AppKey
import android.view.WindowManager
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import io.github.rejeb.flexui.FlexApplication
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.theme.WindowBlur
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Glass blurs the wallpaper behind the home's window while the drawer, search or a popup is open, on Android 12+ when
 * the phone can blur. [WindowBlur.enabledForTest] stands in for Android's cross-window blur switch (Robolectric has none).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31])
class GlassBlurTest {
    @get:Rule val compose = createEmptyComposeRule()
    @After fun reset() { WindowBlur.enabledForTest = null }

    private fun glassHome(): ActivityScenario<HomeActivity> {
        (RuntimeEnvironment.getApplication() as FlexApplication).graph = FakeAppGraph(settings = FlexSettings(style = Style.GLASS))
        return ActivityScenario.launch(HomeActivity::class.java).also { sc -> compose.waitUntil(5_000) { style(sc) == Style.GLASS } }
    }
    private fun style(sc: ActivityScenario<HomeActivity>): Style { var s = Style.PHONE; sc.onActivity { s = it.viewModel.state.value.tokens.style }; return s }
    private fun blurred(sc: ActivityScenario<HomeActivity>): Boolean {
        var on = false; sc.onActivity { on = it.window.attributes.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND != 0 }; return on
    }
    /** Waits for the flag to become [on] (3 s at most) and says what it is then. */
    private fun waitBlur(sc: ActivityScenario<HomeActivity>, on: Boolean): Boolean { runCatching { compose.waitUntil(3_000) { blurred(sc) == on } }; return blurred(sc) }

    @Test fun searchBlursTheWallpaper() {
        WindowBlur.enabledForTest = true
        val sc = glassHome(); sc.onActivity { it.viewModel.push(Layer.Search) }
        assertEquals(true, waitBlur(sc, true))
        sc.onActivity { assertEquals(60, it.window.attributes.blurBehindRadius) }
    }

    @Test fun closingSearchClearsTheBlur() {
        WindowBlur.enabledForTest = true
        val sc = glassHome(); sc.onActivity { it.viewModel.push(Layer.Search) }
        assertEquals(true, waitBlur(sc, true))
        sc.onActivity { it.viewModel.pop() }
        assertEquals(false, waitBlur(sc, false))
    }

    @Test fun leavingGlassClearsTheBlur() {
        WindowBlur.enabledForTest = true
        val sc = glassHome(); sc.onActivity { it.viewModel.push(Layer.Search) }
        assertEquals(true, waitBlur(sc, true))
        sc.onActivity { it.viewModel.updateSettings { s -> s.copy(style = Style.PHONE) } }
        assertEquals(false, waitBlur(sc, false))
    }

    // Battery saver turned blur off while away: the next layer gets no blur (and its solid tint).
    @Test fun blurReadAgainOnResume() {
        WindowBlur.enabledForTest = true
        val sc = glassHome(); sc.onActivity { it.viewModel.push(Layer.Search) }
        assertEquals(true, waitBlur(sc, true))
        sc.onActivity { it.viewModel.pop() }
        assertEquals(false, waitBlur(sc, false))
        WindowBlur.enabledForTest = false
        sc.moveToState(Lifecycle.State.STARTED); sc.moveToState(Lifecycle.State.RESUMED)
        sc.onActivity { it.viewModel.push(Layer.Search) }
        compose.waitForIdle()
        assertFalse(waitBlur(sc, true))
    }

    // The shade's battery saver tile changes the blur without pausing the home: the next layer reads it again (final review).
    @Test fun blurReadAgainWhenALayerOpens() {
        WindowBlur.enabledForTest = true
        val sc = glassHome(); sc.onActivity { it.viewModel.push(Layer.Search) }
        assertEquals(true, waitBlur(sc, true))
        sc.onActivity { it.viewModel.pop() }
        assertEquals(false, waitBlur(sc, false))
        WindowBlur.enabledForTest = false
        sc.onActivity { it.viewModel.push(Layer.Search) }
        compose.waitForIdle()
        assertFalse(waitBlur(sc, true))
    }

    // A popup over the home has a solid card: nothing to blur. Over the drawer, the drawer keeps its blur.
    @Test fun popupOverTheHomeDoesNotBlur() {
        WindowBlur.enabledForTest = true
        val sc = glassHome(); sc.onActivity { it.viewModel.push(Layer.Popup(AppKey.of("a", "a.Main", 0))) }
        compose.waitForIdle()
        assertFalse(waitBlur(sc, true))
    }
    @Test fun popupOverSearchKeepsItsBlur() {
        WindowBlur.enabledForTest = true
        val sc = glassHome(); sc.onActivity { it.viewModel.push(Layer.Search); it.viewModel.push(Layer.Popup(AppKey.of("a", "a.Main", 0))) }
        assertEquals(true, waitBlur(sc, true))
    }

    @Config(sdk = [30])
    @Test fun noBlurBeforeAndroid12() {
        WindowBlur.enabledForTest = true
        val sc = glassHome(); sc.onActivity { it.viewModel.push(Layer.Search) }
        compose.waitForIdle()
        assertFalse(waitBlur(sc, true))
    }
}
