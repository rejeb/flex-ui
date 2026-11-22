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

import android.app.Activity
import android.os.Looper
import androidx.compose.ui.platform.ComposeView
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.home.HomeUiState
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/**
 * The picker's surface is a window with no activity behind it, so nothing above the preview gives Compose a lifecycle.
 * A plain Activity (not a ComponentActivity) is the same: the preview must bring its own, at its top view.
 */
@RunWith(RobolectricTestRunner::class)
class PreviewViewTest {
    @Test fun drawsInAWindowWithoutLifecycle() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val state = HomeUiState(settings = FlexSettings(style = Style.BOARD), tokens = Styles.tokens(Style.BOARD, false))
        val root = ComposePreviewRenderer.previewView(activity, state, null, 0L, 1080, 2400, 300, 667, ComposePreviewRenderer.PreviewOwner())
        activity.setContentView(root)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue((root.getChildAt(0) as ComposeView).childCount > 0)
    }
}
