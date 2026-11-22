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

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens

/** The home's bar icons: light over the wallpaper and on Big Board's near-black; dark on Ink's light paper, always. */
internal fun homeBarsLight(t: StyleTokens): Boolean = t.style != Style.INK

/**
 * The home's bars: edge to edge, both clear (the home draws over the wallpaper), with light icons ([lightIcons]) or dark
 * ones. Android's edge-to-edge re-applies its first call's style on each configuration change the home handles itself,
 * so the home calls this again after each one.
 */
internal fun ComponentActivity.homeBars(lightIcons: Boolean) {
    val style = if (lightIcons) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    enableEdgeToEdge(style, style)
}

/**
 * Settings' bars: Android's own edge-to-edge styles (a clear status bar; a navigation bar clear with gestures, backed
 * by Android behind three buttons) with the theme's light or dark in place of the phone's: [dark] (true = light icons)
 * is read each time Android applies them, configuration changes included.
 */
internal fun ComponentActivity.settingsBars(dark: () -> Boolean) = enableEdgeToEdge(
    SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark() },
    SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark() },
)

// androidx.activity's own navigation-bar backings for enableEdgeToEdge().
private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
