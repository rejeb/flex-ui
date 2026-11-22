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

package io.github.rejeb.flexui.settings

import org.junit.Assert.assertEquals
import androidx.compose.ui.graphics.Color
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * The settings screen has no wallpaper behind it (only the home screen shows it): in both themes, its text must read
 * on what is really drawn there.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsBackdropTest {
    @get:Rule val compose = createAndroidComposeRule<SettingsActivity>()

    @Test fun everyThemesTextReadsOnTheSettingsScreen() = Style.entries.forEach { style ->
        // Saved the way the settings screens save, without blocking the main thread: DataStore runs each change on
        // its caller's thread, so a blocked main thread would wait forever behind the screen's own first-run save.
        compose.runOnUiThread { compose.activity.viewModel.updateSettings { it.copy(style = style) } }
        compose.waitUntil(5_000) { compose.activity.viewModel.state.value.tokens.style == style }
        compose.waitForIdle()
        // The whole window as drawn, its background included.
        val window = compose.activity.window.decorView
        val shot = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { window.draw(Canvas(it)) } }
        // The left edge, outside every card: the screen's own backdrop.
        val back = overWhite(shot.getPixel(1, shot.height / 2))
        val text = Styles.tokens(style, false).fg
        assertTrue("$style: text ${hex(text)} on ${hex(back)}", contrast(text, back) >= 4.5)
    }

    private fun overWhite(argb: Int): Int {
        val a = (argb ushr 24) / 255.0
        fun ch(shift: Int) = ((argb shr shift and 0xFF) * a + 255 * (1 - a)).toInt()
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    private fun luminance(argb: Int): Double {
        fun ch(shift: Int) = (argb shr shift and 0xFF) / 255.0
        fun lin(c: Double) = if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        return 0.2126 * lin(ch(16)) + 0.7152 * lin(ch(8)) + 0.0722 * lin(ch(0))
    }

    private fun contrast(a: Int, b: Int): Double {
        val (la, lb) = luminance(a) to luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun hex(argb: Int) = "#%08X".format(argb)
}

/** What settings sit on: Glass's deep ink, never see-through; the other themes as before. */
class SettingsBackdropColourTest {
    @Test fun glassSettingsAreDeepInk() = assertEquals(Color(0xFF1A1033), settingsBackdrop(Styles.tokens(Style.GLASS, false)))
    @Test fun otherThemesAreUnchanged() = (Style.entries - Style.GLASS).forEach { s ->
        val t = Styles.tokens(s, false); assertEquals(Color(t.background ?: t.surface), settingsBackdrop(t))
    }
}
