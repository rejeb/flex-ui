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

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The prototype's line glyphs (24 × 24, stroke 1.7, round ends), tinted by the Icon that draws them. */
internal object Glyphs {
    val flashlight by lazy { glyph("flashlight", "M8 3.5h8v3l-2 4V20.5h-4V10.5l-2-4z", "M8 6.5h8M12 13.5v2") }
    val dnd by lazy { glyph("dnd", circle(12f, 12f, 8.5f), "M7.5 12h9") }
    val rotate by lazy { glyph("rotate", "M19 12a7 7 0 1 1-2.1-5", "M17.5 3.5V7.5h-4") }
    val wifi by lazy {
        glyph("wifi", "M2.5 9a14 14 0 0 1 19 0", "M5.5 12.2a9.5 9.5 0 0 1 13 0", "M8.6 15.4a5 5 0 0 1 6.8 0", circle(12f, 18.5f, 1.1f))
    }
    // Mobile data: signal bars (owner, 2026-12-06: the old triangle with "!" read as a warning).
    val mobileData by lazy { glyph("mobileData", "M5 19v-3M9.5 19v-6.5M14 19v-10M18.5 19V5") }
    val bluetooth by lazy { glyph("bluetooth", "M7 7.5l10 9-5 4.5V3l5 4.5-10 9") }
    val nfc by lazy { glyph("nfc", "M6 17.5V6.5l12 11V6.5") }
    val volume by lazy { glyph("volume", "M4 9.5h3.5L12 5.5v13l-4.5-4H4z", "M15.5 9a4 4 0 0 1 0 6M18 6.5a7.5 7.5 0 0 1 0 11") }
    val sun by lazy {
        glyph("sun", circle(12f, 12f, 4f), "M12 2.5v2.3M12 19.2v2.3M2.5 12h2.3M19.2 12h2.3M5.3 5.3l1.6 1.6M17.1 17.1l1.6 1.6M5.3 18.7l1.6-1.6M17.1 6.9l1.6-1.6")
    }
    val music by lazy { glyph("music", "M9 17.5V6l10-2v11.5", circle(6.8f, 17.5f, 2.3f), circle(16.8f, 15.5f, 2.3f)) }
    val play by lazy { glyph("play", "M8 5.5v13l11-6.5z") }
    val pause by lazy { glyph("pause", "M8.5 5.5v13M15.5 5.5v13") }
    val next by lazy { glyph("next", "M6 6l9 6-9 6zM18 6v12") }
    val previous by lazy { glyph("previous", "M18 6l-9 6 9 6zM6 6v12") }
    val shield by lazy { glyph("shield", "M12 3.5l7 3v5.5c0 4.3-3 7.4-7 8.5-4-1.1-7-4.2-7-8.5V6.5z", "M9 12l2.2 2.2L15.5 10") }
    val info by lazy { glyph("info", circle(12f, 12f, 8.5f), "M12 11v5.5M12 7.8v.4") }
    val warn by lazy { glyph("warn", "M12 4l9 16H3z", "M12 10v4.5M12 17v.3") }
    val tick by lazy { glyph("tick", "M7 12.2l3.3 3.3L17.5 8.5") }
    // The prototype's tiles (docs/ui-prototype/js/glyphs.js), with its rectangles as paths.
    val plane by lazy {
        glyph("plane", "M12 3.5c.9 0 1.5.8 1.5 1.8v4.2l6.5 4v1.8l-6.5-2v4l2 1.5v1.5L12 19.3l-3.5 1v-1.5l2-1.5v-4l-6.5 2v-1.8l6.5-4V5.3c0-1 .6-1.8 1.5-1.8z")
    }
    val battery by lazy { glyph("battery", rect(3f, 7.5f, 16f, 9f, 2f), "M21 10.5v3", rect(5.8f, 10.3f, 7.4f, 3.4f, .4f)) }
    val pin by lazy { glyph("pin", "M12 21s-6.5-6-6.5-11a6.5 6.5 0 0 1 13 0c0 5-6.5 11-6.5 11z", circle(12f, 10f, 2.3f)) }
    val moon by lazy { glyph("moon", "M19.5 14.5A8 8 0 0 1 9.5 4.5a8 8 0 1 0 10 10z") }
    val hotspot by lazy {
        glyph("hotspot", circle(12f, 12f, 1.6f), "M8.5 15.5a5 5 0 0 1 0-7M15.5 8.5a5 5 0 0 1 0 7M5.6 18.4a9 9 0 0 1 0-12.8M18.4 5.6a9 9 0 0 1 0 12.8")
    }
    val night by lazy { glyph("night", "M16.5 15A6.5 6.5 0 0 1 10 6.5a6.5 6.5 0 1 0 6.5 8.5z", "M17.5 4v3M16 5.5h3") }
    val dataSaver by lazy { glyph("dataSaver", "M12 3.5a8.5 8.5 0 1 0 8.5 8.5", "M15.5 3.9a8.5 8.5 0 0 1 4.6 4.6", "M12 9v6M9 12h6") }
    val cast by lazy {
        glyph("cast", "M3.5 8V6.5a2 2 0 0 1 2-2h13a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H14", "M3.5 12a8 8 0 0 1 8 8M3.5 15.5a4.5 4.5 0 0 1 4.5 4.5M3.5 19.5h.5")
    }
    val captions by lazy { glyph("captions", rect(3.5f, 5.5f, 17f, 13f, 2f), "M7 11h4M13 11h4M7 14.5h7M16 14.5h1") }
    val sync by lazy { glyph("sync", "M19 12a7 7 0 0 1-12.2 4.7M5 12a7 7 0 0 1 12.2-4.7", "M17.5 3.5v4h-4M6.5 20.5v-4h4") }
    val coffee by lazy {
        glyph("coffee", "M5 9.5h11v5a4.5 4.5 0 0 1-4.5 4.5h-2A4.5 4.5 0 0 1 5 14.5z", "M16 11h1.5a2.5 2.5 0 0 1 0 5H16M8.5 3.5v3M12 3.5v3")
    }
    val work by lazy { glyph("work", rect(3.5f, 7.5f, 17f, 12f, 2f), "M9 7.5V5.5a1.5 1.5 0 0 1 1.5-1.5h3A1.5 1.5 0 0 1 15 5.5v2M3.5 12.5h17") }
    val screenshot by lazy {
        glyph("screenshot", "M4 8V5.5A1.5 1.5 0 0 1 5.5 4H8M16 4h2.5A1.5 1.5 0 0 1 20 5.5V8M20 16v2.5a1.5 1.5 0 0 1-1.5 1.5H16M8 20H5.5A1.5 1.5 0 0 1 4 18.5V16")
    }
    val lock by lazy { glyph("lock", rect(5f, 10.5f, 14f, 10f, 2f), "M8 10.5V8a4 4 0 0 1 8 0v2.5") }
    val power by lazy { glyph("power", "M12 3.5v8", "M7 6.3a7.5 7.5 0 1 0 10 0") }
    val down by lazy { glyph("down", "M5 9l7 7 7-7") }
    val external by lazy { glyph("external", "M14 4.5h5.5V10", "M19.5 4.5L11 13", "M17 14v5.5H4.5V7H10") }
}

/** An SVG rect with round corners ([r]) as path data. */
private fun rect(x: Float, y: Float, w: Float, h: Float, r: Float) =
    "M${x + r} ${y}h${w - 2 * r}a$r $r 0 0 1 $r ${r}v${h - 2 * r}a$r $r 0 0 1 ${-r} ${r}h${-(w - 2 * r)}a$r $r 0 0 1 ${-r} ${-r}v${-(h - 2 * r)}a$r $r 0 0 1 $r ${-r}z"

/** An SVG circle as path data: two half arcs. */
private fun circle(cx: Float, cy: Float, r: Float) = "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"

private fun glyph(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        paths.forEach {
            addPath(
                addPathNodes(it), stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
