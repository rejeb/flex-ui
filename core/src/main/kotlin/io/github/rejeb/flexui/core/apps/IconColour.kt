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

package io.github.rejeb.flexui.core.apps

import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object IconColour {
    /**
     * The main hue of an icon's pixels (ARGB), in degrees 0..360: the circular mean of the hues, weighted by
     * saturation. Transparent (alpha < 128) and greyish (saturation < 0.2) pixels don't count; null when fewer
     * than 5 % of the pixels count.
     */
    fun dominantHue(argb: IntArray): Float? {
        var x = 0.0
        var y = 0.0
        var counted = 0
        for (p in argb) {
            if ((p ushr 24) < 128) continue
            val r = (p shr 16 and 255) / 255.0
            val g = (p shr 8 and 255) / 255.0
            val b = (p and 255) / 255.0
            val mx = max(r, max(g, b))
            val mn = min(r, min(g, b))
            val d = mx - mn
            if (mx == 0.0) continue
            val s = d / mx
            if (s < 0.2) continue
            val h = when (mx) {
                r -> ((g - b) / d).mod(6.0)
                g -> (b - r) / d + 2
                else -> (r - g) / d + 4
            } * 60
            val rad = Math.toRadians(h)
            x += s * cos(rad)
            y += s * sin(rad)
            counted++
        }
        if (counted == 0 || counted * 20 < argb.size) return null
        return Math.toDegrees(atan2(y, x)).mod(360.0).toFloat()
    }

    /**
     * Big Board's glyph colour for an app whose icon has this main [hue] (see [dominantHue]): the prototype's
     * `color-mix(in srgb, app 45%, #E8F1FF)`, the app's colour being HSV(hue, 0.8, 0.95). Greyish icons (no hue)
     * take Big Board's soft text colour. Under None on a light place ([names], the names' colour there, is dark: Ink's
     * paper, a light layer), the app's colour is mixed with the names' instead, and greyish icons take the names'
     * colour: the pastel would vanish there (final review, plan 6).
     */
    fun boardTint(hue: Float?, names: Int? = null): Int {
        if (names != null && !isLight(names)) return hue?.let { mix(appColour(it), names, 45) } ?: names
        val board = Styles.tokens(Style.BOARD, true)
        hue ?: return board.soft
        return mix(appColour(hue), board.fg, 45)
    }

    /**
     * A style's bare glyph under None (owner, 2026-11-29): its own [glyph] colour, so Phone's, Tonal's, Ink's and
     * Glass's stay apart, as long as it reads (4.5:1) where it sits: against black where the [names] are light, against
     * white where they're dark; null names (the wallpaper) are white. One that wouldn't read moves towards the names'
     * colour, in 5 % steps, only as far as it must: a coloured glyph keeps its hue, Ink's black turns grey, not white.
     */
    fun bareGlyph(glyph: Int, names: Int?): Int {
        val text = names ?: WHITE
        val place = if (isLight(text)) BLACK else WHITE
        return (100 downTo 0 step 5).asSequence().map { mix(glyph, text, it) }.firstOrNull { contrast(it, place) >= READABLE } ?: text
    }

    /** WCAG's contrast ratio between two colours, 1 to 21. */
    fun contrast(a: Int, b: Int): Double {
        val (hi, lo) = luminance(a).let { la -> luminance(b).let { lb -> if (la > lb) la to lb else lb to la } }
        return (hi + 0.05) / (lo + 0.05)
    }

    /** Whether text in [argb] is light (relative luminance above 0.4): it sits on a dark place. */
    fun isLight(argb: Int): Boolean = luminance(argb) > 0.4

    /** WCAG's relative luminance, 0 (black) to 1 (white). */
    internal fun luminance(argb: Int): Double {
        fun lin(shift: Int): Double { val c = (argb shr shift and 255) / 255.0; return if (c <= 0.04045) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4) }
        return 0.2126 * lin(16) + 0.7152 * lin(8) + 0.0722 * lin(0)
    }

    /** An app's colour from its icon's main [hue]: HSV(hue, 0.8, 0.95); no main hue (a grey icon) → a neutral grey. */
    fun appColour(hue: Float?): Int = hue?.let { hsv(it, 0.8f, 0.95f) } ?: NEUTRAL

    /**
     * [a] at [percentA] % over [b], opaque, as CSS `color-mix(in srgb, …)`: whole numbers, rounding halves up, so the
     * mix doesn't depend on floating-point error.
     */
    fun mix(a: Int, b: Int, percentA: Int): Int {
        fun ch(shift: Int) = (percentA * (a shr shift and 255) + (100 - percentA) * (b shr shift and 255) + 50) / 100
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    private const val NEUTRAL = 0xFF8E8E93.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val BLACK = 0xFF000000.toInt()

    /** What a bare glyph, alone with no tile, must reach against its place: WCAG's 4.5:1. */
    private const val READABLE = 4.5

    private fun hsv(hue: Float, s: Float, v: Float): Int {
        val c = v * s
        val x = c * (1 - abs((hue / 60f).mod(2f) - 1))
        val m = v - c
        val (r, g, b) = when ((hue.mod(360f) / 60f).toInt()) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun ch(f: Float) = Math.round((f + m) * 255)
        return (0xFF shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
    }
}
