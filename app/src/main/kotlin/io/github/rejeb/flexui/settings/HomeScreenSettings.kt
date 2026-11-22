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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.home.isLargeScreen

/**
 * Drawer, search bar, the info line, rotation, sorting and the grid. The grid shown is this screen's: the phone grid on a phone
 * (or a folded foldable), the large grid on a tablet (or an unfolded foldable).
 */
@Composable
internal fun HomeScreenSettings(
    state: HomeUiState,
    onChange: ((FlexSettings) -> FlexSettings) -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (SettingsScreen) -> Unit = {},
) {
    val s = state.settings
    val large = isLargeScreen()
    Box(modifier.fillMaxSize()) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            SettingsGroup(null) {
                SwitchRow(stringResource(R.string.home_search_bar), stringResource(R.string.home_search_bar_sub), s.searchBar) { on -> onChange { it.copy(searchBar = on) } }
                val chosen = s.info.map { stringResource(it.label) }
                NavRow(stringResource(R.string.screen_info), if (chosen.isEmpty()) stringResource(R.string.info_date_only) else chosen.joinToString(", "), selected = false) {
                    onOpen(SettingsScreen.INFO)
                }
                // Large screens always turn with the device (Android 16 ignores locks there).
                if (!large) {
                    SwitchRow(stringResource(R.string.home_rotate), stringResource(R.string.home_rotate_sub), s.rotateOnPhone) { on -> onChange { it.copy(rotateOnPhone = on) } }
                }
            }
            GridGroup(s, onChange)
        }
    }
}

/** This screen's grid: the phone grid on a phone (or a folded foldable), the large grid on a tablet. */
@Composable
internal fun GridGroup(s: FlexSettings, onChange: ((FlexSettings) -> FlexSettings) -> Unit) {
    val large = isLargeScreen()
    SettingsGroup(stringResource(if (large) R.string.grid_title_large else R.string.grid_title)) {
        val columns = @Composable { n: Int -> pluralStringResource(R.plurals.grid_n_columns, n, n) }
        val rows = @Composable { n: Int -> pluralStringResource(R.plurals.grid_n_rows, n, n) }
        if (large) {
            Segments(stringResource(R.string.grid_columns), FlexSettings.LARGE_COLS.toList(), s.largeCols, { "$it" }, columns) { v -> onChange { it.copy(largeCols = v) } }
            Segments(stringResource(R.string.grid_rows), FlexSettings.LARGE_ROWS.toList(), s.largeRows, { "$it" }, rows) { v -> onChange { it.copy(largeRows = v) } }
        } else {
            Segments(stringResource(R.string.grid_columns), FlexSettings.COLS.toList(), s.cols, { "$it" }, columns) { v -> onChange { it.copy(cols = v) } }
            Segments(stringResource(R.string.grid_rows), FlexSettings.ROWS.toList(), s.rows, { "$it" }, rows) { v -> onChange { it.copy(rows = v) } }
        }
    }
}
