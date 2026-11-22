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

import io.github.rejeb.flexui.core.settings.IconStyle
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.settings.Style

/**
 * The themes' tokens. Big Board's colours are the owner's Tiling Blue palette (their site and IntelliJ theme); Tonal's
 * come from the wallpaper's main colour ([TonalPalette]); Ink is black ink on light paper, always light.
 */
object Styles {
    /** Tonal's seed when Android gives no wallpaper colour (some live wallpapers, a failed read): the prototype's blue. */
    const val DEFAULT_SEED: Int = 0xFF3A6EA5.toInt()

    /**
     * @param phoneDark whether the phone uses its dark theme now.
     * @param wallpaperSeed the wallpaper's main colour; only Tonal reads it.
     */
    fun tokens(style: Style, phoneDark: Boolean, wallpaperSeed: Int? = null): StyleTokens = when (style) {
        Style.PHONE -> if (phoneDark) phoneDarkTokens else phoneLightTokens
        Style.BOARD -> board
        Style.TONAL -> TonalPalette.from(wallpaperSeed ?: DEFAULT_SEED, phoneDark)
        Style.INK -> ink
        Style.GLASS -> glass
    }

    /** The theme's own icon shape, where it starts until another is picked for it. Big Board's glyphs: no border. */
    fun ownShape(style: Style): IconShape = when (style) {
        Style.PHONE -> IconShape.CIRCLE
        Style.BOARD -> IconShape.NONE
        Style.TONAL -> IconShape.SQUIRCLE
        Style.INK -> IconShape.NONE
        Style.GLASS -> IconShape.CIRCLE
    }

    /** The shape icons are drawn in: the one picked for the theme in use, else the theme's own. */
    fun shapeFor(s: FlexSettings): IconShape = s.iconShapes[s.style] ?: ownShape(s.style)

    /** The theme's own icon style, where it starts until another is picked for it: Big Board's tiles, else Normal. */
    fun ownIconStyle(style: Style): IconStyle = if (style == Style.BOARD) IconStyle.BOARD else IconStyle.NORMAL

    /** The style icons are drawn in: the one picked for the theme in use, else the theme's own. */
    fun iconStyleFor(s: FlexSettings): IconStyle = s.iconStyles[s.style] ?: ownIconStyle(s.style)

    private fun c(rgb: Long): Int = rgb.toInt()

    /** White at [alpha] (0 to 1), rounded as the prototype's rgba(255,255,255,a). */
    private fun white(alpha: Double): Int = (Math.round(alpha * 255).toInt() shl 24) or 0xFFFFFF

    // Big Board: the Tiling Blue palette, verbatim; calm like the IntelliJ theme (one font, square tiles). Always dark.
    private val board = StyleTokens(
        style = Style.BOARD, usesPhoneColours = false, dark = true,
        fg = c(0xFFE8F1FF), soft = c(0xFFA9C4EA), dim = c(0xFF6C86B0), accent = c(0xFFFF3B3B), accentInk = c(0xFF00040C),
        badge = c(0xFFFF3B3B), badgeInk = c(0xFF00040C),
        surface = c(0xFF020A18), surface2 = c(0xFF041430), surface3 = c(0xFF0B2147), line = c(0xFF2F8CFF),
        background = c(0xFF00040C),
        displayFont = FontId.PLEX_MONO, bodyFont = FontId.PLEX_MONO, labelFont = FontId.PLEX_MONO, titleScale = 1f,
        squareCorners = true,
    )

    // Ink: the prototype's paper and ink; always light, whatever the phone's dark mode. Its home shows the paper
    // wallpaper ([InkPaper]); `background` is what Flex UI's own full screens sit on. The accent and dim are a little
    // darker than the prototype's (#D6452A, #77736B), so small text reaches 4.5:1 on the paper and both surfaces; the
    // badge keeps the prototype's red.
    private val ink = StyleTokens(
        style = Style.INK, usesPhoneColours = false, dark = false,
        fg = c(0xFF141414), soft = c(0xFF3D3B37), dim = c(0xFF6B6760), accent = c(0xFFB93B24), accentInk = c(0xFFFFFFFF),
        badge = c(0xFFD6452A), badgeInk = c(0xFFFFFFFF),
        surface = c(0xFFFBFAF6), surface2 = c(0xFFEBE7DD), surface3 = c(0xFFDCD6C8), line = c(0xFF141414),
        background = c(0xFFF4F1EA),
        displayFont = FontId.SPACE_GROTESK, bodyFont = FontId.SPACE_GROTESK, labelFont = FontId.SPACE_GROTESK, titleScale = 1.1f,
        squareCorners = false,
    )

    // Glass: the wallpaper behind frosted see-through surfaces, white text; always dark.
    private val glass = StyleTokens(
        style = Style.GLASS, usesPhoneColours = false, dark = true,
        fg = c(0xFFFFFFFF), soft = white(0.84), dim = white(0.62), accent = c(0xFFFFFFFF), accentInk = c(0xFF1A1033),
        badge = c(0xFFFF4D7D), badgeInk = c(0xFFFFFFFF),
        surface = white(0.16), surface2 = white(0.24), surface3 = white(0.34), line = white(0.28),
        background = null,
        displayFont = FontId.MANROPE, bodyFont = FontId.MANROPE, labelFont = FontId.MANROPE, titleScale = 1f,
        squareCorners = false, frosted = true,
    )

    // Phone: Material 3's baseline colours (onSurface, onSurfaceVariant, outline, primary, onPrimary, error, onError,
    // surface, surfaceContainer, surfaceContainerHighest, outlineVariant); :app swaps in the phone's own on Android 12+.
    private val phoneLightTokens = StyleTokens(
        style = Style.PHONE, usesPhoneColours = true, dark = false,
        fg = c(0xFF1D1B20), soft = c(0xFF49454F), dim = c(0xFF79747E), accent = c(0xFF6750A4), accentInk = c(0xFFFFFFFF),
        badge = c(0xFFB3261E), badgeInk = c(0xFFFFFFFF), // error, onError
        surface = c(0xFFFEF7FF), surface2 = c(0xFFF3EDF7), surface3 = c(0xFFE6E0E9), line = c(0xFFCAC4D0),
        background = null,
        displayFont = FontId.SYSTEM, bodyFont = FontId.SYSTEM, labelFont = FontId.SYSTEM, titleScale = 1f,
        squareCorners = false,
    )
    private val phoneDarkTokens = phoneLightTokens.copy(
        dark = true,
        fg = c(0xFFE6E0E9), soft = c(0xFFCAC4D0), dim = c(0xFF938F99), accent = c(0xFFD0BCFF), accentInk = c(0xFF381E72),
        badge = c(0xFFF2B8B5), badgeInk = c(0xFF601410),
        surface = c(0xFF141218), surface2 = c(0xFF211F26), surface3 = c(0xFF36343B), line = c(0xFF49454F),
    )
}
