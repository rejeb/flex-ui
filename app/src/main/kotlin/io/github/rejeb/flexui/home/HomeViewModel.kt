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

import kotlinx.coroutines.flow.Flow
import io.github.rejeb.flexui.wallpaper.seed
import io.github.rejeb.flexui.core.apps.BottomRowApp
import io.github.rejeb.flexui.core.apps.BottomRow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.rejeb.flexui.AppGraph
import io.github.rejeb.flexui.core.apps.AppEntry
import android.content.pm.ShortcutInfo
import io.github.rejeb.flexui.core.apps.AppOrder
import io.github.rejeb.flexui.core.apps.HomeLayout
import io.github.rejeb.flexui.core.notify.NotificationItem
import io.github.rejeb.flexui.core.notify.NotificationRules
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.Layers
import io.github.rejeb.flexui.core.home.ScreenLayout
import io.github.rejeb.flexui.core.home.Swipe
import io.github.rejeb.flexui.core.home.WindowDp
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.FlexSettings
import kotlinx.coroutines.CoroutineDispatcher
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.core.style.Styles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import io.github.rejeb.flexui.core.privacy.AssistantInputs
import io.github.rejeb.flexui.core.privacy.Check
import io.github.rejeb.flexui.core.privacy.assistantStatus
import io.github.rejeb.flexui.core.privacy.newlySeen
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator

/**
 * The apps, pages and bottom row for [settings] in [window], and the style's tokens. Pure, so screen tests build the
 * same state. [found] are the phone's default apps the bottom row holds.
 */
internal fun buildHome(
    settings: FlexSettings,
    apps: List<AppEntry>,
    tokens: StyleTokens,
    window: WindowDp,
    found: Map<BottomRowApp, AppKey> = emptyMap(),
    byName: Comparator<in String> = Collator.getInstance(),
): HomeUiState {
    val byKey = apps.associateBy { it.key }
    val dock = BottomRow.keys(ScreenLayout.sizeClass(window), found).mapNotNull(byKey::get)
    val dockKeys = dock.mapTo(HashSet()) { it.key }
    // The user's layout, cell by cell: an app not installed (or in the bottom row) leaves its cell empty. Apps it
    // doesn't hold yet show after it at once (the first layout included), before the ViewModel saves them there.
    val layout = HomeLayout.placeNew(settings.layout, apps, dockKeys, byName)
    val home = HomeLayout.cells(layout, byKey.keys, dockKeys).map { it?.let(byKey::get) }
    val grid = ScreenLayout.grid(settings, window)
    return HomeUiState(
        settings = settings,
        tokens = tokens,
        grid = grid,
        pages = AppOrder.paginate(home, grid.size),
        apps = AppOrder.byName(apps, byName),
        dock = dock,
    )
}

/**
 * The page to show after a rebuild. When the grid changed (rotation, folding, a new grid setting), the page holding
 * the first app the user was looking at; otherwise the same page, kept in range (an app added or removed shifts the
 * apps by one, and the same page still shows almost the same apps).
 */
/** The phone's default apps for the bottom row; none if Android won't say (the row then stays empty). */
internal fun readDefaults(graph: AppGraph): Map<BottomRowApp, AppKey> = runCatching { graph.defaultApps.find() }.getOrDefault(emptyMap())

/** A rebuilt home screen over the old state: what the home shows changes; layers, notifications and the rest stay. */
private fun HomeUiState.withHome(built: HomeUiState) = copy(
    settings = built.settings, tokens = built.tokens, grid = built.grid, pages = built.pages, apps = built.apps,
    dock = built.dock, page = pageAfter(this, built),
)

private data class NotificationState(val badges: Map<AppKey, Int>, val previews: Map<AppKey, String>, val listed: List<NotificationItem>)

/**
 * The notifications badges, previews and cards are made of. A timer, a download or navigation updates its ongoing
 * notification every second (screen off too): that changes none of them, so nothing downstream runs again.
 */
internal fun listedNotifications(items: Flow<List<NotificationItem>>): Flow<List<NotificationItem>> =
    items.map(NotificationRules::listable).distinctUntilChanged()

/** Each installed app's count and latest text, from the notifications its package posted in its profile. */
private fun notificationState(listed: List<NotificationItem>, apps: List<AppEntry>): NotificationState {
    val perApp = NotificationRules.perApp(listed)
    val badges = mutableMapOf<AppKey, Int>()
    val previews = mutableMapOf<AppKey, String>()
    for (a in apps) {
        val n = perApp[NotificationRules.AppRef(a.key.packageName, a.key.userId)] ?: continue
        badges[a.key] = n.count
        n.latestText?.let { previews[a.key] = it }
    }
    return NotificationState(badges, previews, listed.sortedByDescending { it.postedAt })
}

/** Only what the line under the time depends on, so other settings changes don't restart its listening. */
private fun FlexSettings.infoPart() = FlexSettings(
    info = info, infoZone = infoZone, infoZoneLabel = infoZoneLabel, infoCountdownLabel = infoCountdownLabel, infoCountdownDate = infoCountdownDate,
)

private fun pageAfter(old: HomeUiState, new: HomeUiState): Int =
    if (old.pages.isNotEmpty() && old.grid != new.grid) {
        ScreenLayout.keepPlace(old.pages.map { p -> p.mapNotNull { it?.key } }, old.page, new.pages.map { p -> p.mapNotNull { it?.key } })
    } else {
        old.page.coerceIn(0, new.pages.lastIndex.coerceAtLeast(0))
    }

/**
 * [initialWindow] is the window when the home screen opens; the activity reports every change after that. Disk and
 * Android lookups run on [io].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val graph: AppGraph,
    initialWindow: WindowDp = PORTRAIT_PHONE,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /**
     * Over other apps only the panel shows: none of the home's own work (pages, the bottom row's default apps, new
     * apps' places, the "No assistant" check) runs on each pull-down, and the panel's look doesn't wait for it.
     */
    private val forPanel: Boolean = false,
) : ViewModel() {
    /** The phone's dark theme and its wallpaper's main colour (Tonal's seed). */
    private data class PhoneLook(val dark: Boolean = false, val seed: Int? = null)

    private val look = MutableStateFlow(PhoneLook())
    private val window = MutableStateFlow(initialWindow)
    /** The phone's default apps for the bottom row; null until first read, so the home doesn't show them on the pages first. */
    private val found = MutableStateFlow<Map<BottomRowApp, AppKey>?>(null)
    private data class AssistantRead(val none: Check, val gemini: Check, val geminiInstalled: Boolean)
    private val assistantRead = MutableStateFlow<AssistantRead?>(null)
    private val _state = MutableStateFlow(HomeUiState())
    /** Whether the home screen shows (started); the phone's state for the line is read only then. */
    private val visible = MutableStateFlow(false)
    /** Counts returns, so the line looks again for accesses granted meanwhile (a permission dialog only pauses). */
    private val resumes = MutableStateFlow(0)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // Tonal's first frame in the wallpaper's colour: the first build waits for it (read while the apps load).
            readSeed()
            val built = if (forPanel) {
                // The panel's look, and the apps its notification cards show.
                combine(graph.settings.settings, graph.apps.apps, look) { s, apps, l ->
                    HomeUiState(settings = s, tokens = Styles.tokens(s.style, l.dark, l.seed), apps = apps)
                }
            } else {
                combine(graph.settings.settings, graph.apps.apps, look, combine(window, found.filterNotNull(), ::Pair)) { s, apps, l, (w, f) ->
                    buildHome(s, apps, Styles.tokens(s.style, l.dark, l.seed), w, f)
                }
            }
            built.collect { b -> _state.update { old -> old.withHome(b) } }
        }
        viewModelScope.launch {
            combine(listedNotifications(graph.notifications.items), graph.apps.apps, ::notificationState).collect { (badges, previews, listed) ->
                _state.update { it.copy(badges = badges, previews = previews, notifications = listed) }
            }
        }
        viewModelScope.launch {
            graph.notifications.state.collect { l -> _state.update { it.copy(listener = l) } }
        }
        // The line under the time: its items' values while the home screen shows, again when the choice changes.
        viewModelScope.launch {
            combine(visible, graph.settings.settings.map { it.infoPart() }.distinctUntilChanged(), resumes) { v, s, _ -> s.takeIf { v } }
                .flatMapLatest { s -> if (s == null) emptyFlow() else graph.info.values(s.info, s) }
                .collect { values -> _state.update { it.copy(info = values) } }
        }
        if (!forPanel) homeOnly()
    }

    /** What only the home screen needs, not the panel over other apps. */
    private fun homeOnly() {
        // The layout: the first one (oldest first), then each new app after the last occupied cell, saved so it keeps
        // that cell. Never from an empty catalogue: every cold start lists the apps a moment after the settings.
        viewModelScope.launch {
            val byName = Collator.getInstance()
            combine(graph.settings.settings, graph.apps.apps, combine(window, found.filterNotNull(), ::Pair)) { s, apps, wf -> Triple(s, apps, wf) }
                .collect { (s, apps, wf) ->
                    if (apps.isEmpty()) return@collect
                    val dock = BottomRow.keys(ScreenLayout.sizeClass(wf.first), wf.second).toSet()
                    if (HomeLayout.placeNew(s.layout, apps, dock, byName) !== s.layout) {
                        graph.settings.update { it.copy(layout = HomeLayout.placeNew(it.layout, apps, dock, byName)) }
                    }
                }
        }
        // The bottom row: read again when apps change (one installed or removed) and on every return (a default changed).
        viewModelScope.launch { graph.apps.apps.collect { refreshDefaults() } }
        // "No assistant": look at the phone only while the switch is on — when it turns on, and when apps change
        // (Gemini disabled or enabled again changes the app list: it has a launcher icon). Also on every return.
        viewModelScope.launch {
            combine(graph.settings.settings.map { it.noAssistant }.distinctUntilChanged(), graph.apps.apps) { on, _ -> on }
                .collect { on -> if (on) refreshAssistant() }
        }
        viewModelScope.launch {
            combine(graph.settings.settings, assistantRead.filterNotNull(), ::Pair).collect { (s, read) ->
                val inputs = AssistantInputs(s.noAssistant, read.none, read.gemini, s.assistantConfirmed, s.assistantSeenDone)
                _state.update { it.copy(assistant = assistantStatus(inputs), geminiInstalled = read.geminiInstalled) }
                // Remember what is done, so undoing it later (an update turning Gemini back on) shows as a warning.
                val seen = newlySeen(inputs)
                if (s.noAssistant && !s.assistantSeenDone.containsAll(seen)) {
                    graph.settings.update { if (it.noAssistant) it.copy(assistantSeenDone = it.assistantSeenDone + seen) else it }
                }
            }
        }
    }

    /**
     * The phone's dark theme, from the activity on every resume, and its wallpaper's main colour read again: a binder
     * call, so off the main thread.
     */
    fun onPhoneLook(dark: Boolean) {
        look.update { it.copy(dark = dark) }
        viewModelScope.launch { readSeed() }
    }

    private suspend fun readSeed() {
        val seed = withContext(io) { graph.wallpaper.seed() }
        look.update { it.copy(seed = seed) }
    }

    /** Saves a settings change; the home screen follows from the saved settings. */
    fun updateSettings(transform: (FlexSettings) -> FlexSettings) {
        viewModelScope.launch { graph.settings.update(transform) }
    }

    /** Rotated, folded, unfolded or resized: new grid, same apps in view. */
    fun onWindowChanged(window: WindowDp) {
        this.window.value = window
    }

    /**
     * Back on screen: notification access may have changed in Android's settings meanwhile, counts have
     * moved, and a "No assistant" step may have been done (or undone).
     */
    /** The home screen started (true) or stopped (false). */
    fun setVisible(shown: Boolean) { visible.value = shown }

    fun onResume() {
        graph.notifications.check()
        resumes.value++
        if (forPanel) return
        viewModelScope.launch { refreshDefaults() }
        viewModelScope.launch { if (graph.settings.settings.first().noAssistant) refreshAssistant() }
    }

    private suspend fun refreshAssistant() {
        assistantRead.value = withContext(io) { graph.assistant.run { AssistantRead(assistantNone(), geminiOff(), geminiInstalled()) } }
    }

    private suspend fun refreshDefaults() {
        found.value = withContext(io) { readDefaults(graph) }
    }

    fun push(layer: Layer) = _state.update { it.copy(layers = it.layers.push(layer)) }

    fun pop() = _state.update { it.copy(layers = it.layers.pop()) }

    /** The panel's second slide: all tiles. */
    fun showAllTiles() = _state.update { it.copy(layers = it.layers.showAllTiles()) }

    /** The whole panel goes (an action tile runs once it's gone); what was under it stays. */
    fun closePanel() = _state.update { s -> s.copy(layers = Layers(s.layers.stack.filterNot { it is Layer.Panel })) }

    /** The home menu's Wallpaper: Android's picker opens over Flex UI, the menu closes behind it. */
    fun pickWallpaper() {
        graph.wallpaper.pick()
        _state.update { if (it.layers.top is Layer.HomeMenu) it.copy(layers = it.layers.pop()) else it }
    }

    fun setPage(page: Int) = _state.update { it.copy(page = page.coerceIn(0, it.pages.lastIndex.coerceAtLeast(0))) }

    /** The Home button or gesture while Flex UI is showing: close everything, back to the first page. */
    fun onHomePressed() = _state.update { it.copy(layers = it.layers.home(), page = 0) }

    /** Swipes on the bare home screen; while something is open, its own gestures apply instead. */
    fun onSwipe(swipe: Swipe) {
        val now = _state.value
        if (now.layers.top != null) return
        when (swipe) {
            Swipe.Up -> push(Layer.Search)
            is Swipe.Down -> push(Layer.Panel(swipe.side))
            Swipe.Left -> setPage(now.page + 1)
            Swipe.Right -> setPage(now.page - 1)
        }
    }

    /** The app's popup, over whatever is open; its shortcuts arrive a moment later. */
    fun openPopup(key: AppKey) {
        val popup = Layer.Popup(key)
        _state.update { it.copy(layers = it.layers.push(popup), shortcuts = emptyList()) }
        viewModelScope.launch {
            val found = withContext(io) { graph.launcher.shortcuts(key) }
            _state.update { if (it.layers.top == popup) it.copy(shortcuts = found) else it }
        }
    }

    /** Opens the notification in its app; the popup or panel it was in closes behind it. */
    fun openNotification(key: String) {
        graph.notifications.open(key)
        _state.update { it.copy(layers = it.layers.home()) }
    }

    fun dismissNotification(key: String) = graph.notifications.cancel(listOf(key))

    /** Android's app info screen; the popup closes behind it. */
    fun appInfo(key: AppKey) {
        graph.launcher.appInfo(key)
        closePopup()
    }

    /** Android asks to confirm the uninstall; the catalogue drops the app when it's gone. */
    fun uninstall(key: AppKey) {
        graph.launcher.uninstall(key)
        closePopup()
    }

    fun startShortcut(s: ShortcutInfo) {
        graph.launcher.startShortcut(s)
        _state.update { it.copy(layers = it.layers.home()) }
    }

    /**
     * The long-pressed app starts moving, so its popup gives way. False when its popup isn't open: the
     * long press landed beside the app and opened settings, so nothing moves.
     */
    fun startDrag(key: AppKey): Boolean {
        if (_state.value.layers.top != Layer.Popup(key)) return false
        pop()
        return true
    }

    /**
     * A drag ends: on an app, the two swap (HomeLayout.swap); between two apps, [key] lands there and the others
     * shift (HomeLayout.insert). It works on the cells as shown, so a cell that looks empty takes the drop; an
     * uninstalled app's key then leaves the layout, and a reinstall puts it at the end.
     */
    fun dropApp(key: AppKey, drop: Drop) {
        val shown = _state.value.pages.flatten().map { it?.key }
        if (key !in shown) return
        val moved = when (drop) {
            is Drop.On -> HomeLayout.swap(shown, key, drop.cell)
            is Drop.Between -> HomeLayout.insert(shown, key, drop.gap)
        }
        updateSettings { it.copy(layout = moved) }
    }

    /** The home menu's Arrange icons: the gaps close, the order stays; the menu closes. */
    fun arrangeIcons() {
        val now = _state.value
        val arranged = HomeLayout.arrange(now.settings.layout, now.apps.mapTo(HashSet()) { it.key }, now.dock.mapTo(HashSet()) { it.key })
        updateSettings { it.copy(layout = arranged) }
        _state.update { if (it.layers.top is Layer.HomeMenu) it.copy(layers = it.layers.pop()) else it }
    }

    /** The settings list's ×: back to the home screen, on the same page. Opening settings closed everything else. */
    fun closeSettings() = _state.update { it.copy(layers = it.layers.home()) }

    private fun closePopup() = _state.update { if (it.layers.top is Layer.Popup) it.copy(layers = it.layers.pop()) else it }

    /** Opens the app; the drawer, search or popup it came from closes behind it. */
    fun launch(key: AppKey) {
        graph.launcher.launch(key, null)
        _state.update { it.copy(layers = it.layers.home()) }
    }

    companion object {
        /** Until the activity reports its window (tests, mostly). */
        val PORTRAIT_PHONE = WindowDp(411, 891, 411)

        /** [forPanel]: the panel over other apps (see [HomeViewModel]'s forPanel). */
        fun factory(graph: AppGraph, window: WindowDp, forPanel: Boolean = false): ViewModelProvider.Factory =
            viewModelFactory { initializer { HomeViewModel(graph, window, forPanel = forPanel) } }
    }
}
