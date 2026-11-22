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

import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Alignment
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.BadgeStyle
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens

/** Space around each page's grid. */
internal val PAGE_PADDING_X = 10.dp
internal val PAGE_PADDING_Y = 6.dp

/**
 * One page: the layout's cells, row by row (null: an empty cell), with icons sized to the cells. A long press on empty space opens
 * the home menu where the finger is. The [dragged] app (My order) shows faded in its cell while its copy follows the finger.
 */
@Composable
internal fun PageGrid(apps: List<AppEntry?>, page: Int, state: HomeUiState, actions: HomeActions, modifier: Modifier = Modifier, dragged: AppKey? = null) {
    val (cols, rows) = state.grid
    val openMenu = actions.onHomeMenu
    var where by remember { mutableStateOf<LayoutCoordinates?>(null) }
    BoxWithConstraints(
        modifier.fillMaxSize().onGloballyPositioned { where = it }
            .pointerInput(openMenu) {
                detectTapGestures(onLongPress = { at -> (where?.localToRoot(at) ?: at).let { openMenu(it.x, it.y) } })
            }
            .padding(horizontal = PAGE_PADDING_X, vertical = PAGE_PADDING_Y),
    ) {
        val icon = iconSizeFor(maxWidth / cols, maxHeight / rows)
        Column(Modifier.fillMaxSize()) {
            for (r in 0 until rows) {
                Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    for (c in 0 until cols) {
                        val entry = apps.getOrNull(r * cols + c)
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            if (entry != null) {
                                val faded = if (entry.key == dragged) Modifier.alpha(0.3f) else Modifier
                                AppCell(entry, state, actions.onLaunch, actions.onPopup, Modifier.testTag("cell-page$page").then(faded), iconSize = icon)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Icons grow with the cells (tablets, unfolded foldables) within 40–72 dp: about 52 dp on a typical phone. */
internal fun iconSizeFor(cellWidth: Dp, cellHeight: Dp): Dp = min(cellWidth * 0.66f, cellHeight * 0.55f).coerceIn(40.dp, 72.dp)

/** A mouse right-click: [action] instead of the tap underneath (taken before the tap sees the press). */
internal fun Modifier.onRightClick(key: Any, action: () -> Unit): Modifier = pointerInput(key) {
    awaitEachGesture {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
            event.changes.forEach { it.consume() }
            action()
        }
    }
}

/** An app: its icon, and its name below unless [label] is false (the dock), when the name is only for TalkBack. */
@Composable
internal fun AppCell(
    entry: AppEntry,
    state: HomeUiState,
    onLaunch: (AppKey) -> Unit,
    /** Long press and right-click; null for none (the app picker). */
    onPopup: ((AppKey) -> Unit)?,
    modifier: Modifier = Modifier,
    label: Boolean = true,
    iconSize: Dp = 52.dp,
    /**
     * The names' colour where the cell sits (a layer's text); null on the home background, where the names take
     * [onWall] and the icon tells a known background (Big Board's grid, Ink's paper) from a photo wallpaper itself.
     */
    labelColour: Color? = null,
    labelShadow: Boolean = true,
) {
    val t = state.tokens
    val count = state.badges[entry.key] ?: 0
    // Preview: the label shows the latest notification; TalkBack hears the app's name before it.
    val preview = state.previews[entry.key]?.takeIf { label && count > 0 && state.settings.badge == BadgeStyle.PREVIEW }
    val notifications = if (count > 0) pluralStringResource(R.plurals.badge_notifications, count, count) else null
    val named = Modifier.semantics {
        if (!label) contentDescription = entry.label
        if (preview != null) contentDescription = "${entry.label}, $preview"
        if (notifications != null) stateDescription = notifications
    }
    Column(
        modifier.then(if (onPopup != null) Modifier.onRightClick(entry.key) { onPopup(entry.key) } else Modifier)
            .combinedClickable(
                onLongClickLabel = if (onPopup != null) stringResource(R.string.popup_open) else null,
                onLongClick = onPopup?.let { { it(entry.key) } },
                onClick = { onLaunch(entry.key) },
            )
            .then(named).padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppIcon(entry, iconSize, state.settings, t, badge = count, bareGlyph = labelColour)
        val names = labelColour ?: onWall(t)
        if (label) {
            Text(
                preview ?: entry.label,
                style = labelStyle(t).let { if (labelShadow) it else it.copy(shadow = null) },
                color = names,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Text drawn straight on the home background (the prototype's --ph-on-wall). */
internal fun onWall(t: StyleTokens): Color = when {
    t.background == null -> Color.White
    t.style == Style.BOARD -> Color(t.soft)
    else -> Color(t.fg)
}

/** App names: the prototype's label sizes, with a shadow over the wallpaper and Board's blue glow. */
@Composable
internal fun labelStyle(t: StyleTokens): TextStyle {
    val base = MaterialTheme.typography.labelSmall
    val size = when (t.style) { Style.BOARD -> 10.5.sp; Style.TONAL, Style.GLASS -> 11.5.sp; Style.PHONE, Style.INK -> 12.sp }
    val shadow = when {
        t.style == Style.BOARD -> Shadow(Color(0x4D2F8CFF), Offset.Zero, 4f)
        t.background == null -> Shadow(Color(0x73000000), Offset(0f, 1f), 3f)
        else -> null
    }
    return base.copy(
        fontSize = size,
        // Tonal's names are Roboto Flex at 400, as the prototype's; the others at 500.
        fontWeight = if (t.style == Style.TONAL) FontWeight.Normal else FontWeight.Medium,
        shadow = shadow,
    )
}
