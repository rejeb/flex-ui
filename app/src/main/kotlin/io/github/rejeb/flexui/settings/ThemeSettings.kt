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

import io.github.rejeb.flexui.theme.LocalFlexTokens
import io.github.rejeb.flexui.home.AppIcon
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.wallpaper.FlexWall
import io.github.rejeb.flexui.wallpaper.wall
import io.github.rejeb.flexui.wallpaper.seed
import androidx.annotation.StringRes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.wallpaper.FlexWallpaper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * The Theme screen: Phone (the default), Big Board, Tonal, Ink and Glass, each a card with a small preview, then the row that
 * opens the Icons screen ([sample]: the app its small preview shows). A theme is only the look; the drawer and the search
 * bar stay Home screen settings.
 */
@Composable
fun ThemeSettings(
    s: FlexSettings,
    onChange: ((FlexSettings) -> FlexSettings) -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (SettingsScreen) -> Unit = {},
    wallpaper: FlexWallpaper = LocalContext.current.appGraph.wallpaper,
    sample: AppEntry? = null,
) {
    // Flex UI's wallpapers set now, looked at again on every return: the user may have set (or left) one in Android's
    // preview. Tonal's card takes the wallpaper's colour, read again on each return too.
    var set by remember { mutableStateOf(FlexWall.entries.filter(wallpaper::isActive).toSet()) }
    var seed by remember { mutableStateOf(wallpaper.seed()) }
    LifecycleResumeEffect(wallpaper) { set = FlexWall.entries.filter(wallpaper::isActive).toSet(); seed = wallpaper.seed(); onPauseOrDispose {} }
    Column(modifier.verticalScroll(rememberScrollState())) {
        SettingsGroup(null) {
            Column(Modifier.selectableGroup()) {
                Style.entries.forEach { style ->
                    ThemeCard(style, s.style == style, seed) {
                        onChange { it.copy(style = style) }
                        // Big Board's and Ink's backgrounds are the phone's wallpaper; Phone, Tonal and Glass leave it to Android.
                        style.wall()?.let { w -> if (!wallpaper.isActive(w)) wallpaper.offer(w) }
                    }
                    // What Phone can't follow belongs to the phone's own home screen.
                    if (style == Style.PHONE) {
                        Text(
                            stringResource(R.string.theme_phone_more), Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            val wall = s.style.wall()
            if (wall != null && wall !in set) {
                val (title, sub) = when (wall) {
                    FlexWall.BOARD -> R.string.theme_board_wallpaper to R.string.theme_board_wallpaper_sub
                    FlexWall.INK -> R.string.theme_ink_wallpaper to R.string.theme_ink_wallpaper_sub
                }
                NavRow(stringResource(title), stringResource(sub), selected = false) { wallpaper.offer(wall) }
            }
        }
        IconsRow(s, sample, onOpen)
    }
}

/**
 * Icons: one row naming the shape and the style in use (the theme's own until others are picked for it), with the
 * [sample] app drawn in them and an arrow, opening the Icons screen.
 */
@Composable
private fun IconsRow(s: FlexSettings, sample: AppEntry?, onOpen: (SettingsScreen) -> Unit) {
    SettingsGroup(null) {
        Box(Modifier.testTag("iconsRow")) {
            NavRow(
                stringResource(R.string.theme_icons),
                stringResource(R.string.theme_icons_sub, stringResource(Styles.shapeFor(s).label), stringResource(Styles.iconStyleFor(s).label)),
                selected = false,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (sample != null) AppIcon(sample, 24.dp, s, LocalFlexTokens.current, bareGlyph = MaterialTheme.colorScheme.onSurface)
                        Chevron()
                    }
                },
            ) { onOpen(SettingsScreen.ICONS) }
        }
    }
}

@get:StringRes
internal val IconShape.label: Int
    get() = when (this) {
        IconShape.CIRCLE -> R.string.shape_circle
        IconShape.SQUIRCLE -> R.string.shape_squircle
        IconShape.SQUARE -> R.string.shape_square
        IconShape.NONE -> R.string.shape_none
    }

/** A theme: its preview, name and what it is; the whole card picks it. */
@Composable
internal fun ThemeCard(style: Style, selected: Boolean, seed: Int?, onPick: () -> Unit) {
    val colours = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
            .then(if (selected) Modifier.border(2.dp, colours.primary, MaterialTheme.shapes.medium) else Modifier),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) colours.secondaryContainer else colours.surfaceContainer,
    ) {
        Row(
            Modifier.selectable(selected, role = Role.RadioButton, onClick = onPick).testTag("theme-${style.name}").padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ThemePreview(style, seed)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(style.label), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(style.note), style = MaterialTheme.typography.bodySmall, color = colours.onSurfaceVariant)
            }
            RadioButton(selected, onClick = null)
        }
    }
}

@get:StringRes
private val Style.note: Int
    get() = when (this) {
        Style.PHONE -> R.string.theme_phone_note
        Style.BOARD -> R.string.theme_board_note
        Style.TONAL -> R.string.theme_tonal_note
        Style.INK -> R.string.theme_ink_note
        Style.GLASS -> R.string.theme_glass_note
    }
