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

import io.github.rejeb.flexui.theme.inkCorners
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.notify.ListenerState
import io.github.rejeb.flexui.panel.system.MediaNow

/**
 * Media: what plays and which app plays it, with previous, play/pause and next. Media sessions need notification access; without it the section says so.
 */
@Composable
internal fun MediaSection(state: HomeUiState, modifier: Modifier = Modifier) {
    val source = LocalContext.current.appGraph.media
    LaunchedEffect(source, state.listener) { source.refresh() }
    LifecycleResumeEffect(source) {
        source.refresh()
        onPauseOrDispose { }
    }
    val now by source.now.collectAsState()
    val t = state.tokens
    val m = now
    when {
        state.listener == ListenerState.NO_ACCESS -> Text(stringResource(R.string.media_needs_access), modifier, style = MaterialTheme.typography.bodyMedium, color = Color(t.dim))
        m == null -> Text(stringResource(R.string.media_nothing), modifier, style = MaterialTheme.typography.bodyMedium, color = Color(t.dim))
        else -> BoxWithConstraints(modifier.fillMaxWidth()) {
            // Narrow (small phones, Split's column): the controls go under the title rather than squeezing it.
            val narrow = maxWidth < 300.dp
            val track = @Composable { m2: MediaNow, mod: Modifier ->
                Row(mod, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (narrow) 10.dp else 12.dp)) {
                    Art(t, if (narrow) 44.dp else 52.dp)
                    Column(Modifier.weight(1f)) {
                        Text(m2.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color(t.fg))
                        Text(m2.app, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color(t.dim))
                    }
                    if (!narrow) Controls(m2, t, source::previous, source::playPause, source::next)
                }
            }
            if (narrow) Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                track(m, Modifier.fillMaxWidth())
                Controls(m, t, source::previous, source::playPause, source::next)
            } else track(m, Modifier.fillMaxWidth())
        }
    }
}

/**
 * The cover's fill, from the style's accent, and its note's colour (Big Board's cover is an outline instead). Glass's
 * accent is white: its cover stays light, with the note in the accent's ink (final review: white on white).
 */
internal fun mediaCover(t: io.github.rejeb.flexui.core.style.StyleTokens): Pair<List<Color>, Color> {
    val accent = Color(t.accent)
    return if (t.frosted) listOf(accent, lerp(accent, Color(t.accentInk), 0.25f)) to Color(t.accentInk)
    else listOf(accent, lerp(accent, Color.Black, 0.55f)) to Color.White
}

/** The play button's fill and glyph: Glass's glyph is the deep ink on white (the prototype's `.m-play`), not its see-through surface. */
internal fun mediaPlayColours(t: io.github.rejeb.flexui.core.style.StyleTokens): Pair<Color, Color> = when {
    t.style == Style.BOARD -> Color(t.accent) to Color(t.accentInk)
    t.frosted -> Color(t.fg) to Color(t.accentInk)
    else -> Color(t.fg) to Color(t.surface)
}

/** The cover: the style's accent with a note (Board: an outline). */
@Composable
internal fun Art(t: io.github.rejeb.flexui.core.style.StyleTokens, size: androidx.compose.ui.unit.Dp) {
    val board = t.style == Style.BOARD
    val shape = if (board) RectangleShape else inkCorners(t, large = false, RoundedCornerShape(12.dp))
    val accent = Color(t.accent)
    val (fill, note) = mediaCover(t)
    Box(
        Modifier.size(size).testTag("mediaArt").then(
            if (board) Modifier.border(1.dp, accent, shape)
            else Modifier.background(Brush.linearGradient(fill), shape),
        ),
        contentAlignment = Alignment.Center,
    ) { Icon(Glyphs.music, null, Modifier.size(26.dp), tint = if (board) accent else note) }
}

@Composable
private fun Controls(
    m: MediaNow, t: io.github.rejeb.flexui.core.style.StyleTokens,
    previous: () -> Unit, playPause: () -> Unit, next: () -> Unit,
) {
    val board = t.style == Style.BOARD
    val (fill, glyph) = mediaPlayColours(t)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Control(Glyphs.previous, stringResource(R.string.media_previous), Color(t.fg), previous)
        IconButton(
            onClick = playPause,
            colors = IconButtonDefaults.iconButtonColors(containerColor = fill, contentColor = glyph),
            shape = if (board) RectangleShape else CircleShape,
        ) {
            Icon(if (m.playing) Glyphs.pause else Glyphs.play, stringResource(if (m.playing) R.string.media_pause else R.string.media_play), Modifier.size(18.dp))
        }
        Control(Glyphs.next, stringResource(R.string.media_next), Color(t.fg), next)
    }
}

@Composable
private fun Control(glyph: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(glyph, label, Modifier.size(18.dp), tint = tint) }
}
