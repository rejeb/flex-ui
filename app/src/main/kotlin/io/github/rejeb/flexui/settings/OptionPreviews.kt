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

import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.theme.LocalFlexTokens
import io.github.rejeb.flexui.theme.INK_LINE
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.settings.BadgeStyle
import io.github.rejeb.flexui.core.settings.CardStyle
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.home.BoardTile
import io.github.rejeb.flexui.home.composeShape
import io.github.rejeb.flexui.notify.Badge

/*
 * The small picture at the end of each notification option in the settings, the prototype's "Shapes" look
 * (docs/ui-prototype, Lab › Notifications). Pictures only: the row is the button and says the option's name, so each
 * preview clears its semantics (a Count preview must not make TalkBack say "3").
 */

/**
 * The badge [style] as the home screen draws it: an empty icon tile in the icons' [shape] and the theme's look with the real badge
 * for 3 notifications, at half the home screen's size, and a line under it for the app's name (a longer, stronger
 * one for Preview, which puts the latest message there).
 */
@Composable
internal fun BadgePreview(
    style: BadgeStyle, tokens: StyleTokens, iconShape: IconShape, modifier: Modifier = Modifier,
    /** Big Board's icon style is worn: its tile, under any theme (the home's icons follow the style, not the theme). */
    boardTile: Boolean = tokens.style == Style.BOARD,
) {
    val shape = composeShape(iconShape)
    val c = MaterialTheme.colorScheme
    Column(
        modifier.testTag("preview-badge-$style").clearAndSetSemantics {}.width(58.dp).padding(top = 5.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(HOME_ICON / 2), contentAlignment = Alignment.Center) {
            // The home screen's icon and badge at full size, then halved, so every offset and size matches it.
            Box(Modifier.requiredSize(HOME_ICON).graphicsLayer { scaleX = 0.5f; scaleY = 0.5f }) {
                Badge(style, 3, tokens, HOME_ICON, shape, behind = true)
                EmptyTile(tokens, shape, boardTile, Modifier.matchParentSize())
                Badge(style, 3, tokens, HOME_ICON, shape)
            }
        }
        val preview = style == BadgeStyle.PREVIEW
        Box(
            Modifier.padding(top = if (style == BadgeStyle.BAR) 8.dp else 5.dp).size(if (preview) 50.dp else 26.dp, 3.dp)
                .background(if (preview) c.onSurface else c.onSurfaceVariant, RoundedCornerShape(2.dp)),
        )
    }
}

/**
 * An icon tile with no app in it: Big Board's tile when its icon style is worn ([boardTile]), in its own colours as on
 * the home; else Ink's an ink outline (its look draws lines, not fills), or the icon shape filled with the theme's
 * container colour.
 */
@Composable
private fun EmptyTile(tokens: StyleTokens, shape: Shape, boardTile: Boolean, modifier: Modifier) {
    when {
        boardTile -> BoardTile(Styles.tokens(Style.BOARD, false), shape, modifier)
        tokens.style == Style.INK -> Box(modifier.border(INK_LINE, Color(tokens.line), shape))
        else -> Box(modifier.clip(shape).background(MaterialTheme.colorScheme.primaryContainer))
    }
}

/** The card [style]'s layout drawn small in a piece of panel: cards, icons and lines in the theme's colours. */
@Composable
internal fun CardsPreview(style: CardStyle, modifier: Modifier = Modifier) {
    val frame = MaterialTheme.shapes.extraSmall
    val c = MaterialTheme.colorScheme
    Column(
        modifier.testTag("preview-cards-$style").clearAndSetSemantics {}.size(66.dp, 46.dp).clip(frame)
            .background(c.surface).border(1.dp, c.outlineVariant, frame).padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        when (style) {
            CardStyle.COMPACT -> repeat(2) {
                Row(Modifier.fillMaxWidth().card(3.dp).padding(3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Dot(6.dp, c.primary, CircleShape)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { Line(0.5f, title()); Line(0.85f, c.onSurfaceVariant) }
                    Cross(c.onSurfaceVariant)
                }
            }
            CardStyle.BUBBLES -> listOf(0.6f, 0.45f).forEach { w ->
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Dot(8.dp, c.primaryContainer, CircleShape)
                    // The real bubble's corner: small at the top start, next to the sender.
                    Column(
                        Modifier.weight(1f).background(c.surfaceContainerHighest, RoundedCornerShape(1.5.dp, 5.dp, 5.dp, 5.dp)).padding(horizontal = 4.dp, vertical = 3.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) { Line(w, title()); Line(w + 0.25f, c.onSurfaceVariant) }
                }
            }
            CardStyle.STACKED -> Column(Modifier.fillMaxWidth().card(3.dp).padding(3.dp), verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                Header(0.4f)
                Line(0.7f, title()); Line(0.9f, c.onSurfaceVariant); Line(0.28f, c.primary)
            }
            CardStyle.MINIMAL -> listOf(0.3f to 0.75f, 0.22f to 0.85f, 0.34f to 0.65f, 0.25f to 0.8f).forEachIndexed { i, (who, what) ->
                val divider = c.outlineVariant
                Row(
                    Modifier.fillMaxWidth().height(6.dp).drawBehind {
                        // A hairline in the middle of the gap under each row but the last.
                        if (i < 3) drawLine(divider, Offset(0f, size.height + 1.5.dp.toPx()), Offset(size.width, size.height + 1.5.dp.toPx()), 1.dp.toPx())
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(Modifier.width(14.dp)) { Line(who / 0.34f, title()) }
                    Box(Modifier.weight(1f)) { Line(what, c.onSurfaceVariant) }
                    Box(Modifier.width(5.dp)) { Line(1f, c.onSurfaceVariant) }
                }
            }
            CardStyle.STACKS -> Box(Modifier.fillMaxWidth().padding(start = 1.dp, end = 1.dp, bottom = 8.dp)) {
                // The two cards behind peek out under the front one only, so nothing shows through it.
                listOf(1 to 0.8f, 2 to 0.5f).forEach { (i, a) ->
                    Box(
                        Modifier.align(Alignment.BottomCenter).offset(y = 4.dp * i).padding(horizontal = 4.dp * i).fillMaxWidth().height(4.dp).alpha(a)
                            .background(c.surfaceContainerHighest, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp)),
                    )
                }
                Column(Modifier.fillMaxWidth().card(5.dp, stacked = true).padding(3.dp), verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    Header(0.35f)
                    Line(0.65f, title()); Line(0.88f, c.onSurfaceVariant)
                }
            }
        }
    }
}

/** The size of an app icon on the home screen (`AppCell`'s default). */
private val HOME_ICON = 52.dp

/**
 * A card's surface, as `Cards.kt` draws it, with a corner scaled down from its 12 dp: filled a step up; Ink's an ink
 * outline round the paper, its stacked front card ([stacked]) filled with its surface inside the outline.
 */
@Composable
private fun Modifier.card(corner: Dp, stacked: Boolean = false): Modifier {
    val t = LocalFlexTokens.current
    val shape = RoundedCornerShape(corner)
    return when {
        t.style != Style.INK -> background(MaterialTheme.colorScheme.surfaceContainerHighest, shape)
        stacked -> background(Color(t.surface), shape).border(1.dp, Color(t.line), shape)
        else -> border(1.dp, Color(t.line), shape)
    }
}

@Composable
private fun title(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)

/** A line of text: [fraction] of the width, 3 dp high. */
@Composable
private fun Line(fraction: Float, colour: Color) {
    Box(Modifier.fillMaxWidth(fraction.coerceAtMost(1f)).height(3.dp).background(colour, RoundedCornerShape(2.dp)))
}

@Composable
private fun Dot(size: Dp, colour: Color, shape: Shape) {
    Box(Modifier.size(size).background(colour, shape))
}

/** A card's header: the app's square icon and its name. */
@Composable
private fun ColumnScope.Header(name: Float) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Dot(5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(1.5.dp))
        Box(Modifier.weight(1f)) { Line(name, title()) }
    }
}

/** A card's × in the top end corner. */
@Composable
private fun RowScope.Cross(colour: Color) {
    Canvas(Modifier.align(Alignment.Top).size(4.dp)) {
        val w = 1.dp.toPx()
        drawLine(colour, Offset.Zero, Offset(size.width, size.height), w, StrokeCap.Round)
        drawLine(colour, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
    }
}
