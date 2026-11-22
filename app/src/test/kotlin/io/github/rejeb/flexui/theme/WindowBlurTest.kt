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

import io.github.rejeb.flexui.core.home.Layers
import androidx.compose.ui.graphics.Color
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.GlassTints
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.home.overlayBackground
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** When Glass blurs the wallpaper behind the home's window, and how strong its layers' tint is (spec "Glass"). */
class WindowBlurTest {
    private val glass = Styles.tokens(Style.GLASS, false)

    private val popup = Layer.Popup(AppKey.of("a", "a.Main", 0))
    private fun open(vararg l: Layer) = Layers(l.toList())

    // Search shows the wallpaper: blurred while it's open, popups over it included. A popup over the home has a solid
    // card, so nothing to blur (final review).
    @Test fun blursWhileSearchIsOpen() =
        listOf(open(Layer.Search), open(Layer.Search, popup)).forEach { assertTrue("$it", blurBehindWanted(glass, it, canBlur = true)) }
    @Test fun neverBehindAPopupOverTheHomeThePanelOrSettings() =
        listOf(open(popup), open(Layer.Panel(null)), open(Layer.Settings(SettingsScreen.MAIN)), open()).forEach { assertFalse("$it", blurBehindWanted(glass, it, true)) }
    @Test fun onlyGlassBlurs() = Style.entries.filter { it != Style.GLASS }.forEach { assertFalse("$it", blurBehindWanted(Styles.tokens(it, false), open(Layer.Search), true)) }
    @Test fun noBlurWhenThePhoneCant() = assertFalse(blurBehindWanted(glass, open(Layer.Search), canBlur = false))
    // Under Glass's search the home isn't drawn, blur or not; never in the other themes.
    @Test fun theHomeHidesUnderGlassSearch() {
        assertTrue(frostedLayerOpen(glass, open(Layer.Search, popup))); assertTrue(frostedLayerOpen(glass, open(Layer.Search)))
        assertFalse(frostedLayerOpen(glass, open(popup))); assertFalse(frostedLayerOpen(Styles.tokens(Style.PHONE, false), open(Layer.Search)))
    }
    @Test fun layersAreSolidWithoutBlur() {
        assertEquals(Color(GlassTints.LAYER), overlayBackground(glass, canBlur = true))
        assertEquals(Color(GlassTints.LAYER_SOLID), overlayBackground(glass, canBlur = false))
    }
    // The other themes' layers don't depend on the blur.
    @Test fun otherLayersIgnoreTheBlur() = Style.entries.filter { it != Style.GLASS }.forEach {
        val t = Styles.tokens(it, false); assertEquals("$it", overlayBackground(t, canBlur = false), overlayBackground(t, canBlur = true))
    }
}
