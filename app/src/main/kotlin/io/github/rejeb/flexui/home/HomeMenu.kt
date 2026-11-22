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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.style.GlassTints
import io.github.rejeb.flexui.theme.inkCorners
import io.github.rejeb.flexui.theme.inkEdge
import io.github.rejeb.flexui.theme.inkShadow

/** Space kept between the menu and the screen's edges. */
private val EDGE = 12.dp

/**
 * The long-press menu on empty home space, as Android launchers have: Theme, Wallpaper (Android's own picker),
 * Arrange icons (the gaps close up, the order stays) and Home settings. It opens at the finger, its top-left corner there, moved in to stay on screen; the app popup's
 * card. A tap outside or Back closes it.
 */
@Composable
internal fun HomeMenu(menu: Layer.HomeMenu, state: HomeUiState, actions: HomeActions) {
    val t = state.tokens
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().testTag("homeMenuScrim").background(Color(0x33000000))
                .clickable(interactionSource = null, indication = null, onClickLabel = stringResource(R.string.picker_close), onClick = actions.onBack),
        )
        val edge = with(LocalDensity.current) { EDGE.roundToPx() }
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight
        // Measured once drawn; until then the finger's spot, clamped by the screen alone.
        var w by remember { mutableIntStateOf(0) }
        var h by remember { mutableIntStateOf(0) }
        val x = menu.x.toInt().coerceAtMost(screenW - w - edge).coerceAtLeast(edge)
        val y = menu.y.toInt().coerceAtMost(screenH - h - edge).coerceAtLeast(edge)
        val shape = inkCorners(t, large = false, if (t.squareCorners) RectangleShape else RoundedCornerShape(16.dp))
        Surface(
            Modifier.offset { IntOffset(x, y) }.width(220.dp).onSizeChanged { w = it.width; h = it.height }.testTag("homeMenu")
                .inkShadow(t, shape, 4.dp).inkEdge(t, shape),
            shape = shape,
            color = overlayBackground(t),
            border = if (t.frosted) BorderStroke(1.dp, Color(GlassTints.EDGE)) else null,
            contentColor = onOverlay(t),
            shadowElevation = 8.dp,
        ) {
            Column(Modifier.padding(vertical = 6.dp)) {
                MenuRow(stringResource(R.string.home_menu_theme)) { actions.onOpenSettings(SettingsScreen.THEME) }
                MenuRow(stringResource(R.string.home_menu_wallpaper), actions.onPickWallpaper)
                MenuRow(stringResource(R.string.home_menu_arrange), actions.onArrange)
                MenuRow(stringResource(R.string.home_menu_settings)) { actions.onOpenSettings(SettingsScreen.MAIN) }
            }
        }
    }
}

@Composable
private fun MenuRow(text: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
