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

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.selected
import kotlinx.coroutines.launch
import io.github.rejeb.flexui.theme.flexSwitchColors
import io.github.rejeb.flexui.theme.INK_LINE
import io.github.rejeb.flexui.theme.inkCorners
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.rejeb.flexui.AppGraph
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.panel.system.QuickToggle
import io.github.rejeb.flexui.panel.system.TileKind
import io.github.rejeb.flexui.panel.system.WatchToggles
import io.github.rejeb.flexui.panel.system.startFirst

/**
 * Quick toggles, as the prototype draws them per style: tiles with names (Tiles), rows with switches (List), or
 * icon-only tiles (Split's left column, Two sides' right half). Flex UI switches the flashlight and the ringer (sound /
 * vibrate) itself, and Do Not Disturb and auto-rotate once their access is granted (a tap without it opens Android's
 * access screen). A tap on the rest opens Android's small sheet; they light up while on. Press and hold on
 * those and on Volume opens the full settings screen; nothing on screen marks it.
 */
@Composable
internal fun TogglesSection(
    t: StyleTokens, mode: SectionMode, modifier: Modifier = Modifier, onClosePanel: () -> Unit = {}, onAllTiles: () -> Unit = {},
) {
    val tiles = rememberTiles(onClosePanel)
    // The first slide (owner, 2026-12-06): the first six tiles, then the way to all of them.
    val short = tiles.shown.take(TILE_STRIP)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when (mode) {
            SectionMode.ROWS -> ToggleRows(short, t, tiles.actions, Modifier)
            SectionMode.GRID -> ToggleStrip(short, t, tiles.actions)
            SectionMode.ICONS -> ToggleGrid(short, t, mode, tiles.actions, Modifier)
        }
        PanelMoreButton(R.string.tiles_all, t, up = false, Modifier.testTag("allTilesButton"), onAllTiles)
    }
}

/** The first slide's short row. */
internal const val TILE_STRIP = 6
/**
 * An icon-only tile, on every phone (owner, 2026-12-13): Android's touch-target size. Tiles used to grow with the
 * screen's width (huge on a POCO C75, a Pixel Fold).
 */
private val TILE = 48.dp
/** The short row's gaps: the widest that fits, up to this (a wide screen's row stays together, centred). */
private val MAX_GAP = 16.dp
/** Tight gaps under this: two rows of three instead. */
private val MIN_GAP = 4.dp
/** A named tile's column at most (all tiles' pages stay together, centred, on a wide screen). */
private val NAMED_CELL = 88.dp

/**
 * Tiles' short row: six [TILE]s in one row, centred, with gaps between [MIN_GAP] and [MAX_GAP]; narrower (a small
 * phone), two rows of three.
 */
@Composable
private fun ToggleStrip(shown: List<QuickToggle>, t: StyleTokens, actions: ToggleActions) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Whole dp: a fraction rounds into the last tile (47 dp on a 360 dp phone).
        val gap = minOf(MAX_GAP, ((maxWidth - TILE * TILE_STRIP) / (TILE_STRIP - 1)).value.toInt().dp)
        if (gap >= MIN_GAP) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)) {
                shown.forEach { ToggleTile(it, t, named = false, actions, Modifier.size(TILE)) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shown.chunked(TILE_STRIP / 2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row.forEach { ToggleTile(it, t, named = false, actions, Modifier.size(TILE)) }
                    }
                }
            }
        }
    }
}
/** All tiles: 4 × 4 per page. */
internal const val TILE_PAGE = 16

/**
 * The second slide: every tile, 16 named tiles a page; a sideways swipe or a dot changes page. Every page is
 * composed, so TalkBack reaches each tile; one shows at a time.
 */
@Composable
internal fun TilePages(t: StyleTokens, onClosePanel: () -> Unit, modifier: Modifier = Modifier) {
    val tiles = rememberTiles(onClosePanel)
    val pages = tiles.shown.chunked(TILE_PAGE).ifEmpty { listOf(emptyList()) }
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            pager, Modifier.fillMaxWidth().testTag("tilePages"),
            pageSpacing = 16.dp, verticalAlignment = Alignment.Top, beyondViewportPageCount = pages.size - 1,
        ) { p -> ToggleGrid(pages[p], t, SectionMode.GRID, tiles.actions, Modifier) }
        if (pages.size > 1) Row {
            pages.indices.forEach { i -> PageDot(i, pager.currentPage == i, t) { scope.launch { pager.animateScrollToPage(i) } } }
        }
    }
}

@Composable
private fun PageDot(i: Int, selected: Boolean, t: StyleTokens, onClick: () -> Unit) {
    val label = stringResource(R.string.tiles_page, i + 1)
    Box(
        Modifier.size(24.dp).testTag("tilesDot-$i")
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = label; this.selected = selected },
        contentAlignment = Alignment.Center,
    ) { Box(Modifier.size(if (selected) 8.dp else 6.dp).background(Color(if (selected) t.accent else t.dim), CircleShape)) }
}

/** The tiles this phone shows and what a tap or a hold does: read from Android, followed while shown. */
private class Tiles(val shown: List<QuickToggle>, val actions: ToggleActions)

@Composable
private fun rememberTiles(onClosePanel: () -> Unit): Tiles {
    val context = LocalContext.current
    val g = context.appGraph
    var on by remember(g) { mutableStateOf(readOn(g)) }
    // Which tiles this phone shows: read with the states, not on each redraw (the work profile asks Android).
    var shown by remember(g) { mutableStateOf(readShown(g)) }
    // Back from an access screen or Android's panel: read everything again.
    LifecycleResumeEffect(g) {
        on = readOn(g); shown = readShown(g)
        onPauseOrDispose { }
    }
    // Switched in Android's sheet (or anywhere, a work profile paused or back) while the panel shows: read again.
    WatchToggles { on = readOn(g); shown = readShown(g) }
    val torch by g.torch.on.collectAsState()
    val isOn = { q: QuickToggle -> if (q == QuickToggle.FLASHLIGHT) torch else q in on }
    val tap = { q: QuickToggle ->
        when (q) {
            QuickToggle.FLASHLIGHT -> g.torch.set(!torch)
            QuickToggle.DND -> if (g.dnd.granted()) g.dnd.set(QuickToggle.DND !in on) else context.startFirst(listOf(g.dnd.requestIntent()))
            QuickToggle.AUTO_ROTATE ->
                if (g.systemSettings.canWrite()) g.systemSettings.setAutoRotate(QuickToggle.AUTO_ROTATE !in on)
                else context.startFirst(listOf(g.systemSettings.requestIntent()))
            // Android refuses (leaving silent needs Do Not Disturb access): its volume sheet instead.
            QuickToggle.VOLUME -> if (!g.ringer.toggle()) g.androidPanels.open(q, context)
            QuickToggle.AUTO_SYNC -> g.autoSync.set(q !in on)
            QuickToggle.STAY_AWAKE ->
                if (g.systemSettings.canWrite()) g.stayAwake.set(q !in on)
                else context.startFirst(listOf(g.systemSettings.requestIntent()))
            // Refused (Flex UI isn't in front, over another app): Android's own switch.
            QuickToggle.WORK_APPS -> if (!g.workProfile.set(q !in on)) g.androidPanels.open(q, context)
            QuickToggle.SCREENSHOT, QuickToggle.LOCK_SCREEN, QuickToggle.POWER_MENU -> { onClosePanel(); g.globalActions.perform(q) }
            else -> g.androidPanels.open(q, context)
        }
        on = readOn(g)
    }
    return Tiles(shown, ToggleActions(isOn, tap, hold = { q -> g.androidPanels.openSettings(q, context) }))
}

/** "All tiles" under the short row, "Back" under all tiles: a chevron and the words. */
@Composable
internal fun PanelMoreButton(@StringRes label: Int, t: StyleTokens, up: Boolean, modifier: Modifier, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Icon(Glyphs.down, null, Modifier.size(16.dp).rotate(if (up) 180f else 0f), tint = Color(t.soft))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(label), fontSize = 12.sp, color = Color(t.soft))
    }
}

/** The tiles this phone has: a torch, NFC, a SIM, a work profile, Flex UI's accessibility service for the actions. */
private fun readShown(g: AppGraph): List<QuickToggle> = QuickToggle.entries.filter {
    when (it) {
        QuickToggle.FLASHLIGHT -> g.torch.available
        QuickToggle.NFC -> g.androidPanels.hasNfc
        QuickToggle.MOBILE_DATA -> g.radios.hasMobileData
        QuickToggle.WORK_APPS -> g.workProfile.present
        QuickToggle.SCREENSHOT, QuickToggle.LOCK_SCREEN, QuickToggle.POWER_MENU -> g.globalActions.available()
        else -> true
    }
}

/** The tiles that are on, read from Android each time (the torch reports its own changes; blind tiles never are). */
private fun readOn(g: AppGraph): Set<QuickToggle> = QuickToggle.entries.filterTo(mutableSetOf()) { q ->
    when (q) {
        QuickToggle.FLASHLIGHT -> false
        QuickToggle.DND -> g.dnd.on()
        QuickToggle.AUTO_ROTATE -> g.systemSettings.autoRotate()
        QuickToggle.VOLUME -> g.ringer.on()
        QuickToggle.WIFI -> g.radios.wifi()
        QuickToggle.MOBILE_DATA -> g.radios.mobileData()
        QuickToggle.BLUETOOTH -> g.radios.bluetooth()
        QuickToggle.NFC -> g.radios.nfc()
        QuickToggle.AIRPLANE -> g.radios.airplane()
        QuickToggle.BATTERY_SAVER -> g.modes.batterySaver()
        QuickToggle.LOCATION -> g.modes.location()
        QuickToggle.DARK_THEME -> g.modes.darkTheme()
        QuickToggle.DATA_SAVER -> g.modes.dataSaver()
        QuickToggle.AUTO_SYNC -> g.autoSync.on()
        QuickToggle.STAY_AWAKE -> g.stayAwake.on()
        QuickToggle.WORK_APPS -> g.workProfile.on()
        QuickToggle.HOTSPOT, QuickToggle.NIGHT_LIGHT, QuickToggle.CAST, QuickToggle.LIVE_CAPTION,
        QuickToggle.SCREENSHOT, QuickToggle.LOCK_SCREEN, QuickToggle.POWER_MENU -> false
    }
}

private class ToggleActions(val isOn: (QuickToggle) -> Boolean, val tap: (QuickToggle) -> Unit, val hold: (QuickToggle) -> Unit)

/**
 * Tiles in rows, centred: named tiles four a row in columns of at most [NAMED_CELL]; icon-only [TILE]s as many as
 * fit, up to four.
 */
@Composable
private fun ToggleGrid(shown: List<QuickToggle>, t: StyleTokens, mode: SectionMode, actions: ToggleActions, modifier: Modifier) {
    val named = mode == SectionMode.GRID
    val gap = if (named) 6.dp else 10.dp
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val cols = if (named) 4 else ((maxWidth + gap) / (TILE + gap)).toInt().coerceIn(1, 4)
        Column(
            if (named) Modifier.widthIn(max = NAMED_CELL * cols + gap * (cols - 1)).fillMaxWidth() else Modifier,
            verticalArrangement = Arrangement.spacedBy(if (named) 12.dp else 10.dp),
        ) {
            shown.chunked(cols).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    val cell = if (named) Modifier.weight(1f) else Modifier.size(TILE)
                    row.forEach { q -> ToggleTile(q, t, named, actions, cell) }
                    repeat(cols - row.size) { Spacer(cell) }
                }
            }
        }
    }
}

@Composable
private fun ToggleTile(q: QuickToggle, t: StyleTokens, named: Boolean, actions: ToggleActions, modifier: Modifier) {
    val name = stringResource(q.label)
    val on = actions.isOn(q)
    val look = tileLook(t, on)
    val shape = tileShape(t, named)
    Column(
        modifier.testTag("toggle-$q").toggleSemantics(q, on, name, named, actions),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            (if (named) Modifier.size(60.dp) else Modifier.fillMaxWidth().aspectRatio(1f))
                .then(if (look.glow) Modifier.shadow(10.dp, shape, ambientColor = Color(t.line), spotColor = Color(t.line)) else Modifier)
                .background(look.fill, shape)
                .then(if (look.border != null) Modifier.border(look.borderWidth, look.border, shape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Icon(q.glyph, null, Modifier.size(24.dp), tint = look.ink)
        }
        if (named) {
            val board = t.style == Style.BOARD
            Text(
                name,
                fontSize = if (board) 9.5.sp else 11.sp,
                color = Color(if (board) t.soft else t.fg),
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = 13.sp,
            )
        }
    }
}

@Composable
private fun ToggleRows(shown: List<QuickToggle>, t: StyleTokens, actions: ToggleActions, modifier: Modifier) {
    val shape = inkCorners(t, large = false, if (t.squareCorners) RectangleShape else RoundedCornerShape(20.dp))
    val outlined = t.style == Style.BOARD || t.style == Style.INK
    Column(
        modifier.fillMaxWidth()
            .then(if (outlined) Modifier.border(if (t.style == Style.INK) INK_LINE else 1.dp, Color(t.line), shape) else Modifier.background(Color(t.surface2), shape))
            .padding(horizontal = 12.dp, vertical = 2.dp),
    ) {
        shown.forEachIndexed { i, q ->
            val name = stringResource(q.label)
            val on = actions.isOn(q)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("toggle-$q").toggleSemantics(q, on, name, named = true, actions).padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(q.glyph, null, Modifier.size(20.dp), tint = Color(t.soft))
                Text(name, Modifier.weight(1f), fontSize = 13.5.sp, color = Color(t.fg))
                when (q.kind) {
                    TileKind.OWN -> Switch(checked = on, onCheckedChange = null, colors = flexSwitchColors())
                    TileKind.ANDROID -> Text(stringResource(if (on) R.string.toggle_on else R.string.toggle_off), Modifier.clearAndSetSemantics { }, fontSize = 12.sp, color = Color(t.dim))
                    // Android lets no app read it, or it's an action: nothing to say.
                    TileKind.BLIND, TileKind.ACTION -> Unit
                }
            }
            if (i < shown.lastIndex) HorizontalDivider(color = Color(t.line).copy(alpha = 0.35f))
        }
    }
}

/**
 * TalkBack: Flex UI's own toggles are switches; the others are buttons that say they open Android, and whether
 * they are on (not the blind ones: Android lets no app read them). Those with a settings screen say what press and
 * hold does. Icon-only tiles carry their name.
 */
@Composable
private fun Modifier.toggleSemantics(q: QuickToggle, on: Boolean, name: String, named: Boolean, actions: ToggleActions): Modifier {
    val open = stringResource(R.string.toggle_opens_android)
    val settings = stringResource(R.string.toggle_open_settings)
    val state = stringResource(if (on) R.string.toggle_on else R.string.toggle_off)
    val tap = { actions.tap(q) }
    val hold = { actions.hold(q) }
    val base = when {
        q.kind == TileKind.ACTION -> clickable(role = Role.Button, onClick = tap)
        q.opensAndroid -> combinedClickable(role = Role.Button, onClickLabel = open, onLongClickLabel = settings, onLongClick = hold, onClick = tap)
        q.hasSettings -> combinedClickable(role = Role.Switch, onLongClickLabel = settings, onLongClick = hold, onClick = tap)
            .semantics { toggleableState = ToggleableState(on) }
        else -> toggleable(value = on, role = Role.Switch, onValueChange = { tap() })
    }
    return base.semantics {
        if (!named) contentDescription = name
        if (q.kind == TileKind.ANDROID) stateDescription = state
    }
}

private class TileLook(val fill: Color, val ink: Color, val border: Color? = null, val borderWidth: Dp = 1.dp, val glow: Boolean = false)

/** The prototype's tile colours per theme, off and on. */
private fun tileLook(t: StyleTokens, on: Boolean): TileLook = when (t.style) {
    Style.BOARD -> if (on) TileLook(Color(t.line), Color(t.surface), Color(t.line), glow = true) else TileLook(Color.Transparent, Color(t.soft), Color(t.line))
    Style.PHONE, Style.TONAL -> if (on) TileLook(Color(t.accent), Color(t.accentInk)) else TileLook(Color(t.surface2), Color(t.fg))
    // Ink: an outline when off, black with a paper glyph when on.
    Style.INK -> if (on) TileLook(Color(t.fg), Color(t.background ?: t.surface)) else TileLook(Color.Transparent, Color(t.fg), Color(t.line), INK_LINE)
    // Glass: frosted white with a white edge when off, white with a deep ink glyph when on.
    Style.GLASS -> if (on) TileLook(Color.White, Color(0xFF1A1033)) else TileLook(Color(0x29FFFFFF), Color.White, Color(0x33FFFFFF))
}

private fun tileShape(t: StyleTokens, named: Boolean): Shape = when (t.style) {
    Style.BOARD -> RectangleShape
    Style.PHONE, Style.TONAL, Style.GLASS -> RoundedCornerShape(if (named) 20.dp else 24.dp)
    Style.INK -> RoundedCornerShape(if (named) 10.dp else 8.dp)
}

private val QuickToggle.glyph: ImageVector
    get() = when (this) {
        QuickToggle.FLASHLIGHT -> Glyphs.flashlight
        QuickToggle.DND -> Glyphs.dnd
        QuickToggle.AUTO_ROTATE -> Glyphs.rotate
        QuickToggle.WIFI -> Glyphs.wifi
        QuickToggle.MOBILE_DATA -> Glyphs.mobileData
        QuickToggle.BLUETOOTH -> Glyphs.bluetooth
        QuickToggle.NFC -> Glyphs.nfc
        QuickToggle.VOLUME -> Glyphs.volume
        QuickToggle.AIRPLANE -> Glyphs.plane
        QuickToggle.BATTERY_SAVER -> Glyphs.battery
        QuickToggle.LOCATION -> Glyphs.pin
        QuickToggle.DARK_THEME -> Glyphs.moon
        QuickToggle.HOTSPOT -> Glyphs.hotspot
        QuickToggle.NIGHT_LIGHT -> Glyphs.night
        QuickToggle.DATA_SAVER -> Glyphs.dataSaver
        QuickToggle.CAST -> Glyphs.cast
        QuickToggle.LIVE_CAPTION -> Glyphs.captions
        QuickToggle.AUTO_SYNC -> Glyphs.sync
        QuickToggle.STAY_AWAKE -> Glyphs.coffee
        QuickToggle.WORK_APPS -> Glyphs.work
        QuickToggle.SCREENSHOT -> Glyphs.screenshot
        QuickToggle.LOCK_SCREEN -> Glyphs.lock
        QuickToggle.POWER_MENU -> Glyphs.power
    }

@get:StringRes
private val QuickToggle.label: Int
    get() = when (this) {
        QuickToggle.FLASHLIGHT -> R.string.toggle_flashlight
        QuickToggle.DND -> R.string.toggle_dnd
        QuickToggle.AUTO_ROTATE -> R.string.toggle_rotate
        QuickToggle.WIFI -> R.string.toggle_wifi
        QuickToggle.MOBILE_DATA -> R.string.toggle_mobile_data
        QuickToggle.BLUETOOTH -> R.string.toggle_bluetooth
        QuickToggle.NFC -> R.string.toggle_nfc
        QuickToggle.VOLUME -> R.string.toggle_volume
        QuickToggle.AIRPLANE -> R.string.toggle_airplane
        QuickToggle.BATTERY_SAVER -> R.string.toggle_battery_saver
        QuickToggle.LOCATION -> R.string.toggle_location
        QuickToggle.DARK_THEME -> R.string.toggle_dark_theme
        QuickToggle.HOTSPOT -> R.string.toggle_hotspot
        QuickToggle.NIGHT_LIGHT -> R.string.toggle_night_light
        QuickToggle.DATA_SAVER -> R.string.toggle_data_saver
        QuickToggle.CAST -> R.string.toggle_cast
        QuickToggle.LIVE_CAPTION -> R.string.toggle_live_caption
        QuickToggle.AUTO_SYNC -> R.string.toggle_auto_sync
        QuickToggle.STAY_AWAKE -> R.string.toggle_stay_awake
        QuickToggle.WORK_APPS -> R.string.toggle_work_apps
        QuickToggle.SCREENSHOT -> R.string.toggle_screenshot
        QuickToggle.LOCK_SCREEN -> R.string.toggle_lock_screen
        QuickToggle.POWER_MENU -> R.string.toggle_power_menu
    }
