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

import io.github.rejeb.flexui.core.settings.IconStyle
import io.github.rejeb.flexui.core.style.Styles
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.settings.BadgeStyle
import io.github.rejeb.flexui.core.settings.CardStyle
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.notify.ListenerState
import io.github.rejeb.flexui.notify.NotificationAccess

/** Notifications: the access status, then the badge and card styles, each with a small picture of how it looks. */
@Composable
internal fun NotificationSettings(state: HomeUiState, onChange: ((FlexSettings) -> FlexSettings) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier.verticalScroll(rememberScrollState())) {
        if (state.listener == ListenerState.CONNECTED) {
            SettingsGroup(null) {
                NavRow(stringResource(R.string.notify_access), stringResource(R.string.notify_access_on), false) { NotificationAccess.open(context) }
            }
        } else {
            NotificationAccessCard(state.listener)
        }
        BadgeAndCardGroups(state, onChange)
    }
}

/** The badge style and the card style, each with its picture. Also the walkthrough's Notifications step. */
@Composable
internal fun BadgeAndCardGroups(state: HomeUiState, onChange: ((FlexSettings) -> FlexSettings) -> Unit) {
    val s = state.settings
    SettingsGroup(stringResource(R.string.badges_title)) {
        BadgeStyle.entries.forEach { b ->
            val (name, note) = b.names
            ChoiceRow(stringResource(name), stringResource(note), s.badge == b, trailing = { BadgePreview(b, state.tokens, Styles.shapeFor(s), boardTile = Styles.iconStyleFor(s) == IconStyle.BOARD) }) { onChange { it.copy(badge = b) } }
        }
    }
    SettingsGroup(stringResource(R.string.cards_title)) {
        CardStyle.entries.forEach { c ->
            val (name, note) = c.names
            ChoiceRow(stringResource(name), stringResource(note), s.cards == c, trailing = { CardsPreview(c) }) { onChange { it.copy(cards = c) } }
        }
    }
}

/**
 * Why there are no notifications, and the Android screen that fixes it: notification access, or the battery
 * settings when the phone stopped the listener. Nothing while the listener runs. The panel shows it too.
 */
@Composable
internal fun NotificationAccessCard(listener: ListenerState, modifier: Modifier = Modifier) {
    if (listener == ListenerState.CONNECTED) return
    val context = LocalContext.current
    val stopped = listener == ListenerState.STOPPED
    Card(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.padding(16.dp)) {
            if (stopped) {
                Text(stringResource(R.string.notify_stopped_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.notify_stopped_body), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium)
                NotificationAccess.batteryHint()?.let { Text(stringResource(it), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium) }
                Button(onClick = { NotificationAccess.openBatterySettings(context) }, Modifier.padding(top = 12.dp)) {
                    Text(stringResource(R.string.notify_stopped_open))
                }
            } else {
                Text(stringResource(R.string.notify_access_needed), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { NotificationAccess.open(context) }, Modifier.padding(top = 12.dp)) {
                    Text(stringResource(R.string.notify_access_allow))
                }
            }
        }
    }
}

/** The style's name and its one-line note, as in the prototype. */
private val BadgeStyle.names: Pair<Int, Int>
    get() = when (this) {
        BadgeStyle.DOT -> R.string.badge_dot to R.string.badge_dot_note
        BadgeStyle.COUNT -> R.string.badge_count to R.string.badge_count_note
        BadgeStyle.RING -> R.string.badge_ring to R.string.badge_ring_note
        BadgeStyle.GLOW -> R.string.badge_glow to R.string.badge_glow_note
        BadgeStyle.BAR -> R.string.badge_bar to R.string.badge_bar_note
        BadgeStyle.PREVIEW -> R.string.badge_preview to R.string.badge_preview_note
    }

private val CardStyle.names: Pair<Int, Int>
    get() = when (this) {
        CardStyle.COMPACT -> R.string.cards_compact to R.string.cards_compact_note
        CardStyle.BUBBLES -> R.string.cards_bubbles to R.string.cards_bubbles_note
        CardStyle.STACKED -> R.string.cards_stacked to R.string.cards_stacked_note
        CardStyle.MINIMAL -> R.string.cards_minimal to R.string.cards_minimal_note
        CardStyle.STACKS -> R.string.cards_stacks to R.string.cards_stacks_note
    }

@get:StringRes
val CardStyle.label: Int get() = names.first
