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

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.BoardGridGeometry
import io.github.rejeb.flexui.core.style.StyleTokens

private val GRID_LINE = Color(BoardGridGeometry.LINE)

/**
 * Big Board's backdrop lines ([BoardGridGeometry]), drawn behind the content (over a background set before it);
 * nothing for Phone. Flex UI's own full screens use it; the home screen shows the wallpaper instead.
 */
fun Modifier.boardGrid(t: StyleTokens): Modifier = if (t.style != Style.BOARD) this else testTag("boardGrid").drawBehind {
    val line = BoardGridGeometry.LINE_DP.dp.toPx()
    BoardGridGeometry.lines(size.width, BoardGridGeometry.ACROSS_DP.dp.toPx()).forEach { drawRect(GRID_LINE, Offset(it, 0f), Size(line, size.height)) }
    BoardGridGeometry.lines(size.height, BoardGridGeometry.DOWN_DP.dp.toPx()).forEach { drawRect(GRID_LINE, Offset(0f, it), Size(size.width, line)) }
}
