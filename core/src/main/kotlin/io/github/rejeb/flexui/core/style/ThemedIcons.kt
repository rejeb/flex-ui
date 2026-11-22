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

import io.github.rejeb.flexui.core.apps.IconColour
import io.github.rejeb.flexui.core.settings.Style

/**
 * A themed icon's tile: [fill] empty is none, one colour solid, two the 155° gradient from the first to the second;
 * the [glyph]'s colour; and an [outline] colour, or none.
 */
data class ThemedLook(val fill: List<Int>, val glyph: Int, val outline: Int?)

/** Each theme's icon style as a tile, from the app's main hue (spec "Themed icons", the prototype's `.ic` rules); worn under any theme. */
/**
 * What a theme's icon look reads from the theme: its [style] and the few theme colours it uses ([fill], [glyph],
 * [line]; null when it uses none). The icon cache keys on this, so changes the look never reads (a Tonal seed, dark
 * mode under Glass) keep the drawn icons.
 */
data class ThemedKey(val style: Style, val fill: Int? = null, val glyph: Int? = null, val line: Int? = null)

object ThemedIcons {
    /** [t]'s look's key: Phone's surface and accent, Ink's ink and line (and its paper when worn off it), Big Board's panel. */
    fun keyOf(t: StyleTokens): ThemedKey = when (t.style) {
        Style.PHONE -> ThemedKey(t.style, fill = t.surface3, glyph = t.accent)
        Style.INK -> ThemedKey(t.style, fill = if (t.background == null) t.surface else null, glyph = t.fg, line = t.line)
        Style.BOARD -> ThemedKey(t.style, fill = t.surface)
        Style.TONAL, Style.GLASS -> ThemedKey(t.style)
    }

    fun look(t: StyleTokens, hue: Float?): ThemedLook = look(keyOf(t), hue)

    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val BLACK = 0xFF000000.toInt()

    fun look(k: ThemedKey, hue: Float?): ThemedLook {
        val app = IconColour.appColour(hue)
        return when (k.style) {
            Style.PHONE -> ThemedLook(listOf(requireNotNull(k.fill)), requireNotNull(k.glyph), null)
            Style.TONAL -> ThemedLook(listOf(IconColour.mix(app, WHITE, 26)), IconColour.mix(app, BLACK, 72), null)
            // Off its paper (worn under another theme: Ink's tokens without a background), the tile takes Ink's paper
            // surface, so the black outline and glyph never sit on a dark background (final review, plan 6).
            Style.INK -> ThemedLook(listOfNotNull(k.fill), requireNotNull(k.glyph), k.line)
            Style.GLASS -> ThemedLook(listOf(IconColour.mix(app, WHITE, 70), app), WHITE, null)
            // Big Board's style is drawn as its own tile (outline and glow) by the app; its colours, for completeness.
            Style.BOARD -> ThemedLook(listOf(requireNotNull(k.fill)), IconColour.boardTint(hue), null)
        }
    }
}
