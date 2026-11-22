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

package io.github.rejeb.flexui.panel

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.settings.settingsBackdrop
import org.junit.Assert.assertEquals
import org.junit.Test

/** Behind the panel, everywhere (home, apps, lock screen): a blend of the wallpaper's main colours, never see-through. */
class PanelBackdropTest {
    private val t = Styles.tokens(Style.PHONE, false)
    private val red = 0xFFD03030.toInt(); private val green = 0xFF30A050.toInt(); private val blue = 0xFF3050C0.toInt()

    @Test fun wallpaperColoursBlend() =
        assertEquals(Brush.linearGradient(listOf(Color(red), Color(green), Color(blue))), panelBackdrop(t, listOf(red, green, blue)))

    @Test fun oneColourIsSolid() = assertEquals(SolidColor(Color(red)), panelBackdrop(t, listOf(red)))

    // A half-transparent colour from Android would let the app (or the phone's menu closing) show through.
    @Test fun alwaysOpaque() =
        assertEquals(SolidColor(Color(red)), panelBackdrop(t, listOf(red and 0x80FFFFFF.toInt())))

    // No colours known (Android gave none, or a live wallpaper that doesn't say): the theme's own solid background.
    @Test fun unknownFallsBackToTheTheme() = Style.entries.forEach { s ->
        listOf(false, true).forEach { dark ->
            val tokens = Styles.tokens(s, dark)
            val b = panelBackdrop(tokens, null) as SolidColor
            assertEquals(settingsBackdrop(tokens).copy(alpha = 1f), b.value)
            assertEquals(b, panelBackdrop(tokens, emptyList()))
        }
    }
}
