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

import io.github.rejeb.flexui.theme.INK_LINE
import io.github.rejeb.flexui.theme.inkCorners
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.panel.system.VolumeControl
import io.github.rejeb.flexui.panel.system.startFirst
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Brightness and volume (owner, 2026-12-06: both on the main view), one pill under the other.
 * Brightness: the prototype's pill with a sun and a slider, plus Auto. Without "Modify system settings" it says
 * why and offers Allow, which opens Android's screen for it. Moving the slider switches Auto off, so the change shows.
 * Volume: media volume, which needs no access; hidden where the maker fixed the volume.
 */
@Composable
internal fun BrightnessSection(t: StyleTokens, modifier: Modifier = Modifier) {
    val volume = LocalContext.current.appGraph.volume
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BrightnessRow(t)
        if (!volume.fixed) VolumeRow(t, volume)
    }
}

@Composable
private fun BrightnessRow(t: StyleTokens) {
    val context = LocalContext.current
    val s = context.appGraph.systemSettings
    var canWrite by remember(s) { mutableStateOf(s.canWrite()) }
    var auto by remember(s) { mutableStateOf(s.autoBrightness()) }
    var level by remember(s) { mutableFloatStateOf(toSlider(s.brightness(), s.maxBrightness)) }
    LifecycleResumeEffect(s) {
        canWrite = s.canWrite(); auto = s.autoBrightness(); level = toSlider(s.brightness(), s.maxBrightness)
        onPauseOrDispose { }
    }
    Row(Modifier.sliderPill(t), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Glyphs.sun, null, Modifier.size(20.dp), tint = Color(t.fg))
        if (!canWrite) {
            Text(stringResource(R.string.brightness_needs_access), Modifier.weight(1f).padding(vertical = 8.dp), style = MaterialTheme.typography.bodySmall, color = Color(t.fg))
            TextButton(onClick = { context.startFirst(listOf(s.requestIntent())) }) { Text(stringResource(R.string.brightness_allow)) }
        } else {
            val label = stringResource(R.string.section_brightness)
            Slider(
                value = level,
                onValueChange = { f ->
                    level = f
                    if (auto) { s.setAutoBrightness(false); auto = false }
                    s.setBrightness(fromSlider(f, s.maxBrightness))
                },
                modifier = Modifier.weight(1f).testTag("brightness").semantics { contentDescription = label },
                colors = sliderColors(t),
            )
            FilterChip(selected = auto, onClick = { s.setAutoBrightness(!auto); auto = s.autoBrightness() }, label = { Text(stringResource(R.string.brightness_auto)) })
        }
    }
}

/** Media volume, read again on resume and each time a volume key (or another app) moves it while shown. */
@Composable
private fun VolumeRow(t: StyleTokens, volume: VolumeControl) {
    val context = LocalContext.current.applicationContext
    var level by remember(volume) { mutableIntStateOf(volume.level()) }
    LifecycleResumeEffect(volume) {
        level = volume.level()
        onPauseOrDispose { }
    }
    LifecycleStartEffect(volume) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { level = volume.level() }
        }
        // Not in the public SDK, but Android sends it on every volume change; only Android sends it.
        ContextCompat.registerReceiver(context, receiver, IntentFilter(VOLUME_CHANGED), ContextCompat.RECEIVER_EXPORTED)
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }
    val label = stringResource(R.string.slider_volume)
    val max = volume.max.coerceAtLeast(1)
    Row(Modifier.sliderPill(t), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Glyphs.volume, null, Modifier.size(20.dp), tint = Color(t.fg))
        Slider(
            value = level.toFloat() / max,
            onValueChange = { f -> level = (f * max).roundToInt(); volume.set(level) },
            modifier = Modifier.weight(1f).padding(end = 8.dp).testTag("volume").semantics { contentDescription = label },
            colors = sliderColors(t),
        )
    }
}

private const val VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"

/** The prototype's pill: outlined in Big Board and Ink, filled a step above the panel otherwise. */
private fun Modifier.sliderPill(t: StyleTokens): Modifier {
    val shape = inkCorners(t, large = false, if (t.squareCorners) RectangleShape else RoundedCornerShape(28.dp))
    val outlined = t.style == Style.BOARD || t.style == Style.INK
    return fillMaxWidth().heightIn(min = 56.dp)
        .then(if (outlined) Modifier.border(if (t.style == Style.INK) INK_LINE else 1.dp, Color(t.line), shape) else Modifier.background(Color(t.surface2), shape))
        .padding(start = 16.dp, end = 8.dp)
}

@Composable
private fun sliderColors(t: StyleTokens) = SliderDefaults.colors(
    thumbColor = Color(t.accent), activeTrackColor = Color(t.accent),
    inactiveTrackColor = Color(t.line).copy(alpha = 0.4f),
)

/** The slider runs on a square curve, as Android's own does, so its low end gets most of the travel. */
internal fun toSlider(value: Int, max: Int): Float = sqrt(value.coerceIn(0, max).toFloat() / max)
/** Never fully dark: at least 1. */
internal fun fromSlider(f: Float, max: Int): Int = (f.coerceIn(0f, 1f).pow(2) * max).roundToInt().coerceAtLeast(1)
