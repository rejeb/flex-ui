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

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.privacy.AssistantStatus
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.home.openedFrom
import io.github.rejeb.flexui.core.settings.PanelLayout
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.notify.ListenerState

/**
 * Flex UI's settings start screen: its title with [onClose]'s ×, the "set as home app" card when needed, then one row
 * per screen.
 */
@Composable
fun SettingsMain(
    state: HomeUiState,
    isDefault: Boolean,
    onSetAsHome: () -> Unit,
    onOpen: (SettingsScreen) -> Unit,
    modifier: Modifier = Modifier,
    selected: SettingsScreen? = null,
    onClose: (() -> Unit)? = null,
) {
    LazyColumn(modifier.fillMaxWidth().testTag("settingsList")) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.settings_title),
                    Modifier.weight(1f).padding(vertical = 24.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                )
                if (onClose != null) CloseButton(onClose)
            }
        }
        if (!isDefault) {
            item {
                Card(onClick = onSetAsHome, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.set_as_home_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.set_as_home_body), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        items(SettingsScreen.entries.filter { it != SettingsScreen.MAIN && it.openedFrom == SettingsScreen.MAIN }) { screen ->
            NavRow(stringResource(screen.label), subtitle(screen, state), selected == screen) { onOpen(screen) }
        }
    }
}

/** What each row says about its screen now, as in the prototype. */
@Composable
private fun subtitle(screen: SettingsScreen, state: HomeUiState): String {
    val s = state.settings
    return when (screen) {
        SettingsScreen.MAIN -> ""
        SettingsScreen.HOME -> stringResource(R.string.settings_home_sub)
        SettingsScreen.PANEL -> stringResource(R.string.settings_panel_sub, stringResource(s.panelLayout.label))
        SettingsScreen.NOTIFICATIONS -> stringResource(
            when (state.listener) {
                ListenerState.NO_ACCESS -> R.string.settings_notifications_no_access
                ListenerState.STOPPED -> R.string.settings_notifications_stopped
                ListenerState.CONNECTED -> R.string.settings_notifications_sub
            },
        )
        SettingsScreen.PRIVACY -> stringResource(
            when {
                !s.noAssistant -> R.string.settings_privacy_off
                else -> when (state.assistant?.state) {
                    AssistantStatus.State.DONE -> R.string.settings_privacy_active
                    AssistantStatus.State.PENDING -> R.string.settings_privacy_pending
                    AssistantStatus.State.BROKEN -> R.string.settings_privacy_broken
                    else -> R.string.settings_privacy_on
                }
            },
        )
        SettingsScreen.THEME -> stringResource(s.style.label)
        SettingsScreen.ABOUT -> stringResource(R.string.settings_about_sub)
        SettingsScreen.INFO, SettingsScreen.ICONS -> ""
    }
}

@get:StringRes
val SettingsScreen.label: Int
    get() = when (this) {
        SettingsScreen.MAIN -> R.string.settings_title
        SettingsScreen.HOME -> R.string.screen_home
        SettingsScreen.PANEL -> R.string.screen_panel
        SettingsScreen.NOTIFICATIONS -> R.string.screen_notifications
        SettingsScreen.PRIVACY -> R.string.screen_privacy
        SettingsScreen.THEME -> R.string.screen_theme
        SettingsScreen.ABOUT -> R.string.screen_about
        SettingsScreen.INFO -> R.string.screen_info
        SettingsScreen.ICONS -> R.string.screen_icons
    }

@get:StringRes
val Style.label: Int
    get() = when (this) {
        Style.PHONE -> R.string.style_phone
        Style.BOARD -> R.string.style_board
        Style.TONAL -> R.string.style_tonal
        Style.INK -> R.string.style_ink
        Style.GLASS -> R.string.style_glass
    }

@get:StringRes
val PanelLayout.label: Int
    get() = when (this) {
        PanelLayout.TILES -> R.string.layout_tiles
        PanelLayout.LIST -> R.string.layout_list
        PanelLayout.SPLIT -> R.string.layout_split
        PanelLayout.SIDES -> R.string.layout_sides
    }
