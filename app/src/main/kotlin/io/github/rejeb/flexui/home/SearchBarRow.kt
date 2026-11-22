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

import androidx.compose.ui.graphics.Shadow
import io.github.rejeb.flexui.theme.INK_LINE
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens

/** The "Search apps" bar at the bottom. It searches app names only, on the phone. */
@Composable
internal fun SearchBarRow(t: StyleTokens, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val (shape, background, text) = when (t.style) {
        Style.BOARD -> Triple(RectangleShape, Color(t.surface2), Color(t.soft))
        Style.TONAL -> Triple(CircleShape, Color(0xE0FFFFFF), Color(0xFF3C4043))
        Style.INK -> Triple(RoundedCornerShape(6.dp), Color.Transparent, Color(t.fg))
        Style.GLASS -> Triple(CircleShape, Color(0x33FFFFFF), Color.White)
        Style.PHONE -> Triple(CircleShape, Color(t.surface3), Color(t.soft))
    }
    val border = when (t.style) {
        Style.BOARD -> Modifier.border(1.dp, Color(t.line), shape)
        Style.INK -> Modifier.border(INK_LINE, Color(t.line), shape)
        Style.GLASS -> Modifier.border(1.dp, Color(0x47FFFFFF), shape)
        else -> Modifier
    }
    Row(
        modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 8.dp).height(48.dp).testTag("searchBar")
            .clip(shape).background(background).then(border).clickable(onClick = onClick).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SearchGlyph(text)
        Text(stringResource(R.string.home_search), color = text, style = MaterialTheme.typography.bodyMedium.copy(shadow = searchTextShadow(t)))
    }
}

@Composable
internal fun SearchGlyph(colour: Color) {
    Canvas(Modifier.size(18.dp)) {
        val w = 2.dp.toPx()
        val r = size.minDimension * 0.3f
        val c = Offset(size.width * 0.42f, size.height * 0.42f)
        drawCircle(colour, r, c, style = Stroke(w))
        drawLine(colour, c + Offset(r * 0.72f, r * 0.72f), Offset(size.width * 0.92f, size.height * 0.92f), w)
    }
}

/**
 * The search text's shadow: Glass's pill is see-through over the wallpaper, so its text takes the names' shadow
 * ([labelStyle]) and reads on a light one; the other themes' pills are their own colour, no shadow.
 */
internal fun searchTextShadow(t: StyleTokens): Shadow? = if (t.frosted) Shadow(Color(0x73000000), Offset(0f, 1f), 3f) else null
