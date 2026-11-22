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

package io.github.rejeb.flexui.home

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.isSystemInDarkTheme
import io.github.rejeb.flexui.theme.phoneTokens
import io.github.rejeb.flexui.core.settings.theme
import io.github.rejeb.flexui.core.settings.IconStyle
import androidx.compose.ui.graphics.toArgb
import io.github.rejeb.flexui.theme.LocalFlexTokens
import androidx.compose.foundation.Image
import io.github.rejeb.flexui.core.settings.Style
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import io.github.rejeb.flexui.apps.IconRepository
import io.github.rejeb.flexui.apps.ShapePaths
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.notify.Badge
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.core.style.Styles
import kotlin.math.roundToInt

/** Where icons come from; null (tests, previews) leaves the icon area empty. */
val LocalIconRepository = staticCompositionLocalOf<IconRepository?> { null }

/** The Compose outline of an icon shape, for tiles, badges and previews (same radii as [ShapePaths]). */
fun composeShape(shape: IconShape): Shape = when (shape) {
    IconShape.CIRCLE -> CircleShape
    IconShape.SQUIRCLE -> RoundedCornerShape(32)
    IconShape.SQUARE -> RectangleShape
    // No border to draw: what goes round a None icon (the ring badge, the badge preview) is a circle, as in the prototype.
    IconShape.NONE -> CircleShape
}

/**
 * The theme whose colours a style's icons take ([IconStyle.theme]), null for Normal and Big Board's (drawn as its tile):
 * Phone's are the phone's own (Material You, its dark mode [dark]) — [flex] when Phone is the theme — the others fixed.
 */
@Composable
private fun themedTokens(style: IconStyle, flex: StyleTokens, dark: Boolean): StyleTokens? = when (style) {
    IconStyle.NORMAL, IconStyle.BOARD -> null
    IconStyle.PHONE -> if (flex.style == Style.PHONE) flex else phoneTokens(dark)
    // Ink's worn under another theme: its tokens without the paper, so its tile takes the paper (ThemedIcons.look).
    IconStyle.INK -> Styles.tokens(Style.INK, dark).let { if (flex.style == Style.INK) it else it.copy(background = null) }
    IconStyle.TONAL, IconStyle.GLASS -> Styles.tokens(requireNotNull(style.theme), dark)
}

/**
 * An app's icon in the shape and style picked for the theme (its own by default), with its notification badge: Normal,
 * the app's own; Big Board's, its glyph on the prototype's tile; Phone's, Tonal's, Ink's and Glass's, a glyph on a tile
 * in that theme's look. Any theme can wear any style (owner, 2026-11-28).
 */
@Composable
fun AppIcon(
    entry: AppEntry, size: Dp, settings: FlexSettings, tokens: StyleTokens, modifier: Modifier = Modifier, badge: Int = 0,
    /**
     * The colour of the names where the icon sits (a layer's text); null on the home background: Big Board's grid and
     * Ink's paper are known ([onWall]), a photo wallpaper isn't. Under None it keeps every style readable there.
     */
    bareGlyph: Color? = null,
) {
    val repo = LocalIconRepository.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val shape = Styles.shapeFor(settings)
    val style = Styles.iconStyleFor(settings)
    val tile = style == IconStyle.BOARD
    // A glyph on a tile in a theme's look; the tokens are part of the icon's cache key. Before Android 13 (no
    // single-colour layers) the glyph is the app's drawing lifted off its background, as Big Board's always was.
    val themed = themedTokens(style, LocalFlexTokens.current, isSystemInDarkTheme())
    val names = bareGlyph?.toArgb() ?: if (tokens.background != null) onWall(tokens).toArgb() else null
    val icon by produceState<ImageBitmap?>(null, repo, entry.key, shape, px, tile, themed, names) {
        value = repo?.icon(entry.key, shape, px, tile, themed, names)
    }
    Box(modifier.size(size)) {
        Badge(settings.badge, badge, tokens, size, composeShape(shape), behind = true)
        // Big Board's tile goes with its icons' shape; under None its glyphs stand on their own.
        if (tile && shape != IconShape.NONE) BoardTile(Styles.tokens(Style.BOARD, false), composeShape(shape), Modifier.matchParentSize())
        icon?.let {
            // A style's bare glyph on the wallpaper: the names' shadow under it, as under the names.
            if (themed != null && shape == IconShape.NONE && names == null) {
                Image(it, null, Modifier.matchParentSize().offset(y = 1.dp), colorFilter = ColorFilter.tint(GLYPH_SHADOW))
            }
            Image(it, contentDescription = null, modifier = Modifier.matchParentSize())
        }
        Badge(settings.badge, badge, tokens, size, composeShape(shape))
    }
}

/**
 * Big Board's icon tile, the prototype's `.ic` for Board: the panel colour, a thin blue outline
 * (rgba(47,140,255,.75)) and a faint blue glow inside it (rgba(47,140,255,.18), about a fifth of the icon).
 */
@Composable
internal fun BoardTile(t: StyleTokens, shape: Shape, modifier: Modifier) {
    Box(
        modifier.testTag("iconTile").clip(shape).background(Color(t.surface))
            .drawWithCache {
                // The glow: one-pixel outlines further and further in, each fainter, like the CSS inset shadow.
                val glow = size.minDimension * 0.2f
                val steps = glow.roundToInt().coerceAtLeast(1)
                val step = glow / steps
                val rings = List(steps) { i ->
                    val inset = i * step + step / 2
                    Triple(inset, shape.createOutline(Size(size.width - 2 * inset, size.height - 2 * inset), layoutDirection, this), TILE_GLOW.copy(alpha = TILE_GLOW.alpha * (1f - i.toFloat() / steps)))
                }
                val stroke = Stroke(step)
                onDrawBehind { rings.forEach { (inset, outline, colour) -> translate(inset, inset) { drawOutline(outline, colour, style = stroke) } } }
            }
            .border(1.dp, TILE_LINE, shape),
    )
}

private val TILE_LINE = Color(0xBF2F8CFF)
/** The names' shadow colour over the wallpaper ([labelStyle]). */
private val GLYPH_SHADOW = Color(0x73000000)
private val TILE_GLOW = Color(0x2E2F8CFF)
