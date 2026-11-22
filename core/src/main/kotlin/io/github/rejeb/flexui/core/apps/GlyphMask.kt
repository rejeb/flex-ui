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

import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * For apps without Android's single-colour glyph: the icon's drawing lifted off its own background, as an alpha
 * mask Big Board tints like a glyph. The background is the most common colour around the icon's edge.
 */
object GlyphMask {
    /** Colour distance (RGB, 0..441) at which a pixel starts to count as drawing, and where it fully does. */
    private const val NEAR = 32.0
    private const val FAR = 192.0
    /** Less drawing than this share of the icon: nothing to lift (a plain square, a logo in the background's colour). */
    private const val MIN_COVERAGE = 0.02

    /**
     * One alpha (0..255) per pixel of the [size]² icon [argb]; null when there is no drawing to lift. [plain]: also
     * null without a plain background to lift it from ([PLAIN_SHARE], as [lift]) — a photo, a gradient.
     */
    fun alpha(argb: IntArray, size: Int, plain: Boolean = false): IntArray? =
        background(argb, size, if (plain) PLAIN_SHARE else 0.0)?.let { maskOff(argb, it) }

    /** [alpha] against a known background colour [bg]. */
    private fun maskOff(argb: IntArray, bg: Int): IntArray? {
        var opaque = 0
        var drawn = 0
        val out = IntArray(argb.size) { i ->
            val p = argb[i]
            val a = p ushr 24
            if (a < 16) return@IntArray 0
            opaque++
            val t = ((distance(p, bg) - NEAR) / (FAR - NEAR)).coerceIn(0.0, 1.0)
            (t * a).roundToInt().also { if (it >= 128) drawn++ }
        }
        return if (opaque == 0 || drawn < opaque * MIN_COVERAGE) null else out
    }

    /**
     * The drawing lifted off its background in its own colours (for the None shape), one ARGB per pixel; null when
     * there is nothing to lift, or no plain background to lift it from (a photo, a gradient: [PLAIN_SHARE]). A white
     * drawing on a coloured background (a chat bubble) takes the background's colour instead, so it doesn't vanish
     * on a light wallpaper; its soft edges, white blended into the background, count as white.
     *
     * [onDark]: the names' colour where the icon sits, when that place is known to be dark (Big Board's grid, a dark
     * layer). There a white drawing stays white, and a dark one (its mean luminance under [DARK_DRAWING]: below 3:1
     * against black) takes the names' colour, so neither vanishes (final review, plan 6).
     */
    fun lift(argb: IntArray, size: Int, onDark: Int? = null): IntArray? {
        val bg = background(argb, size, PLAIN_SHARE) ?: return null
        val mask = maskOff(argb, bg) ?: return null
        var drawn = 0
        var white = 0
        var light = 0.0
        for (i in argb.indices) if (mask[i] >= 128) { drawn++; light += IconColour.luminance(argb[i]); if (isWhiteOver(argb[i], bg)) white++ }
        return when {
            onDark != null && light / drawn < DARK_DRAWING -> IntArray(argb.size) { i -> (mask[i] shl 24) or (onDark and 0xFFFFFF) }
            onDark == null && !isLight(bg) && white >= drawn * LIGHT_SHARE -> IntArray(argb.size) { i -> (mask[i] shl 24) or (bg and 0xFFFFFF) }
            else -> ownColours(argb, size, mask, bg)
        }
    }

    /**
     * The drawing in its own colours. A soft edge pixel is the background blended into the drawing: it takes the
     * colour of the most drawn pixel next to it, at the share of it the blend holds (no light halo on dark wallpapers).
     */
    private fun ownColours(argb: IntArray, size: Int, mask: IntArray, bg: Int): IntArray = IntArray(argb.size) { i ->
        val m = mask[i]
        if (m == 0 || m >= FULL) return@IntArray (m shl 24) or (argb[i] and 0xFFFFFF)
        val x = i % size; val y = i / size
        var best = -1
        for (dy in -1..1) for (dx in -1..1) {
            val nx = x + dx; val ny = y + dy
            if (nx !in 0 until size || ny !in 0 until size) continue
            val j = ny * size + nx
            if (mask[j] >= FULL && (best < 0 || mask[j] > mask[best])) best = j
        }
        if (best < 0) return@IntArray (m shl 24) or (argb[i] and 0xFFFFFF)
        val full = argb[best]
        // The share of the drawing's colour in this pixel: its offset from the background along the drawing's.
        var dot = 0.0; var len = 0.0
        for (s in intArrayOf(16, 8, 0)) {
            val b = bg shr s and 255
            val d = (full shr s and 255) - b
            dot += ((argb[i] shr s and 255) - b) * d; len += d * d
        }
        val share = if (len == 0.0) 1.0 else (dot / len).coerceIn(0.0, 1.0)
        ((share * (argb[i] ushr 24)).roundToInt() shl 24) or (full and 0xFFFFFF)
    }

    /** A pixel this drawn (alpha) is the drawing itself, not a soft edge. */
    private const val FULL = 250

    /** A drawing darker than this (mean relative luminance) can't be seen on a dark place: under 3:1 against black. */
    private const val DARK_DRAWING = 0.1

    /** Share of the drawn pixels that must be white for the drawing to count as a white one. */
    private const val LIGHT_SHARE = 0.9
    /** Share of the edge the background's colour must cover to count as plain (a gradient spreads over many). */
    private const val PLAIN_SHARE = 0.6
    /** A channel within this of 255 can't show white over it; it only has to stay about as bright. */
    private const val ROOM = 48
    private fun isLight(p: Int) = (p shr 16 and 255) >= 0xD0 && (p shr 8 and 255) >= 0xD0 && (p and 255) >= 0xD0

    /** Whether [p] is white laid over [bg], wholly or partly (an anti-aliased edge): every channel the same way up. */
    private fun isWhiteOver(p: Int, bg: Int): Boolean {
        var lo = 1.0
        var hi = 0.0
        var judged = false
        for (s in intArrayOf(16, 8, 0)) {
            val b = bg shr s and 255
            val v = p shr s and 255
            if (255 - b < ROOM) { if (v < b - ROOM / 2) return false; continue }
            val f = (v - b).toDouble() / (255 - b)
            lo = minOf(lo, f); hi = maxOf(hi, f); judged = true
        }
        return judged && lo >= 0.2 && hi - lo <= 0.15
    }

    /**
     * The most common colour (to 4 bits a channel) of the opaque pixels in the outer eighth of each side; null when
     * there are none, or when it covers less than [minShare] of them.
     */
    private fun background(argb: IntArray, size: Int, minShare: Double): Int? {
        val ring = (size / 8).coerceAtLeast(1)
        val counts = HashMap<Int, Int>()
        val sample = HashMap<Int, Int>()
        for (y in 0 until size) for (x in 0 until size) {
            if (x >= ring && x < size - ring && y >= ring && y < size - ring) continue
            val p = argb[y * size + x]
            if ((p ushr 24) < 128) continue
            val q = (p shr 4 and 0x0F0F0F)
            counts.merge(q, 1, Int::plus)
            sample.putIfAbsent(q, p)
        }
        val top = counts.maxByOrNull { it.value } ?: return null
        return if (top.value < counts.values.sum() * minShare) null else sample[top.key]
    }

    private fun distance(a: Int, b: Int): Double {
        val dr = (a shr 16 and 255) - (b shr 16 and 255)
        val dg = (a shr 8 and 255) - (b shr 8 and 255)
        val db = (a and 255) - (b and 255)
        return sqrt((dr * dr + dg * dg + db * db).toDouble())
    }
}
