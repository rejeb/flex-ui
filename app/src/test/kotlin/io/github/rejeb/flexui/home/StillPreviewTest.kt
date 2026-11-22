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

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.theme.FlexTheme
import io.github.rejeb.flexui.theme.LocalStillPreview
import io.github.rejeb.flexui.theme.rememberNow
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** The home screen frozen for Wallpaper & style's preview: a fixed time, a steady cursor, nothing listening. */
@RunWith(RobolectricTestRunner::class)
class StillPreviewTest {
    @get:Rule val compose = createComposeRule()
    private val app = RuntimeEnvironment.getApplication()
    private val at = Calendar.getInstance().apply { clear(); set(2026, Calendar.NOVEMBER, 21, 13, 5) }.timeInMillis

    @Test fun stillTimeIsFixed() {
        var seen = 0L
        compose.setContent { CompositionLocalProvider(LocalStillPreview provides at) { seen = rememberNow() } }
        compose.waitForIdle()
        assertEquals(at, seen)
    }

    @Test fun stillRegistersNoClockReceiver() {
        val before = shadowOf(app).registeredReceivers.size
        compose.setContent { CompositionLocalProvider(LocalStillPreview provides at) { rememberNow() } }
        compose.waitForIdle()
        assertEquals(before, shadowOf(app).registeredReceivers.size)
    }

    // Big Board's cursor is still shown in the preview (steady: Compose's tests pause infinite animations, so the
    // "no animation" half is a code-review check).
    @Test fun stillCursorIsShown() {
        val t = Styles.tokens(Style.BOARD, false)
        compose.setContent { CompositionLocalProvider(LocalStillPreview provides at) { FlexTheme(t) { Glance(t, at) } } }
        compose.onNodeWithTag("glanceCursor", useUnmergedTree = true).assertExists()
    }
}
