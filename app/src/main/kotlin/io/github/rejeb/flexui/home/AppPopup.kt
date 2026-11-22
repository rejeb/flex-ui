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

import io.github.rejeb.flexui.core.style.GlassTints
import androidx.compose.foundation.BorderStroke
import io.github.rejeb.flexui.theme.inkShadow
import io.github.rejeb.flexui.theme.inkEdge
import io.github.rejeb.flexui.theme.inkCorners
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.notify.CompactCard
import io.github.rejeb.flexui.notify.ListenerState

/**
 * An app's popup (long press or right-click): its notifications, its shortcuts while Flex UI is the default home
 * app, the bottom row, App info and Uninstall. A centred card, also on large screens; a tap outside or Back closes it.
 */
@Composable
internal fun AppPopup(key: AppKey, state: HomeUiState, actions: HomeActions) {
    val entry = state.apps.firstOrNull { it.key == key } ?: return
    val t = state.tokens
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().background(Color(0x66000000))
                .clickable(interactionSource = null, indication = null, onClickLabel = stringResource(R.string.picker_close), onClick = actions.onBack),
        )
        // Ink: an outline and a hard shadow (the prototype's).
        val shape = inkCorners(t, large = true, if (t.squareCorners) RectangleShape else RoundedCornerShape(24.dp))
        Surface(
            Modifier.align(Alignment.Center).padding(24.dp).widthIn(max = 360.dp).fillMaxWidth().testTag("appPopup")
                .inkShadow(t, shape, 6.dp).inkEdge(t, shape),
            shape = shape,
            // Glass: the strong tint, blur or not: what the card covers is in this window, never blurred; the white
            // edge of its surfaces, as the panel card's.
            color = overlayBackground(t),
            border = if (t.frosted) BorderStroke(1.dp, Color(GlassTints.EDGE)) else null,
            contentColor = onOverlay(t),
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppIcon(entry, 40.dp, state.settings, t, bareGlyph = onOverlay(t))
                    Text(entry.label, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                // The app's notifications, newest first; nothing at all without notification access.
                if (state.listener == ListenerState.CONNECTED) {
                    HorizontalDivider()
                    val mine = state.notifications.filter { it.app == key.packageName && it.userId == key.userId }
                    if (mine.isEmpty()) {
                        Text(stringResource(R.string.notify_none), Modifier.padding(horizontal = 20.dp, vertical = 14.dp), style = MaterialTheme.typography.bodyMedium)
                    } else {
                        val now = remember(mine) { System.currentTimeMillis() }
                        mine.forEach { n -> CompactCard(n, now, actions.onOpenNotification, { keys -> keys.forEach(actions.onDismissNotification) }) }
                    }
                }
                if (state.shortcuts.isNotEmpty()) {
                    HorizontalDivider()
                    state.shortcuts.forEach { s -> PopupRow((s.shortLabel ?: s.longLabel)?.toString().orEmpty()) { actions.onShortcut(s) } }
                }
                HorizontalDivider()
                PopupRow(stringResource(R.string.popup_app_info)) { actions.onAppInfo(key) }
                PopupRow(stringResource(R.string.popup_uninstall)) { actions.onUninstall(key) }
            }
        }
    }
}

@Composable
private fun PopupRow(text: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
        Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
