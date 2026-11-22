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

import io.github.rejeb.flexui.theme.INK_LINE
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens

private val DOCK_ICON = 56.dp

/** The bottom row: its apps' icons without names, evenly spread; nothing when the phone has none of them. */
@Composable
internal fun Dock(state: HomeUiState, actions: HomeActions, modifier: Modifier = Modifier) {
    if (state.dock.isEmpty()) return
    Row(
        modifier.testTag("dock").fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).dockLook(state.tokens).padding(horizontal = 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        state.dock.forEach { entry ->
            Box(Modifier.weight(1f).testTag("dockApp"), contentAlignment = Alignment.Center) {
                AppCell(entry, state, actions.onLaunch, actions.onPopup, label = false, iconSize = DOCK_ICON)
            }
        }
    }
}

/**
 * The prototype's dock per theme: Big Board's framed panel; Tonal's white pill; Ink's black line above it; Glass's frosted
 * pill with a white edge; Phone's sits straight on the wallpaper.
 */
private fun Modifier.dockLook(t: StyleTokens): Modifier = this then when (t.style) {
    Style.BOARD -> Modifier.background(Color(0xD9020A18)).border(1.dp, Color(t.line))
    Style.TONAL -> Modifier.background(Color(0x3DFFFFFF), RoundedCornerShape(30.dp))
    Style.INK -> Modifier.drawBehind { drawRect(Color(t.line), size = size.copy(height = INK_LINE.toPx())) }
    Style.GLASS -> Modifier.background(Color(0x2EFFFFFF), RoundedCornerShape(32.dp)).border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(32.dp))
    Style.PHONE -> Modifier
}
