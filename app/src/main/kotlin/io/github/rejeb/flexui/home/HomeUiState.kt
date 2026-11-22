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

import android.content.pm.ShortcutInfo
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.core.notify.NotificationItem
import io.github.rejeb.flexui.core.privacy.AssistantStatus
import io.github.rejeb.flexui.notify.ListenerState
import io.github.rejeb.flexui.core.home.Grid
import io.github.rejeb.flexui.core.home.Layers
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.home.Swipe
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.core.style.Styles

/** What the home screen shows. */
data class HomeUiState(
    val settings: FlexSettings = FlexSettings(),
    val tokens: StyleTokens = Styles.tokens(Style.PHONE, false),
    /** The grid for this window (phone, phone in landscape, or large screen); the pages are cut to its size. */
    val grid: Grid = FlexSettings().let { Grid(it.cols, it.rows) },
    /** Empty until the first apps arrive; then at least one (maybe empty) page. */
    /** The layout's cells, page by page; null is an empty cell. */
    val pages: List<List<AppEntry?>> = emptyList(),
    /** Every app, A–Z: the drawer, and what search searches. */
    val apps: List<AppEntry> = emptyList(),
    /** The bottom row's apps, fixed ([io.github.rejeb.flexui.core.apps.BottomRow]): the ones this phone has, in order. */
    val dock: List<AppEntry> = emptyList(),
    val page: Int = 0,
    val layers: Layers = Layers(),
    /** Each app's notification count (only apps with some), and for the Preview badge its latest text. */
    val badges: Map<AppKey, Int> = emptyMap(),
    val previews: Map<AppKey, String> = emptyMap(),
    /** The notifications Flex UI lists (no ongoing, media or summaries), for popups and the panel. */
    val notifications: List<NotificationItem> = emptyList(),
    /** Notification access and whether the listener runs (read from Android, not a setting). */
    val listener: ListenerState = ListenerState.NO_ACCESS,
    /** "No assistant": the steps as Flex UI last read them off the phone; null until the first look. */
    val assistant: AssistantStatus? = null,
    val geminiInstalled: Boolean = false,
    /** The line under the time: the chosen items' values, in order, while the home screen shows. */
    val info: List<io.github.rejeb.flexui.core.info.InfoValue> = emptyList(),
    /** The open popup's app shortcuts (loaded when it opens). */
    val shortcuts: List<ShortcutInfo> = emptyList(),
)

/** What the home screen can ask for. */
data class HomeActions(
    val onLaunch: (AppKey) -> Unit = {},
    val onPage: (Int) -> Unit = {},
    val onSearch: () -> Unit = {},
    /** Long press or right-click on an app: its popup. */
    val onPopup: (AppKey) -> Unit = {},
    val onAppInfo: (AppKey) -> Unit = {},
    val onUninstall: (AppKey) -> Unit = {},
    val onShortcut: (ShortcutInfo) -> Unit = {},
    /** A notification card: open it (its app), or dismiss it. */
    val onOpenNotification: (String) -> Unit = {},
    val onDismissNotification: (String) -> Unit = {},
    /**
     * A long-pressed app starts moving (its popup closes), then is dropped on a cell or between two ([Drop]).
     * Returns false when the drag must not start (the long press wasn't on the app).
     */
    val onDragStart: (AppKey) -> Boolean = { true },
    val onDrop: (AppKey, Drop) -> Unit = { _, _ -> },
    /** A swipe on the bare home screen. */
    val onSwipe: (Swipe) -> Unit = {},
    /** Close the top layer (the panel's outside, for one). */
    val onBack: () -> Unit = {},
    /** The panel's second slide: all tiles (Back returns to the first). */
    val onAllTiles: () -> Unit = {},
    /** Close the whole panel (an action tile: Screenshot, Lock screen, Power menu). */
    val onClosePanel: () -> Unit = {},
    /** Open a settings screen. */
    val onOpenSettings: (SettingsScreen) -> Unit = {},
    /** A long press on empty home space: its menu, at (x, y) in the window's pixels. */
    val onHomeMenu: (Float, Float) -> Unit = { _, _ -> },
    /** The home menu's Wallpaper: Android's wallpaper picker. */
    val onPickWallpaper: () -> Unit = {},
    /** The home menu's Arrange icons: the empty cells close up, the order stays. */
    val onArrange: () -> Unit = {},
    /** The × beside the settings list's title: every settings screen closes. */
    val onCloseSettings: () -> Unit = {},
    /** Save a settings change. */
    val onSettingsChange: ((FlexSettings) -> FlexSettings) -> Unit = {},
)
