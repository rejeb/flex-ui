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
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.home.GLANCE_SIDE
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.home.InfoLineView
import io.github.rejeb.flexui.home.glanceLineStyle
import io.github.rejeb.flexui.home.infoFit
import io.github.rejeb.flexui.info.InfoSource
import io.github.rejeb.flexui.notify.NotificationAccess
import io.github.rejeb.flexui.theme.glanceDate
import io.github.rejeb.flexui.theme.rememberNow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * "Info line", the line under the clock: what it is, a preview of the line on this phone, then every item: the chosen ones first, in their order
 * (switch, up/down), then the others. Rows the preview can't fit say so; items waiting for an access offer "Allow".
 */
@Composable
internal fun InfoSettings(
    state: HomeUiState,
    onChange: ((FlexSettings) -> FlexSettings) -> Unit,
    modifier: Modifier = Modifier,
    source: InfoSource = LocalContext.current.appGraph.info,
) {
    val s = state.settings
    val context = LocalContext.current
    // Accesses are given elsewhere (Android's screens, permission dialogs): look again on every return.
    var reads by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(source) { reads++; onPauseOrDispose { } }
    val askCalendar = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { reads++ }
    val allow: (InfoItem) -> Unit = { item ->
        when (item) {
            InfoItem.EVENT -> askCalendar.launch(Manifest.permission.READ_CALENDAR)
            InfoItem.UNREAD, InfoItem.PLAYING -> NotificationAccess.open(context)
            else -> Unit
        }
    }
    val missing = remember(reads) { InfoItem.entries.filter(source::missingAccess).toSet() }
    val values by remember(source, s.info, s.infoZone, s.infoZoneLabel, s.infoCountdownLabel, s.infoCountdownDate, reads) { source.values(s.info, s) }
        .collectAsStateWithLifecycle(emptyList())

    // The preview: the home screen's line at this window's width.
    val date = glanceDate(rememberNow(), LocalConfiguration.current.locales[0])
    val style = glanceLineStyle(state.tokens).copy(color = MaterialTheme.colorScheme.onSurface)
    val density = LocalDensity.current
    val homeWidth = with(density) { LocalWindowInfo.current.containerSize.width.toDp() } - GLANCE_SIDE * 2
    val count = infoFit(date, values, style, with(density) { homeWidth.toPx() })
    val shown = values.take((count - 1).coerceAtLeast(0)).map { it.item }.toSet()
    val misfit = values.map { it.item }.filter { it !in shown }.toSet()

    val order = s.info + InfoItem.entries.filter { it !in s.info }
    LazyColumn(modifier.testTag("infoSettingsList")) {
        item {
            Surface(Modifier.fillMaxWidth().padding(16.dp), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 14.dp, horizontal = 8.dp)) {
                    InfoLineView(date, values, style, Modifier.width(homeWidth).testTag("infoPreview"))
                }
            }
        }
        items(order, key = { it.name }) { item ->
            val on = item in s.info
            val i = s.info.indexOf(item)
            val sub = when {
                on && item in missing -> stringResource(R.string.info_needs_access)
                on && item in misfit -> stringResource(R.string.info_doesnt_fit)
                else -> stringResource(item.example)
            }
            InfoRow(item, on, sub, first = i == 0, last = i == s.info.lastIndex, needsAccess = on && item in missing, onAllow = { allow(item) },
                onToggle = { turnOn ->
                    onChange { it.copy(info = if (turnOn) it.info + item else it.info - item) }
                    if (turnOn && item in missing && item == InfoItem.EVENT) allow(item)
                },
                onMove = { up -> onChange { it.copy(info = move(it.info, item, up)) } },
            )
            if (on && item == InfoItem.ZONE) ZoneRows(s, onChange)
            if (on && item == InfoItem.COUNTDOWN) CountdownRows(s, onChange)
        }
    }
}

/** [item] moved one place up or down in [list]; unchanged at an end. */
private fun move(list: List<InfoItem>, item: InfoItem, up: Boolean): List<InfoItem> {
    val i = list.indexOf(item)
    val j = if (up) i - 1 else i + 1
    if (i < 0 || j !in list.indices) return list
    return list.toMutableList().apply { this[i] = this[j]; this[j] = item }
}

@Composable
private fun InfoRow(
    item: InfoItem, on: Boolean, sub: String, first: Boolean, last: Boolean, needsAccess: Boolean,
    onAllow: () -> Unit, onToggle: (Boolean) -> Unit, onMove: (Boolean) -> Unit,
) {
    val name = stringResource(item.label)
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).testTag("infoRow-$item"), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).heightIn(min = 64.dp).toggleable(on, role = Role.Switch, onValueChange = onToggle).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyLarge)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = on, onCheckedChange = null, modifier = Modifier.testTag("infoSwitch-$item"), colors = flexSwitchColors())
        }
        if (needsAccess) TextButton(onClick = onAllow, modifier = Modifier.testTag("infoAllow-$item")) { Text(stringResource(R.string.info_allow)) }
        if (on) {
            val upLabel = stringResource(R.string.panel_move_up, name)
            val downLabel = stringResource(R.string.panel_move_down, name)
            IconButton(onClick = { onMove(true) }, enabled = !first, modifier = Modifier.semantics { contentDescription = upLabel }) { Chevron(up = true) }
            IconButton(onClick = { onMove(false) }, enabled = !last, modifier = Modifier.semantics { contentDescription = downLabel }) { Chevron(up = false) }
        }
    }
}

/** Second time zone: the zone (picked from a searchable list) and an optional short name. */
@Composable
private fun ZoneRows(s: FlexSettings, onChange: ((FlexSettings) -> FlexSettings) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    ListItem(
        headlineContent = { Text(stringResource(R.string.info_zone_pick)) },
        supportingContent = { Text(s.infoZone ?: stringResource(R.string.info_zone_choose)) },
        modifier = Modifier.padding(start = 16.dp).clickable { picking = true }.testTag("zonePick"),
    )
    OutlinedTextField(
        s.infoZoneLabel, { v -> onChange { it.copy(infoZoneLabel = v.take(FlexSettings.INFO_LABEL_MAX)) } },
        Modifier.fillMaxWidth().padding(start = 32.dp, end = 16.dp, bottom = 8.dp).testTag("zoneLabel"),
        label = { Text(stringResource(R.string.info_zone_label)) }, singleLine = true,
    )
    if (picking) ZonePicker(onDismiss = { picking = false }) { id -> picking = false; onChange { it.copy(infoZone = id) } }
}

@Composable
private fun ZonePicker(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val all = remember { ZoneId.getAvailableZoneIds().filter { '/' in it && !it.startsWith("Etc/") }.sorted() }
    var query by remember { mutableStateOf("") }
    val shown = remember(query) {
        val q = query.trim().replace(' ', '_')
        if (q.isEmpty()) all else all.filter { it.contains(q, ignoreCase = true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
        title = { Text(stringResource(R.string.info_zone_pick)) },
        text = {
            Column {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().testTag("zoneSearch"), label = { Text(stringResource(R.string.info_zone_search)) }, singleLine = true)
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(shown, key = { it }) { id ->
                        Text(id, Modifier.fillMaxWidth().clickable { onPick(id) }.padding(vertical = 12.dp))
                    }
                }
            }
        },
    )
}

/** Countdown: what it's for and the day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountdownRows(s: FlexSettings, onChange: ((FlexSettings) -> FlexSettings) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        s.infoCountdownLabel, { v -> onChange { it.copy(infoCountdownLabel = v.take(FlexSettings.INFO_LABEL_MAX)) } },
        Modifier.fillMaxWidth().padding(start = 32.dp, end = 16.dp, bottom = 4.dp).testTag("countdownLabel"),
        label = { Text(stringResource(R.string.info_countdown_label)) }, singleLine = true,
    )
    ListItem(
        headlineContent = { Text(stringResource(R.string.info_countdown_date)) },
        supportingContent = { Text(s.infoCountdownDate ?: stringResource(R.string.info_countdown_choose)) },
        modifier = Modifier.padding(start = 16.dp).clickable { picking = true }.testTag("countdownDate"),
    )
    if (picking) {
        // The picker counts days as UTC midnights.
        val start = (s.infoCountdownDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val picker = rememberDatePickerState(initialSelectedDateMillis = start)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    picking = false
                    picker.selectedDateMillis?.let { ms ->
                        val day = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()
                        onChange { it.copy(infoCountdownDate = day) }
                    }
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(android.R.string.cancel)) } },
        ) { DatePicker(picker) }
    }
}

@get:StringRes
internal val InfoItem.label: Int
    get() = when (this) {
        InfoItem.BATTERY -> R.string.info_battery
        InfoItem.ALARM -> R.string.info_alarm
        InfoItem.EVENT -> R.string.info_event
        InfoItem.UNREAD -> R.string.info_unread
        InfoItem.PLAYING -> R.string.info_playing
        InfoItem.DND -> R.string.info_dnd
        InfoItem.SOUND -> R.string.info_sound
        InfoItem.CONNECTION -> R.string.info_connection
        InfoItem.STORAGE -> R.string.info_storage
        InfoItem.WEEK -> R.string.info_week
        InfoItem.ZONE -> R.string.info_zone
        InfoItem.COUNTDOWN -> R.string.info_countdown
        InfoItem.MOON -> R.string.info_moon
    }

@get:StringRes
internal val InfoItem.example: Int
    get() = when (this) {
        InfoItem.BATTERY -> R.string.info_battery_example
        InfoItem.ALARM -> R.string.info_alarm_example
        InfoItem.EVENT -> R.string.info_event_example
        InfoItem.UNREAD -> R.string.info_unread_example
        InfoItem.PLAYING -> R.string.info_playing_example
        InfoItem.DND -> R.string.info_dnd_example
        InfoItem.SOUND -> R.string.info_sound_example
        InfoItem.CONNECTION -> R.string.info_connection_example
        InfoItem.STORAGE -> R.string.info_storage_example
        InfoItem.WEEK -> R.string.info_week_example
        InfoItem.ZONE -> R.string.info_zone_example
        InfoItem.COUNTDOWN -> R.string.info_countdown_example
        InfoItem.MOON -> R.string.info_moon_example
    }
