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

package io.github.rejeb.flexui.notify

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.rejeb.flexui.core.notify.NotificationRules
import io.github.rejeb.flexui.core.settings.BadgeStyle
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens

/**
 * The [style]'s mark on an app icon of [iconSize] with [count] notifications, nothing for none; drawn in the
 * icon's box, partly outside it, as the prototype's `phone.css` draws them. [iconShape] gives Ring its outline.
 * Glow goes behind the icon ([behind] true), the others over it. TalkBack hears the count on the app instead.
 */
@Composable
fun BoxScope.Badge(style: BadgeStyle, count: Int, tokens: StyleTokens, iconSize: Dp = 52.dp, iconShape: Shape = CircleShape, behind: Boolean = false) {
    if (count <= 0 || (style == BadgeStyle.GLOW) != behind) return
    val colour = Color(tokens.badge)
    val board = tokens.style == Style.BOARD
    val tag = Modifier.testTag("badge-$style")
    // Big Board: square marks with a red glow. Ink: a ring of paper around the mark. Others: a soft dark edge.
    val ink = tokens.style == Style.INK
    val edge = if (ink) Color(tokens.background ?: tokens.surface) else Color(0x2E000000)
    val ring = if (ink) 2.dp else 0.dp
    val dotShape = if (board) RectangleShape else CircleShape
    val boardGlow = if (board) Modifier.shadow(6.dp, dotShape, clip = false, ambientColor = colour, spotColor = colour) else Modifier
    when (style) {
        BadgeStyle.DOT, BadgeStyle.PREVIEW -> Box(
            tag.align(Alignment.TopEnd).offset(3.dp, (-3).dp).size(if (style == BadgeStyle.DOT) 13.dp else 10.dp)
                .then(boardGlow).border(if (board) 0.dp else 2.dp, edge, dotShape).padding(if (board) 0.dp else 2.dp).background(colour, dotShape),
        )
        // Ink's paper ring sits outside the pill (the prototype's box-shadow), so the pill keeps its size and place.
        BadgeStyle.COUNT -> Box(
            tag.align(Alignment.TopEnd).offset(9.dp + ring, (-7).dp - ring).heightIn(min = 21.dp + ring * 2).widthIn(min = 21.dp + ring * 2)
                .then(boardGlow)
                .then(if (ink) Modifier.background(edge, RoundedCornerShape(11.dp + ring)).padding(ring) else Modifier)
                .background(colour, if (board) RectangleShape else RoundedCornerShape(11.dp)).padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(NotificationRules.badgeText(count).orEmpty(), color = Color(tokens.badgeInk), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        BadgeStyle.RING -> Box(
            tag.align(Alignment.Center).requiredSize(iconSize + 10.dp)
                .border(if (board) 2.dp else 2.5.dp, colour, iconShape),
        )
        BadgeStyle.GLOW -> Box(
            tag.align(Alignment.Center).requiredSize(iconSize * 1.7f)
                .background(Brush.radialGradient(0.45f to colour.copy(alpha = 0.62f), 1f to Color.Transparent), CircleShape),
        )
        BadgeStyle.BAR -> Box(
            tag.align(Alignment.BottomCenter).offset(y = 8.dp).fillMaxWidth(0.6f).height(4.dp)
                .then(boardGlow).background(colour, if (board) RectangleShape else RoundedCornerShape(2.dp)),
        )
    }
}
