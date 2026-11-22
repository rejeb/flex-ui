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

import io.github.rejeb.flexui.theme.LocalCanBlur
import io.github.rejeb.flexui.core.style.GlassTints
import androidx.compose.foundation.layout.Column
import io.github.rejeb.flexui.theme.boardGrid
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.core.apps.AppSearch
import io.github.rejeb.flexui.core.style.StyleTokens

/**
 * What drawer, search and other layers on the home sit on: the style's own background, or an opaque surface. Glass's
 * deep tint shows the wallpaper through: lighter where Android blurs it behind ([canBlur]), stronger where it can't.
 */
internal fun overlayBackground(t: StyleTokens, canBlur: Boolean = false): Color = when {
    t.frosted -> Color(if (canBlur) GlassTints.LAYER else GlassTints.LAYER_SOLID)
    t.background != null -> Color(t.background!!)
    else -> Color(t.surface)
}

/** App names on [overlayBackground]. */
internal fun onOverlay(t: StyleTokens): Color = if (t.background != null) onWall(t) else Color(t.fg)

/** App search when the drawer is off (swipe up, or the search bar): the keyboard opens at once. */
@Composable
internal fun AppSearchSheet(state: HomeUiState, actions: HomeActions, modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    val found = AppSearch.search(state.apps, query)
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    Surface(modifier.fillMaxSize().testTag("appSearch"), color = overlayBackground(state.tokens, LocalCanBlur.current)) {
        Column(Modifier.fillMaxSize().boardGrid(state.tokens).windowInsetsPadding(WindowInsets.safeDrawing)) {
            SearchField(query, { query = it }, state.tokens, Modifier.testTag("appSearchField").focusRequester(focus)) {
                found.firstOrNull()?.let { actions.onLaunch(it.key) }
            }
            if (query.isNotBlank() && found.isEmpty()) {
                Text(stringResource(R.string.search_none), Modifier.padding(24.dp), color = onOverlay(state.tokens), style = MaterialTheme.typography.bodyMedium)
            }
            AppList(found, "searchResult", state, actions)
        }
    }
}

/** A grid of apps on an overlay: the home grid's columns, so large screens get more. */
@Composable
internal fun AppList(apps: List<AppEntry>, tag: String, state: HomeUiState, actions: HomeActions, modifier: Modifier = Modifier) {
    LazyVerticalGrid(GridCells.Fixed(state.grid.cols), modifier.fillMaxSize().padding(horizontal = 8.dp)) {
        items(apps, key = { it.key.value }) {
            AppCell(
                it, state, actions.onLaunch, actions.onPopup, Modifier.testTag(tag).padding(vertical = 10.dp),
                labelColour = onOverlay(state.tokens), labelShadow = false,
            )
        }
    }
}

/** The search field of the drawer and of app search. [onGo] is the keyboard's search key: open the first match. */
@Composable
internal fun SearchField(query: String, onQuery: (String) -> Unit, t: StyleTokens, modifier: Modifier = Modifier, onGo: () -> Unit = {}) {
    OutlinedTextField(
        query, onQuery, modifier.fillMaxWidth().padding(14.dp),
        singleLine = true,
        placeholder = { Text(stringResource(R.string.home_search)) },
        leadingIcon = { SearchGlyph(onOverlay(t)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onGo() }),
    )
}
