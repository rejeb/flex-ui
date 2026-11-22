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

import androidx.compose.ui.draw.alpha
import io.github.rejeb.flexui.theme.frostedLayerOpen
import io.github.rejeb.flexui.settings.settingsBackdrop
import io.github.rejeb.flexui.theme.rememberNow
import androidx.compose.ui.platform.LocalConfiguration
import io.github.rejeb.flexui.theme.boardGrid
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.panel.PanelHost
import io.github.rejeb.flexui.settings.SettingsHost
import io.github.rejeb.flexui.theme.FlexTheme
import kotlin.math.sign
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The dock, the search bar and the usage note never get wider than this (tablets, unfolded foldables, landscape). */
private val MAX_BAR_WIDTH = 600.dp

/** Windows shorter than this (a phone on its side, about 360–430 dp) leave out the top, so the app grid keeps its rows. */
private const val TOP_MIN_HEIGHT_DP = 440

/**
 * The home screen, top to bottom: the time and date (not in short windows), the usage-access note when needed, the app pages, the page dots, the dock and the
 * search bar. Everything stays inside Android's bars (gesture bar or 3 buttons), read from the window insets. On
 * wide windows the bars are centred, at most [MAX_BAR_WIDTH] wide.
 */
@Composable
fun HomeScreen(state: HomeUiState, actions: HomeActions, modifier: Modifier = Modifier) {
    val t = state.tokens
    val layerOpen by rememberUpdatedState(state.layers.top != null)
    Box(modifier.fillMaxSize().homeGestures(state.settings.panelLayout, { layerOpen }, actions.onSwipe)) {
        // Glass's drawer and search show the wallpaper, not the home (Android blurs only what's behind this window).
        val hidden = frostedLayerOpen(t, state.layers)
        Column(Modifier.fillMaxSize().alpha(if (hidden) 0f else 1f).windowInsetsPadding(WindowInsets.systemBars)) {
            val bar = Modifier.align(Alignment.CenterHorizontally).widthIn(max = MAX_BAR_WIDTH)
            if (LocalConfiguration.current.toWindowDp().heightDp >= TOP_MIN_HEIGHT_DP) HomeTop(state)
            AssistantChip(state, { actions.onOpenSettings(SettingsScreen.PRIVACY) }, bar)
            Pages(state, actions, Modifier.weight(1f))
            PageDots(state.pages.size, state.page, t, actions.onPage)
            Dock(state, actions, bar)
            if (state.settings.searchBar) SearchBarRow(t, actions.onSearch, bar)
        }
        // Open layers, oldest first, each over the ones before.
        state.layers.stack.forEach { layer -> key(layer) { LayerView(layer, state, actions) } }
    }
}

/** The time and the date line; fixed above the pages (they never page). */
@Composable
private fun HomeTop(state: HomeUiState) {
    Glance(state.tokens, rememberNow(), info = state.info)
}

/** What the home screen's controls do, wired to [this]; the panel over other apps uses the same. */
internal fun HomeViewModel.actions(): HomeActions =
    HomeActions(
        onLaunch = this::launch,
        onPage = this::setPage,
        onSearch = { this.push(Layer.Search) },
        onPopup = this::openPopup,
        onAppInfo = this::appInfo,
        onUninstall = this::uninstall,
        onShortcut = this::startShortcut,
        onOpenNotification = this::openNotification,
        onDismissNotification = this::dismissNotification,
        onDragStart = this::startDrag,
        onDrop = this::dropApp,
        onSwipe = this::onSwipe,
        onBack = this::pop,
        onClosePanel = this::closePanel,
        onAllTiles = this::showAllTiles,
        onOpenSettings = { this.push(Layer.Settings(it)) },
        onHomeMenu = { x, y -> this.push(Layer.HomeMenu(x, y)) },
        onPickWallpaper = this::pickWallpaper,
        onArrange = this::arrangeIcons,
        onCloseSettings = this::closeSettings,
        onSettingsChange = this::updateSettings,
    )

/** The home screen wired to its ViewModel: the actions, Back for open layers, and the style's theme. */
@Composable
fun HomeRoute(viewModel: HomeViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel) { viewModel.actions() }
    BackHandler(enabled = state.layers.top != null) { viewModel.pop() }
    FlexTheme(state.tokens) { HomeScreen(state, actions) }
}

@Composable
internal fun LayerView(layer: Layer, state: HomeUiState, actions: HomeActions, lockScreen: Boolean = false) {
    when (layer) {
        Layer.Search -> AppSearchSheet(state, actions)
        is Layer.Panel -> PanelHost(state, layer.side, actions, lockScreen = lockScreen, allTiles = layer.allTiles)
        is Layer.Popup -> AppPopup(layer.key, state, actions)
        is Layer.HomeMenu -> HomeMenu(layer, state, actions)
        // Settings over the home sit where the settings screen does: Glass's deep ink, never the see-through tint.
        is Layer.Settings -> Surface(Modifier.fillMaxSize(), color = settingsBackdrop(state.tokens)) {
            SettingsHost(layer.screen, state, actions.onSettingsChange, actions.onOpenSettings, Modifier.boardGrid(state.tokens), onBack = actions.onBack, onClose = actions.onCloseSettings)
        }
    }
}

@Composable
private fun Pages(state: HomeUiState, actions: HomeActions, modifier: Modifier) {
    val count = state.pages.size.coerceAtLeast(1)
    val pager = rememberPagerState(initialPage = state.page) { count }
    val onPage by rememberUpdatedState(actions.onPage)
    LaunchedEffect(state.page, count) {
        if (state.page < count && pager.currentPage != state.page) pager.animateScrollToPage(state.page)
    }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { onPage(it) } }
    val scope = rememberCoroutineScope()
    val current by rememberUpdatedState(state)
    val currentActions by rememberUpdatedState(actions)
    var dragging by remember { mutableStateOf<Dragging?>(null) }
    val drag = Modifier.dragToMove(true, pager, scope, { current }, { currentActions }) { dragging = it }
    BoxWithConstraints(modifier.fillMaxWidth().then(drag)) {
        HorizontalPager(pager, Modifier.fillMaxSize().testTag("pages").wheelTurnsPages(pager, scope)) { i ->
            PageGrid(state.pages.getOrElse(i) { emptyList() }, i, state, actions, dragged = dragging?.entry?.key)
        }
        dragging?.let { DraggedApp(it, state, maxWidth, maxHeight) }
    }
}

/**
 * A mouse wheel (or a touchpad's two-finger scroll) turns one page per step, either way; steps that come while the
 * pages are still moving are dropped, so one flick doesn't skip pages.
 */
private fun Modifier.wheelTurnsPages(pager: PagerState, scope: CoroutineScope): Modifier = pointerInput(pager) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type != PointerEventType.Scroll) continue
            val delta = event.changes.first().scrollDelta.let { if (it.y != 0f) it.y else it.x }
            event.changes.forEach { it.consume() }
            if (delta == 0f || pager.isScrollInProgress) continue
            val target = (pager.currentPage + sign(delta).toInt()).coerceIn(0, pager.pageCount - 1)
            if (target != pager.currentPage) scope.launch { pager.animateScrollToPage(target) }
        }
    }
}

