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

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens

/** Ink's outlines: the prototype's 1.5 px black line. */
internal val INK_LINE = 1.5.dp

/** For Ink, a [INK_LINE] outline in the theme's line colour along [shape]; other themes unchanged. */
internal fun Modifier.inkEdge(t: StyleTokens, shape: Shape): Modifier =
    if (t.style == Style.INK) border(INK_LINE, Color(t.line), shape) else this

/** For Ink, the prototype's hard shadow: [shape] in near-black, drawn behind and moved [offset] right and down. */
internal fun Modifier.inkShadow(t: StyleTokens, shape: Shape, offset: Dp): Modifier =
    if (t.style != Style.INK) this else drawBehind {
        val o = offset.toPx()
        translate(o, o) { drawOutline(shape.createOutline(size, layoutDirection, this), INK_SHADOW) }
    }

/** Ink's corners (the prototype's 6 px, and 10 px for large surfaces); other themes keep [other]. */
internal fun inkCorners(t: StyleTokens, large: Boolean, other: Shape): Shape =
    if (t.style == Style.INK) RoundedCornerShape(if (large) 10.dp else 6.dp) else other

private val INK_SHADOW = Color(0xE6141414)
