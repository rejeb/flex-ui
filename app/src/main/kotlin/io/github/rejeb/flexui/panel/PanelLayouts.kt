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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.theme.rememberNow
import io.github.rejeb.flexui.core.home.PanelSide
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.panel.PanelRules
import io.github.rejeb.flexui.core.settings.PanelLayout
import io.github.rejeb.flexui.core.settings.PanelSection
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The panel's inside, tagged `panel-<LAYOUT>`, as the prototype's `panel.js` lays it out:
 * - Tiles: the time and date, then every section, controls as tiles.
 * - List: the same, controls as rows.
 * - Split: controls on the left, media, notifications and the next event on the right.
 * - Two sides: the left half is a notification centre (date and time over the notifications), the right half
 *   the controls, each with a line pointing to the other half.
 * With nothing to show, it says so and offers Customize.
 */
@Composable
internal fun PanelContent(state: HomeUiState, side: PanelSide?, actions: HomeActions, allTiles: Boolean = false) {
    val layout = state.settings.panelLayout
    val half = panelHalf(layout, side)
    val shown = panelSections(state, side)
    val sections = @Composable { list: List<PanelSection>, mode: SectionMode -> list.forEach { SectionCard(it, state, actions, mode = mode) } }
    Column(
        Modifier.testTag("panel-${layout.name}").verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            half == PanelSide.LEFT -> NotificationCentreHeader()
            half == null -> PanelHeader { actions.onOpenSettings(SettingsScreen.PANEL) }
        }
        when {
            allTiles -> AllTiles(state, actions)
            shown.isEmpty() -> EmptyPanel { actions.onOpenSettings(SettingsScreen.PANEL) }
            layout == PanelLayout.SPLIT -> {
                val (controls, rest) = PanelRules.split(shown)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (controls.isNotEmpty()) Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { sections(controls, SectionMode.ICONS) }
                    if (rest.isNotEmpty()) Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { sections(rest, SectionMode.GRID) }
                }
            }
            else -> sections(shown, if (layout == PanelLayout.LIST) SectionMode.ROWS else if (half == PanelSide.RIGHT) SectionMode.ICONS else SectionMode.GRID)
        }
        if (half != null && !allTiles) {
            val hint = if (half == PanelSide.LEFT) R.string.panel_hint_left else R.string.panel_hint_right
            Text(stringResource(hint), Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}

/** Which half of Two sides this panel is (the left one when the swipe didn't say), null in the other layouts. */
internal fun panelHalf(layout: PanelLayout, side: PanelSide?): PanelSide? = if (layout == PanelLayout.SIDES) side ?: PanelSide.LEFT else null

/** The sections this panel (or half) shows. */
internal fun panelSections(state: HomeUiState, side: PanelSide?): List<PanelSection> =
    PanelRules.sectionsFor(state.settings.panelLayout, panelHalf(state.settings.panelLayout, side), PanelRules.visible(state.settings))

/**
 * The second slide (owner, 2026-12-06), in every layout: the brightness and volume sliders, every tile in pages,
 * and Back to the first slide.
 */
@Composable
private fun AllTiles(state: HomeUiState, actions: HomeActions) {
    Column(Modifier.testTag("allTiles"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BrightnessSection(state.tokens)
        TilePages(state.tokens, actions.onClosePanel)
        PanelMoreButton(R.string.tiles_back, state.tokens, up = true, Modifier.testTag("allTilesBack"), actions.onBack)
    }
}

/** The time and date, and the gear that opens the panel's settings. */
@Composable
private fun PanelHeader(onCustomize: () -> Unit) {
    val now = rememberNow()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(timeText(now), style = MaterialTheme.typography.headlineMedium)
            Text(dateText(now), style = MaterialTheme.typography.bodyMedium)
        }
        val label = stringResource(R.string.panel_customize_label)
        IconButton(onClick = onCustomize, modifier = Modifier.semantics { contentDescription = label }) { GearGlyph() }
    }
}

/** Two sides, left: the date over a large time, centred. */
@Composable
private fun NotificationCentreHeader() {
    val now = rememberNow()
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(dateText(now), style = MaterialTheme.typography.titleMedium)
        Text(timeText(now), style = MaterialTheme.typography.displayMedium)
    }
}

@Composable
private fun EmptyPanel(onCustomize: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.panel_empty), style = MaterialTheme.typography.bodyLarge)
        FilledTonalButton(onClick = onCustomize) { Text(stringResource(R.string.panel_customize)) }
    }
}

/** The phone's own time format (12 or 24 hours). */
@Composable
private fun timeText(now: Long): String = android.text.format.DateFormat.getTimeFormat(LocalContext.current).format(Date(now))

/** "Saturday 21 November", in the phone's language and order. */
private fun dateText(now: Long): String {
    val locale = Locale.getDefault()
    return SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale).format(Date(now))
}

/** A simple cog: a ring with eight teeth. */
@Composable
private fun GearGlyph() {
    val colour = LocalContentColor.current
    Canvas(Modifier.size(22.dp)) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension * 0.28f
        val w = 2.dp.toPx()
        drawCircle(colour, r, c, style = Stroke(w))
        drawCircle(colour, r * 0.38f, c, style = Stroke(w))
        repeat(8) { k ->
            val a = Math.toRadians(k * 45.0)
            val dir = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat())
            drawLine(colour, c + dir * r, c + dir * (r + size.minDimension * 0.16f), w * 1.6f)
        }
    }
}
