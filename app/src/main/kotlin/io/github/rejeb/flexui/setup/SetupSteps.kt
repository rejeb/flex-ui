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

package io.github.rejeb.flexui.setup

import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import io.github.rejeb.flexui.wallpaper.seed
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupRules
import io.github.rejeb.flexui.core.setup.SetupStep
import io.github.rejeb.flexui.privacy.NoAssistantGroup
import io.github.rejeb.flexui.settings.BadgeAndCardGroups
import io.github.rejeb.flexui.settings.GridGroup
import io.github.rejeb.flexui.settings.PanelLayoutGroup
import io.github.rejeb.flexui.settings.PanelSectionsGroup
import io.github.rejeb.flexui.settings.SettingsGroup
import io.github.rejeb.flexui.settings.SwitchRow
import io.github.rejeb.flexui.settings.example
import io.github.rejeb.flexui.settings.label
import io.github.rejeb.flexui.settings.ThemeCard

/** Each step's settings: the same rows as the matching settings screen (the prototype's BODY in `js/setup.js`). */
@Composable
internal fun StepBody(c: StepContext) {
    when (c.step) {
        // Flex UI's notifications come right after the home app (owner, 2026-12-06).
        SetupStep.HOME -> c.Later(Need.POST)
        SetupStep.LOOK -> LookStep(c)
        SetupStep.HOME_SCREEN -> HomeScreenStep(c)
        SetupStep.NOTIFICATIONS -> {
            c.Later(Need.NOTIFICATIONS)
            BadgeAndCardGroups(c.state, c.onChange)
        }
        SetupStep.PANEL -> PanelStep(c)
        SetupStep.PRIVACY -> NoAssistantGroup(c.state, c.onChange)
        SetupStep.DONE -> DoneStep(c)
    }
}

/**
 * The search bar, the grid, and the info line's items. The time zone and the countdown need a
 * setting of their own, so they stay in Settings › Info line.
 */
@Composable
private fun HomeScreenStep(c: StepContext) {
    val s = c.s
    SettingsGroup(null) {
        SwitchRow(stringResource(R.string.home_search_bar), stringResource(R.string.home_search_bar_sub), s.searchBar) { on -> c.onChange { it.copy(searchBar = on) } }
    }
    GridGroup(s, c.onChange)
    SettingsGroup(stringResource(R.string.screen_info)) {
        (InfoItem.entries - InfoItem.ZONE - InfoItem.COUNTDOWN).forEach { item ->
            val sub = if (item == InfoItem.EVENT && Need.CALENDAR !in c.on) stringResource(R.string.setup_uses_calendar) else stringResource(item.example)
            SwitchRow(stringResource(item.label), sub, item in s.info) { on -> c.onChange { it.copy(info = if (on) it.info + item else it.info - item) } }
        }
    }
    c.Later(Need.CALENDAR)
}

/**
 * Layout and sections, the lines for what they use, then "Open from any app": on by default, so Next asks for it.
 * Switched off, Next doesn't; if Android has it on, its screen opens too, since an app can't turn its own service off.
 */
@Composable
private fun PanelStep(c: StepContext) {
    val access = LocalContext.current.appGraph.panelAccess
    PanelLayoutGroup(c.s, c.onChange)
    PanelSectionsGroup(c.s, c.onChange)
    c.Later(Need.WRITE_SETTINGS, Need.DND, Need.CALENDAR)
    SettingsGroup(stringResource(R.string.setup_over_other_apps)) {
        Box(Modifier.testTag("setupAnyApp")) {
            SwitchRow(stringResource(R.string.panel_everywhere_title), stringResource(R.string.setup_any_app_sub), c.s.anyApp) { want ->
                c.onChange { it.copy(anyApp = want) }
                if (!want && Need.ANY_APP in c.on) access.open()
            }
        }
        c.Later(Need.ANY_APP)
    }
}

/**
 * The themes. Picking only saves the look; Next opens Big Board's or Ink's background, and Flex UI's notifications
 * when Flex UI is already the home app (no home app step).
 */
@Composable
private fun LookStep(c: StepContext) {
    val wallpaper = LocalContext.current.appGraph.wallpaper
    // Back from Android's wallpaper preview, Tonal's card takes the new wallpaper's colour.
    var seed by remember(wallpaper) { mutableStateOf(wallpaper.seed()) }
    LifecycleResumeEffect(wallpaper) { seed = wallpaper.seed(); onPauseOrDispose {} }
    SettingsGroup(null) {
        Column(Modifier.selectableGroup()) {
            Style.entries.forEach { style -> ThemeCard(style, c.s.style == style, seed) { c.onChange { it.copy(style = style) } } }
        }
    }
    // Only the chosen theme's background shows (Later keeps the needs the current settings use).
    c.Later(Need.BOARD_WALLPAPER, Need.INK_WALLPAPER, Need.POST)
}

/** "Flex UI is set up", and what the chosen setup uses that is still off. Close asks for nothing. */
@Composable
private fun DoneStep(c: StepContext) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        DoneMark(stringResource(R.string.setup_done_body), MaterialTheme.typography.titleMedium)
        val left = SetupRules.leftOff(c.s, c.on, c.asksPost).map { stringResource(it.text.name) }
        Text(
            if (left.isEmpty()) stringResource(R.string.setup_all_on) else stringResource(R.string.setup_left_off, left.joinToString(", ")),
            Modifier.padding(4.dp), style = MaterialTheme.typography.bodyMedium,
        )
    }
}
