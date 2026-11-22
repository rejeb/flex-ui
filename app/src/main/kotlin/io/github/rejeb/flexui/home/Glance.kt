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

import io.github.rejeb.flexui.theme.clockFontFamily
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.rejeb.flexui.core.info.InfoValue
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.theme.fontFamily
import io.github.rejeb.flexui.theme.glanceDate
import io.github.rejeb.flexui.theme.glanceTime
import io.github.rejeb.flexui.theme.LocalStillPreview

/**
 * The top of the home screen, the prototype's "glance": the time [now], and under it the date and the [info] items that
 * fit, in the theme's font. Phone: the phone's font over the wallpaper; Big Board: IBM Plex Mono with a soft blue glow
 * and a blinking red cursor; Tonal, Ink and Glass: Roboto Flex, Space Grotesk and Manrope. TalkBack reads the time and date as one item; the cursor is decoration.
 */
@Composable
fun Glance(t: StyleTokens, now: Long, modifier: Modifier = Modifier, info: List<InfoValue> = emptyList()) {
    val locale = LocalConfiguration.current.locales[0]
    val is24 = DateFormat.is24HourFormat(LocalContext.current)
    val board = t.style == Style.BOARD
    val shadow = with(LocalDensity.current) {
        when {
            board -> Shadow(Color(0x4D2F8CFF), Offset.Zero, 10.dp.toPx())
            // Over the wallpaper; Ink's black ink sits on its paper without one.
            t.background == null -> Shadow(Color(0x73000000), Offset(0f, 1.dp.toPx()), 3.dp.toPx())
            else -> null
        }
    }
    val colour = if (board) Color(t.fg) else onWall(t)
    val time = clockStyle(t).copy(color = colour, shadow = shadow)
    val date = glanceLineStyle(t).copy(color = if (board) Color(t.dim) else colour.copy(alpha = 0.92f), shadow = if (board) null else shadow)
    Column(modifier.fillMaxWidth().testTag("glance")) {
        Column(Modifier.padding(start = GLANCE_SIDE, end = GLANCE_SIDE, top = 18.dp, bottom = 6.dp).testTag("glanceClock").semantics(mergeDescendants = true) {}) {
            Row {
                Text(glanceTime(now, is24, locale), Modifier.testTag("glanceTime"), style = time)
                if (board) Cursor(time.copy(color = Color(t.accent)))
            }
            InfoLineView(glanceDate(now, locale), info, date, Modifier.padding(top = 6.dp))
        }
    }
}

/** The time's type (font, weight, size, spacing), without its colour and shadow. */
internal fun clockStyle(t: StyleTokens): TextStyle {
    val board = t.style == Style.BOARD
    return TextStyle(
        fontFamily = clockFontFamily(t.displayFont), fontWeight = when (t.style) { Style.TONAL, Style.GLASS -> FontWeight.Light; Style.INK -> FontWeight.Medium; else -> FontWeight.Normal }, fontSize = if (board) CLOCK_BOARD else CLOCK_PHONE, lineHeight = if (board) CLOCK_BOARD else CLOCK_PHONE,
        letterSpacing = when (t.style) { Style.BOARD -> 0.04.em; Style.INK -> (-0.03).em; else -> (-0.01).em },
    )
}

/** The line under the time's type (font, size, spacing), without its colour: the home screen and its preview share it. */
internal fun glanceLineStyle(t: StyleTokens): TextStyle {
    val board = t.style == Style.BOARD
    return TextStyle(fontFamily = fontFamily(t.bodyFont), fontSize = if (board) 11.5.sp else 13.sp, letterSpacing = if (board) 0.08.em else 0.em)
}

/** The space left and right of the time and its line. */
internal val GLANCE_SIDE = 24.dp

/** The clock's size: small, so the top takes little of the screen. */
internal val CLOCK_PHONE = 40.sp
internal val CLOCK_BOARD = 48.sp

/** Half of the cursor's one-second blink. */
private const val BLINK_MS = 500L

/** Big Board's `_`, on for half a second and off for half a second, as the prototype's. */
@Composable
private fun Cursor(style: TextStyle) {
    // The still preview: shown steady, no animation running.
    if (LocalStillPreview.current != null) return Text("_", Modifier.testTag("glanceCursor").clearAndSetSemantics {}, style = style)
    // Two redraws a second, only while the home screen shows: an infinite animation would ask for every frame
    // (60–120 a second) to change the alpha twice, and keep the screen from dropping to its low refresh rate.
    var shown by remember { mutableStateOf(true) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                shown = true
                delay(BLINK_MS)
                shown = false
                delay(BLINK_MS)
            }
        }
    }
    // Read in the layer only: each blink redraws the "_", nothing is composed again.
    Text("_", Modifier.testTag("glanceCursor").clearAndSetSemantics {}.graphicsLayer { alpha = if (shown) 1f else 0f }, style = style)
}
