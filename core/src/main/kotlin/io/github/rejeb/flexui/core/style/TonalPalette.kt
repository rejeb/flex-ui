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

package io.github.rejeb.flexui.core.style

import io.github.rejeb.flexui.core.settings.Style
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Tonal's colours: the prototype's `FX.tonal`, a Material-like palette from one seed colour (the wallpaper's main one), in HSL. */
object TonalPalette {
    fun from(seedArgb: Int, dark: Boolean): StyleTokens {
        val (h, s) = hsl(seedArgb)
        val c = s.coerceIn(18, 60) // greys still get a tint, neons get tamed
        // Dark mirrors the light lightness values (12% → 88%, 96% → 4%, ...).
        fun tone(sat: Double, light: Int) = hslToArgb(h, (c * sat).roundToInt(), if (dark) 100 - light else light)
        return StyleTokens(
            style = Style.TONAL,
            usesPhoneColours = false,
            dark = dark,
            fg = tone(0.35, 12),
            soft = tone(0.3, 30),
            dim = tone(0.25, 42),
            accent = tone(1.0, 38),
            accentInk = if (dark) tone(0.35, 88) else WHITE,
            // The prototype's fixed red, in both themes.
            badge = 0xFFD93025.toInt(),
            badgeInk = WHITE,
            surface = tone(0.8, 96),
            surface2 = tone(0.9, 90),
            surface3 = tone(1.0, 83),
            line = tone(0.5, 78),
            background = null,
            displayFont = FontId.ROBOTO_FLEX,
            bodyFont = FontId.ROBOTO_FLEX,
            labelFont = FontId.ROBOTO_FLEX,
            titleScale = 1f,
            squareCorners = false,
        )
    }

    private const val WHITE = 0xFFFFFFFF.toInt()

    /** Hue in degrees and saturation in percent, both rounded, as the prototype's `hexToHsl`. */
    private fun hsl(argb: Int): Pair<Int, Int> {
        val r = (argb shr 16 and 255) / 255.0
        val g = (argb shr 8 and 255) / 255.0
        val b = (argb and 255) / 255.0
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        val l = (mx + mn) / 2
        if (mx == mn) return 0 to 0
        val d = mx - mn
        val s = if (l > 0.5) d / (2 - mx - mn) else d / (mx + mn)
        val h = when (mx) {
            r -> (g - b) / d + (if (g < b) 6 else 0)
            g -> (b - r) / d + 2
            else -> (r - g) / d + 4
        } * 60
        return Math.round(h).toInt() to Math.round(s * 100).toInt()
    }

    /** CSS `hsl(h s% l%)`, opaque, each channel rounded as a browser does. */
    private fun hslToArgb(h: Int, s: Int, l: Int): Int {
        val sf = s / 100.0
        val lf = l / 100.0
        val c = (1 - abs(2 * lf - 1)) * sf
        val hh = (h % 360 + 360) % 360
        val x = c * (1 - abs((hh / 60.0) % 2 - 1))
        val m = lf - c / 2
        val (r, g, b) = when (hh / 60) {
            0 -> Triple(c, x, 0.0)
            1 -> Triple(x, c, 0.0)
            2 -> Triple(0.0, c, x)
            3 -> Triple(0.0, x, c)
            4 -> Triple(x, 0.0, c)
            else -> Triple(c, 0.0, x)
        }
        fun ch(v: Double) = Math.round((v + m) * 255).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
    }
}
