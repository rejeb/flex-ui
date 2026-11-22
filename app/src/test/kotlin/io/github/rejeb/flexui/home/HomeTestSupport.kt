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

import io.github.rejeb.flexui.core.home.ScreenLayout
import io.github.rejeb.flexui.core.apps.BottomRow
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.fakeEntries
import io.github.rejeb.flexui.theme.FlexTheme
import org.robolectric.RuntimeEnvironment

/**
 * Shows [HomeScreen] for [apps] fake apps, built the way [HomeViewModel] builds it. The first [docked] apps are the
 * phone's default apps the bottom row holds, in its order (up to 4 on phones, 6 on large screens).
 */
fun ComposeContentTestRule.showHome(
    apps: Int,
    cols: Int = 5,
    rows: Int = 6,
    docked: Int = 0,
    searchBar: Boolean = true,
    largeCols: Int = 6,
    largeRows: Int = 5,
    style: Style = Style.PHONE,
    iconShapes: Map<Style, IconShape> = emptyMap(),
    onLaunch: (AppKey) -> Unit = {},
    onSearch: () -> Unit = {},
    onPopup: (AppKey) -> Unit = {},
    onPage: (Int) -> Unit = {},
): HomeUiState {
    val entries = fakeEntries(apps)
    val settings = FlexSettings(
        cols = cols, rows = rows, largeCols = largeCols, largeRows = largeRows, searchBar = searchBar, style = style,
        iconShapes = iconShapes,
    )
    // The window as the activity reads it: Robolectric's configuration (set by @Config qualifiers).
    val window = RuntimeEnvironment.getApplication().resources.configuration.toWindowDp()
    val found = BottomRow.apps(ScreenLayout.sizeClass(window)).zip(entries.take(docked).map { it.key }).toMap()
    val state = buildHome(settings, entries, Styles.tokens(style, false), window, found)
    setContent { FlexTheme(state.tokens) { HomeScreen(state, HomeActions(onLaunch = onLaunch, onSearch = onSearch, onPopup = onPopup, onPage = onPage)) } }
    return state
}
