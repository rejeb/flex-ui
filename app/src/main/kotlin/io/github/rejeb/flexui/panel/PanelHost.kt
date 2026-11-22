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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import io.github.rejeb.flexui.core.settings.PanelSection
import androidx.compose.foundation.BorderStroke
import io.github.rejeb.flexui.core.style.GlassTints
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.theme.inkEdge
import io.github.rejeb.flexui.theme.inkCorners
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.settings.settingsBackdrop
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import io.github.rejeb.flexui.appGraph
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.home.PanelSide
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeUiState

/**
 * Flex UI's pull-down panel: a card from the top, or from its own edge in the Two sides layout, at most 480 dp wide
 * so it stays a card on tablets. Tapping outside closes it.
 */
/**
 * The same everywhere (owner, 2026-11-22): on the home screen, over apps and on the lock screen the panel covers the
 * screen with a blend of the wallpaper's main colours ([lockScreen]: the lock screen wallpaper's), read once when it
 * opens. Never see-through, so nothing behind shows (the app, the phone's menu closing).
 */
@Composable
fun PanelHost(
    state: HomeUiState, side: PanelSide?, actions: HomeActions, modifier: Modifier = Modifier, lockScreen: Boolean = false,
    allTiles: Boolean = false,
) {
    val t = state.tokens
    val wallpaper = rememberWallpaperColors(lockScreen)
    val closeDistance = with(LocalDensity.current) { CLOSE_SWIPE.toPx() }
    // The second slide down shows all tiles, where this panel (or half) has the quick toggles (owner, 2026-12-06).
    val canShowAllTiles = !allTiles && PanelSection.TOGGLES in panelSections(state, side)
    val back by rememberUpdatedState(actions.onBack)
    val showAllTiles by rememberUpdatedState(if (canShowAllTiles) actions.onAllTiles else null)
    // A slide past CLOSE_SWIPE: up goes back (closes, or from all tiles to the first slide), down shows all tiles.
    val slid = { moved: Float -> if (moved < -closeDistance) back() else if (moved > closeDistance) showAllTiles?.invoke() }
    // What a swipe leaves over once the panel's list has scrolled to its end (or had nothing to scroll).
    val leftover = remember(closeDistance) {
        object : NestedScrollConnection {
            var moved = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) moved += available.y
                return Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                slid(moved)
                moved = 0f
                return Velocity.Zero
            }
        }
    }
    // A swipe anywhere (on the panel or outside it); lists inside the panel scroll first.
    Box(modifier.fillMaxSize().nestedScroll(leftover).pointerInput(closeDistance) {
        var moved = 0f
        detectVerticalDragGestures(
            onDragStart = { moved = 0f },
            onDragEnd = { slid(moved) },
        ) { change, dy -> moved += dy; change.consume() }
    }) {
        Box(
            Modifier.fillMaxSize().background(panelBackdrop(t, wallpaper)).testTag("panelScrim")
                .clickable(interactionSource = null, indication = null, onClickLabel = stringResource(R.string.panel_close), onClick = actions.onBack),
        )
        val align = when (side) {
            PanelSide.LEFT -> Alignment.TopStart
            PanelSide.RIGHT -> Alignment.TopEnd
            null -> Alignment.TopCenter
        }
        // Ink: the card in paper with a black edge. Glass: the strong deep tint with a white edge, over the opaque blend:
        // nothing is blurred behind the panel, and on a light blend the lighter tint left its dim text unreadable.
        val shape = inkCorners(t, large = true, if (t.squareCorners) RectangleShape else RoundedCornerShape(28.dp))
        Surface(
            Modifier.align(align).windowInsetsPadding(WindowInsets.safeDrawing).padding(8.dp)
                .widthIn(max = 480.dp).fillMaxWidth().heightIn(min = 160.dp).testTag("panel").inkEdge(t, shape),
            shape = shape,
            color = when {
                t.style == Style.INK -> Color(t.background ?: t.surface)
                t.frosted -> Color(GlassTints.LAYER_SOLID)
                else -> Color(t.surface)
            },
            border = if (t.frosted) BorderStroke(1.dp, Color(GlassTints.EDGE)) else null,
            contentColor = Color(t.fg),
        ) { PanelContent(state, side, actions, allTiles) }
    }
}

/** How far a swipe up must go to close the panel. */
private val CLOSE_SWIPE = 48.dp

/** The wallpaper's main colours, read once per panel (no listening while it shows). */
@Composable
internal fun rememberWallpaperColors(lock: Boolean): List<Int>? {
    val wallpaper = LocalContext.current.appGraph.wallpaper
    return remember(lock) { wallpaper.colors(lock) }
}

/** Behind the panel: a blend of the wallpaper's [colors], always opaque; the theme's own background when unknown. */
internal fun panelBackdrop(t: StyleTokens, colors: List<Int>?): Brush {
    val c = colors.orEmpty().map { Color(it).copy(alpha = 1f) }
    return when (c.size) {
        0 -> SolidColor(settingsBackdrop(t).copy(alpha = 1f))
        1 -> SolidColor(c[0])
        else -> Brush.linearGradient(c)
    }
}
