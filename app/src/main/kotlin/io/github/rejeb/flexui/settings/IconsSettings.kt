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

import androidx.compose.ui.graphics.SolidColor
import io.github.rejeb.flexui.core.style.StyleTokens
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.semantics
import androidx.annotation.StringRes
import io.github.rejeb.flexui.core.settings.theme
import io.github.rejeb.flexui.core.settings.IconStyle
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.home.AppIcon
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.home.composeShape
import io.github.rejeb.flexui.home.labelStyle
import io.github.rejeb.flexui.home.onWall
import io.github.rejeb.flexui.panel.panelBackdrop
import io.github.rejeb.flexui.panel.rememberWallpaperColors

/** How many home apps the preview shows: two rows of four. */
private const val PREVIEW_APPS = 8
private const val PREVIEW_COLS = 4

/**
 * The Icons screen (owner, 2026-11-28), like Wallpaper & style › Icons: a preview of the home in the shape and style in
 * use, then the four shapes drawn and named, then the six styles drawn as Flex UI's icon with no text, then a note. Each
 * theme starts on its own shape and style ([Styles.ownShape], [Styles.ownIconStyle]) and keeps the ones picked for it;
 * picking changes the preview and the home at once.
 */
@Composable
internal fun IconsSettings(state: HomeUiState, onChange: ((FlexSettings) -> FlexSettings) -> Unit, modifier: Modifier = Modifier) {
    val shape = Styles.shapeFor(state.settings)
    val style = Styles.iconStyleFor(state.settings)
    Column(modifier.verticalScroll(rememberScrollState())) {
        ShapePreview(state)
        SettingsGroup(stringResource(R.string.icons_shape)) {
            Row(Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 2.dp, vertical = 8.dp)) {
                IconShape.entries.forEach { option ->
                    ShapeOption(option, option == shape, Modifier.weight(1f)) { onChange { it.copy(iconShapes = it.iconShapes + (it.style to option)) } }
                }
            }
        }
        SettingsGroup(stringResource(R.string.icons_style)) {
            Row(Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 2.dp, vertical = 8.dp)) {
                IconStyle.entries.forEach { option ->
                    StyleOption(state, option, option == style, Modifier.weight(1f)) { onChange { it.copy(iconStyles = it.iconStyles + (it.style to option)) } }
                }
            }
        }
        Text(
            stringResource(R.string.icons_note), Modifier.padding(horizontal = 20.dp, vertical = 4.dp).testTag("iconsNote"),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The app each style is shown with: Flex UI's own icon, from the apps list ([own]: Flex UI's package; its settings
 * have a launcher entry), since every camera icon looked alike in every style (owner, 2026-11-29); else the bottom
 * row's first app, else the first home app.
 */
internal fun styleSample(state: HomeUiState, own: String): AppEntry? =
    state.apps.firstOrNull { it.key.packageName == own } ?: state.dock.firstOrNull() ?: state.pages.firstOrNull()?.firstNotNullOfOrNull { it }

/** A style's name, for TalkBack and the Theme screen's row: Normal, or its theme's. */
@get:StringRes
internal val IconStyle.label: Int
    get() = theme?.label ?: R.string.style_normal

/**
 * The preview's background: the wallpaper's colours; without them, the theme's own background (Big Board's grid,
 * Ink's paper), else a dark stand-in, so the white names over a photo wallpaper still read.
 */
internal fun previewBackdrop(t: StyleTokens, colors: List<Int>?): Brush = when {
    !colors.isNullOrEmpty() -> panelBackdrop(t, colors)
    t.background != null -> SolidColor(Color(t.background!!))
    else -> Brush.linearGradient(listOf(Color(0xFF2B2D31), Color(0xFF16171A)))
}

/** What the preview shows: the first home page's first [PREVIEW_APPS] apps, then the bottom row. */
internal fun previewApps(state: HomeUiState): Pair<List<AppEntry>, List<AppEntry>> =
    state.pages.firstOrNull().orEmpty().filterNotNull().take(PREVIEW_APPS) to state.dock

/**
 * The home in miniature: real icons in the shape in use, with their names, on the panel's blend of the wallpaper's
 * colours (settings can't show the wallpaper itself: Android 13+ doesn't let Play apps read it). One picture for TalkBack.
 */
@Composable
private fun ShapePreview(state: HomeUiState) {
    val (home, dock) = previewApps(state)
    val description = stringResource(R.string.icon_shape_preview)
    Column(
        Modifier.padding(horizontal = 26.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(previewBackdrop(state.tokens, rememberWallpaperColors(lock = false)))
            .clearAndSetSemantics { contentDescription = description; testTag = "iconsPreview" }
            .padding(horizontal = 12.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        home.chunked(PREVIEW_COLS).forEach { PreviewRow(it, state, names = true) }
        Spacer(Modifier.height(12.dp))
        PreviewRow(dock, state, names = false)
    }
}

@Composable
private fun PreviewRow(apps: List<AppEntry>, state: HomeUiState, names: Boolean) {
    val t = state.tokens
    Row(Modifier.fillMaxWidth()) {
        apps.forEach { app ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppIcon(app, 44.dp, state.settings, t)
                if (names) Text(app.label, style = labelStyle(t).copy(fontSize = 10.5.sp), color = onWall(t), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // A short row keeps the four columns.
        repeat((PREVIEW_COLS - apps.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
    }
}

/** One shape: drawn, named under it, ringed when picked. A radio button for TalkBack. */
@Composable
private fun ShapeOption(shape: IconShape, selected: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val ring = RoundedCornerShape(18.dp)
    Column(
        modifier.padding(horizontal = 1.dp).clip(ring)
            .then(if (selected) Modifier.border(2.dp, c.primary, ring) else Modifier)
            .selectable(selected, role = Role.RadioButton, onClick = onPick).testTag("shape-${shape.name}")
            .padding(top = 10.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ShapeMark(shape, 36.dp, if (selected) c.primary else c.onSurfaceVariant.copy(alpha = 0.35f))
        // Five in a row: on a small phone, in Big Board's wide font or in large text, the name shrinks to fit whole.
        val label = MaterialTheme.typography.labelMedium
        BasicText(
            stringResource(shape.label), Modifier.padding(horizontal = 2.dp),
            style = label.copy(color = if (selected) c.onSurface else c.onSurfaceVariant, fontWeight = if (selected) FontWeight.SemiBold else null),
            maxLines = 1, softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = label.fontSize, stepSize = 0.5.sp),
        )
    }
}

/**
 * One style: the sample app's icon drawn in it, 40 dp, in the shape in use, no text; ringed when picked. A radio
 * button named for TalkBack. Under None, the bare glyphs read against the card ([AppIcon]'s bareGlyph).
 */
@Composable
private fun StyleOption(state: HomeUiState, option: IconStyle, selected: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val ring = RoundedCornerShape(18.dp)
    val name = stringResource(option.label)
    val s = state.settings
    val shown = s.copy(iconStyles = s.iconStyles + (s.style to option))
    Box(
        modifier.padding(horizontal = 1.dp).clip(ring)
            .then(if (selected) Modifier.border(2.dp, c.primary, ring) else Modifier)
            .selectable(selected, role = Role.RadioButton, onClick = onPick)
            .semantics { contentDescription = name }.testTag("style-${option.name}")
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val sample = styleSample(state, LocalContext.current.packageName)
        if (sample != null) AppIcon(sample, 40.dp, shown, state.tokens, bareGlyph = c.onSurface) else Spacer(Modifier.size(40.dp))
    }
}

/** A shape filled in [colour]. None has no fill: an app mark (a 3 × 3 grid of dots) in the colour, as faint as it. */
@Composable
internal fun ShapeMark(shape: IconShape, size: Dp, colour: Color) {
    if (shape == IconShape.NONE) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 14
            listOf(0.3f, 0.5f, 0.7f).forEach { y -> listOf(0.3f, 0.5f, 0.7f).forEach { x -> drawCircle(colour, r, Offset(this.size.width * x, this.size.height * y)) } }
        }
    } else {
        Box(Modifier.size(size).background(colour, composeShape(shape)))
    }
}
