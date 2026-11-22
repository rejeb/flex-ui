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

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.info.InfoLine
import io.github.rejeb.flexui.core.info.InfoValue
import io.github.rejeb.flexui.info.InfoGlyphs

private const val SEPARATOR = " · "
private val GLYPH = 15.dp
private val GLYPH_GAP = 4.dp

/** How many entries of the line (the date counts as one) fit in [widthPx], as [InfoLineView] shows them. */
@Composable
fun infoFit(date: String, info: List<InfoValue>, style: TextStyle, widthPx: Float): Int {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val width = { text: String -> measurer.measure(text, style, maxLines = 1, softWrap = false).size.width.toFloat() }
    val glyph = with(density) { GLYPH.toPx() }
    val gap = with(density) { GLYPH_GAP.toPx() }
    val widths = listOf(width(date)) + info.map { v ->
        val moon = v.item == InfoItem.MOON
        (if (v.glyph != null) glyph + (if (moon) 0f else gap) else 0f) + (if (moon) 0f else width(v.text))
    }
    return InfoLine.fit(widths, width(SEPARATOR), widthPx) { info[it - 1].long }
}

/**
 * The line under the time: [date], then the items of [info] in order, joined by " · ", on one line. Only whole items
 * that fit show ([InfoLine.fit]); a long last item (an event, a song) is cut short with "…". The moon shows only its
 * picture, named for TalkBack.
 */
@Composable
fun InfoLineView(date: String, info: List<InfoValue>, style: TextStyle, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val count = infoFit(date, info, style, constraints.maxWidth.toFloat())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(date, Modifier.testTag("infoText"), style = style, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            info.take((count - 1).coerceAtLeast(0)).forEachIndexed { i, v ->
                Text(SEPARATOR, Modifier.testTag("infoDot").clearAndSetSemantics {}, style = style, maxLines = 1, softWrap = false)
                val moon = v.item == InfoItem.MOON
                v.glyph?.let {
                    Icon(InfoGlyphs[it], contentDescription = if (moon) v.text else null, Modifier.size(GLYPH), tint = style.color)
                    if (!moon) Spacer(Modifier.width(GLYPH_GAP))
                }
                if (!moon) {
                    val cut = if (i == count - 2 && v.long) Modifier.weight(1f, fill = false) else Modifier
                    Text(v.text, cut.testTag("infoText"), style = style, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
