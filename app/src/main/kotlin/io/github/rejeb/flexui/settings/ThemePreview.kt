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

import io.github.rejeb.flexui.core.settings.IconShape
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.home.composeShape
import io.github.rejeb.flexui.theme.FlexTheme
import io.github.rejeb.flexui.theme.LocalFlexTokens

/**
 * A small home screen in [style], as it would look on this phone now (its dark theme; for Tonal, the wallpaper's main
 * colour [seed]): the background, nine icons
 * in the theme's shape and the bottom row. Decoration only: TalkBack reads the card.
 */
@Composable
internal fun ThemePreview(style: Style, seed: Int?, modifier: Modifier = Modifier) {
    val dark = isSystemInDarkTheme()
    val tokens = remember(style, dark, seed) { Styles.tokens(style, dark, seed) }
    FlexTheme(tokens) { MiniHome(LocalFlexTokens.current, modifier) }
}

@Composable
private fun MiniHome(t: StyleTokens, modifier: Modifier) {
    val frame = if (t.squareCorners) RectangleShape else RoundedCornerShape(10.dp)
    val own = Styles.ownShape(t.style)
    val icon = composeShape(own)
    val accent = Color(t.accent)
    // No background of its own: the wallpaper shows (a gradient in the phone's accent stands in for it). Glass's accent
    // is white, so a deep vivid gradient stands in, as the prototype's Glass wallpapers (final review).
    val back = t.background?.let { Modifier.background(Color(it), frame) }
        ?: Modifier.background(
            Brush.verticalGradient(if (t.frosted) GLASS_WALL else listOf(accent, lerp(accent, Color.Black, 0.6f))), frame,
        )
    Box(
        modifier.size(width = 56.dp, height = 96.dp).then(back).border(1.dp, Color(t.line), frame)
            .clearAndSetSemantics { testTag = "themePreview" },
    ) {
        Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.width(18.dp).height(3.dp).background(Color(t.fg).copy(alpha = 0.7f)))
                repeat(3) { r ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        repeat(3) { c ->
                            if (own == IconShape.NONE) {
                                // No tiles (Big Board's own shape): bare glyphs, a small mark each.
                                Box(Modifier.size(11.dp), contentAlignment = Alignment.Center) {
                                    Box(Modifier.size(5.dp).background(if ((r + c) % 3 == 0) accent else Color(t.soft), CircleShape))
                                }
                            } else {
                                val tile = if ((r + c) % 3 == 0) accent else Color(t.surface3)
                                Box(Modifier.size(11.dp).background(tile, icon))
                            }
                        }
                    }
                }
            }
            // The bottom row: Ink's is an ink line round the paper, as its panel and cards.
            val row = if (t.squareCorners) RectangleShape else RoundedCornerShape(6.dp)
            Box(Modifier.fillMaxWidth().height(12.dp).then(if (t.style == Style.INK) Modifier.border(1.dp, Color(t.line), row) else Modifier.background(Color(t.surface2), row)))
        }
    }
}

/** Glass's stand-in wallpaper: the prototype's deep base (`FX.glassWall`, violet), dark enough for white. */
private val GLASS_WALL = listOf(Color.hsl(310f, 0.70f, 0.22f), Color.hsl(265f, 0.60f, 0.14f))
