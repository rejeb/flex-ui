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

import io.github.rejeb.flexui.theme.flexSwitchColors
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.panel.everywhere.PanelAccess
import io.github.rejeb.flexui.core.panel.PanelRules
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.PanelLayout
import io.github.rejeb.flexui.core.settings.SectionSetting
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.panel.label

/** Pull-down panel: its layout, then each section, top to bottom, switched on or off and moved up or down. */
@Composable
internal fun PanelSettings(
    state: HomeUiState,
    onChange: ((FlexSettings) -> FlexSettings) -> Unit,
    modifier: Modifier = Modifier,
    access: PanelAccess = LocalContext.current.appGraph.panelAccess,
) {
    val s = state.settings
    Column(modifier.verticalScroll(rememberScrollState())) {
        SettingsGroup(null) { EverywhereRow(access) }
        PanelLayoutGroup(s, onChange)
        PanelSectionsGroup(s, onChange)
    }
}

/** How the panel is laid out. Also the walkthrough's Pull-down panel step. */
@Composable
internal fun PanelLayoutGroup(s: FlexSettings, onChange: ((FlexSettings) -> FlexSettings) -> Unit) {
    SettingsGroup(stringResource(R.string.panel_layout_title)) {
        PanelLayout.entries.forEach { l ->
            ChoiceRow(stringResource(l.label), stringResource(l.note), s.panelLayout == l) { onChange { it.copy(panelLayout = l) } }
        }
    }
}

/** The panel's sections: each on or off, and moved up or down. */
@Composable
internal fun PanelSectionsGroup(s: FlexSettings, onChange: ((FlexSettings) -> FlexSettings) -> Unit) {
    SettingsGroup(stringResource(R.string.panel_sections_title)) {
        s.panelSections.forEachIndexed { i, sec -> SectionRow(sec, first = i == 0, last = i == s.panelSections.lastIndex, onChange) }
    }
}

@Composable
private fun SectionRow(sec: SectionSetting, first: Boolean, last: Boolean, onChange: ((FlexSettings) -> FlexSettings) -> Unit) {
    val name = stringResource(sec.section.label)
    val move = { up: Boolean -> onChange { it.copy(panelSections = PanelRules.move(it.panelSections, sec.section, up)) } }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("sectionRow-${sec.section}"), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).heightIn(min = 56.dp)
                .toggleable(sec.on, role = Role.Switch) { on -> onChange { it.copy(panelSections = PanelRules.setOn(it.panelSections, sec.section, on)) } }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = sec.on, onCheckedChange = null, colors = flexSwitchColors())
        }
        val upLabel = stringResource(R.string.panel_move_up, name)
        val downLabel = stringResource(R.string.panel_move_down, name)
        IconButton(onClick = { move(true) }, enabled = !first, modifier = Modifier.semantics { contentDescription = upLabel }) { Chevron(up = true) }
        IconButton(onClick = { move(false) }, enabled = !last, modifier = Modifier.semantics { contentDescription = downLabel }) { Chevron(up = false) }
    }
}

/**
 * "Open from any app": off by default. Turning it on first explains what the accessibility service does (Play's
 * disclosure), then opens Android's accessibility screen; turning it off opens that screen directly.
 */
@Composable
private fun EverywhereRow(access: PanelAccess) {
    var on by remember { mutableStateOf(access.isOn()) }
    var asking by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(access) { on = access.isOn(); onPauseOrDispose {} }
    Box(Modifier.testTag("panelEverywhere")) {
        NavRow(
            stringResource(R.string.panel_everywhere_title),
            stringResource(if (on) R.string.panel_everywhere_on else R.string.panel_everywhere_off),
            selected = false,
        ) { if (on) access.open() else asking = true }
    }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            modifier = Modifier.testTag("panelEverywhereDisclosure"),
            confirmButton = { TextButton(onClick = { asking = false; access.open() }) { Text(stringResource(R.string.panel_everywhere_continue)) } },
            dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(android.R.string.cancel)) } },
            title = { Text(stringResource(R.string.panel_everywhere_disclosure_title)) },
            text = { Text(stringResource(R.string.panel_everywhere_disclosure), Modifier.verticalScroll(rememberScrollState())) },
        )
    }
}

/** ˄ or ˅, in the button's colour (dimmed when the button is off). */
@Composable
internal fun Chevron(up: Boolean) {
    val colour = LocalContentColor.current
    Canvas(Modifier.size(16.dp)) {
        val w = 2.dp.toPx()
        val (tip, ends) = if (up) size.height * 0.3f to size.height * 0.7f else size.height * 0.7f to size.height * 0.3f
        drawLine(colour, Offset(size.width * 0.15f, ends), Offset(size.width / 2, tip), w, StrokeCap.Round)
        drawLine(colour, Offset(size.width / 2, tip), Offset(size.width * 0.85f, ends), w, StrokeCap.Round)
    }
}

/** Each layout's one-line note, as in the prototype. */
@get:StringRes
private val PanelLayout.note: Int
    get() = when (this) {
        PanelLayout.TILES -> R.string.layout_tiles_note
        PanelLayout.LIST -> R.string.layout_list_note
        PanelLayout.SPLIT -> R.string.layout_split_note
        PanelLayout.SIDES -> R.string.layout_sides_note
    }
