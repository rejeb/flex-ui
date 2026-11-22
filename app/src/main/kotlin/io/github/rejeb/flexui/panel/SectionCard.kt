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

package io.github.rejeb.flexui.panel

import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.theme.inkEdge
import io.github.rejeb.flexui.theme.inkCorners
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.settings.PanelSection
import io.github.rejeb.flexui.home.AppIcon
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.notify.Cards
import io.github.rejeb.flexui.notify.ListenerState
import io.github.rejeb.flexui.settings.NotificationAccessCard

/**
 * One panel section, tagged `section-<NAME>`: its title over its content ([mode] says how controls lay out). Notifications shows the cards in the chosen style with Clear all, or why it
 * can't (no access, or the phone stopped the listener). The other sections' contents come with their own tasks.
 */
/** How a section lays out: tiles with names (Tiles), rows (List), or icon-only tiles (Split's left, Two sides' right). */
enum class SectionMode { GRID, ROWS, ICONS }

@Composable
internal fun SectionCard(section: PanelSection, state: HomeUiState, actions: HomeActions, modifier: Modifier = Modifier, mode: SectionMode = SectionMode.GRID) {
    // As in the prototype, only Notifications has a title; toggles and brightness carry their own look.
    val tagged = modifier.testTag("section-${section.name}")
    when (section) {
        PanelSection.TOGGLES -> return TogglesSection(state.tokens, mode, tagged, onClosePanel = actions.onClosePanel, onAllTiles = actions.onAllTiles)
        PanelSection.BRIGHTNESS -> return BrightnessSection(state.tokens, tagged)
        PanelSection.MEDIA -> return PanelCard(state, tagged) { MediaSection(state) }
        PanelSection.NEXT_EVENT -> return PanelCard(state, tagged) { NextEventSection(state.tokens) }
        PanelSection.NOTIFICATIONS -> Unit
    }
    val t = state.tokens
    Column(
        modifier.fillMaxWidth().testTag("section-${section.name}")
            .sectionLook(t)
            .padding(vertical = 12.dp),
    ) {
        val cards = section == PanelSection.NOTIFICATIONS && state.listener == ListenerState.CONNECTED
        Row(Modifier.padding(start = 16.dp, end = 8.dp).heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(section.label), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
            if (cards && state.notifications.isNotEmpty()) {
                TextButton(onClick = { state.notifications.forEach { actions.onDismissNotification(it.key) } }) { Text(stringResource(R.string.notify_clear_all)) }
            }
        }
        when {
            section != PanelSection.NOTIFICATIONS -> Unit
            !cards -> NotificationAccessCard(state.listener)
            else -> {
                val apps = remember(state.apps) { state.apps.associateBy { it.key.packageName to it.key.userId } }
                Cards(
                    state.settings.cards, state.notifications, actions.onOpenNotification, { keys -> keys.forEach(actions.onDismissNotification) },
                    Modifier.padding(horizontal = 8.dp),
                    appName = { n -> apps[n.app to n.userId]?.label },
                    icon = { n, size -> apps[n.app to n.userId]?.let { AppIcon(it, size, state.settings, t, bareGlyph = Color(t.fg)) } },
                )
            }
        }
    }
}

/** A section's card: a step above the panel, as the prototype's sections. */
@Composable
private fun PanelCard(state: HomeUiState, modifier: Modifier, content: @Composable () -> Unit) {
    val t = state.tokens
    Box(
        modifier.fillMaxWidth().sectionLook(t)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) { content() }
}

@get:StringRes
val PanelSection.label: Int
    get() = when (this) {
        PanelSection.TOGGLES -> R.string.section_toggles
        PanelSection.BRIGHTNESS -> R.string.section_brightness_volume
        PanelSection.MEDIA -> R.string.section_media
        PanelSection.NOTIFICATIONS -> R.string.section_notifications
        PanelSection.NEXT_EVENT -> R.string.section_next_event
    }

/** A panel section's card: filled a step above the panel; Ink's outlined instead, not filled. */
internal fun Modifier.sectionLook(t: StyleTokens): Modifier {
    val shape = inkCorners(t, large = false, if (t.squareCorners) RectangleShape else RoundedCornerShape(20.dp))
    return if (t.style == Style.INK) inkEdge(t, shape) else background(Color(t.surface2), shape)
}
