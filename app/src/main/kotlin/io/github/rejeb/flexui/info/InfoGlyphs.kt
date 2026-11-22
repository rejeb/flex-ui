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

package io.github.rejeb.flexui.info

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.info.InfoGlyph
import io.github.rejeb.flexui.panel.Glyphs

/** The line's small pictures, in the prototype's line style (24 × 24, stroke 1.7, round ends); the moon's lit part filled. */
internal object InfoGlyphs {
    private val cache = HashMap<InfoGlyph, ImageVector>()

    operator fun get(g: InfoGlyph): ImageVector = cache.getOrPut(g) { build(g) }

    private const val MOON = "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0"

    private fun build(g: InfoGlyph): ImageVector = when (g) {
        InfoGlyph.BATTERY -> glyph(g, "M3.5 8h15v8h-15z", "M20.5 10.5v3")
        InfoGlyph.CHARGING -> glyph(g, "M3.5 8h15v8h-15z", "M20.5 10.5v3", "M11.8 9.5l-2.3 2.8h3l-2.3 2.8")
        InfoGlyph.ALARM -> glyph(g, "M5 13a7 7 0 1 0 14 0a7 7 0 1 0 -14 0", "M12 9.5V13l2.3 1.6", "M5 4.5L3 6.5M19 4.5l2 2")
        InfoGlyph.EVENT -> glyph(g, "M4.5 6h15v13.5h-15z", "M4.5 10h15", "M8.5 4v3.5M15.5 4v3.5")
        InfoGlyph.MUSIC -> Glyphs.music
        InfoGlyph.DND -> Glyphs.dnd
        InfoGlyph.SOUND -> glyph(g, "M6 16.5V11a6 6 0 0 1 12 0v5.5l1.5 1.5h-15z", "M10 20.5h4")
        InfoGlyph.WIFI -> Glyphs.wifi
        InfoGlyph.MOBILE -> glyph(g, "M5 18v-3M9.5 18v-6M14 18v-9M18.5 18V6")
        InfoGlyph.OFFLINE -> glyph(g, "M5 18v-3M9.5 18v-6", "M14 9l5 5M19 9l-5 5")
        InfoGlyph.STORAGE -> glyph(g, "M4.5 7h15v10h-15z", "M4.5 12h15", "M7.5 9.5h.5M7.5 14.5h.5")
        InfoGlyph.MOON_NEW -> glyph(g, MOON)
        InfoGlyph.MOON_WAXING_CRESCENT -> moon(g, "M12 4a8 8 0 0 1 0 16a5 8 0 0 0 0-16z")
        InfoGlyph.MOON_FIRST_QUARTER -> moon(g, "M12 4a8 8 0 0 1 0 16z")
        InfoGlyph.MOON_WAXING_GIBBOUS -> moon(g, "M12 4a8 8 0 0 1 0 16a4 8 0 0 1 0-16z")
        InfoGlyph.MOON_FULL -> moon(g, MOON)
        InfoGlyph.MOON_WANING_GIBBOUS -> moon(g, "M12 4a8 8 0 0 0 0 16a4 8 0 0 0 0-16z")
        InfoGlyph.MOON_LAST_QUARTER -> moon(g, "M12 4a8 8 0 0 0 0 16z")
        InfoGlyph.MOON_WANING_CRESCENT -> moon(g, "M12 4a8 8 0 0 0 0 16a5 8 0 0 1 0-16z")
    }

    private fun builder(g: InfoGlyph) = ImageVector.Builder("info-${g.name}", 24.dp, 24.dp, 24f, 24f)

    private fun ImageVector.Builder.line(path: String) = addPath(
        addPathNodes(path), stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
    )

    private fun glyph(g: InfoGlyph, vararg paths: String): ImageVector = builder(g).apply { paths.forEach { line(it) } }.build()

    /** The moon's outline, its lit part filled. */
    private fun moon(g: InfoGlyph, lit: String): ImageVector =
        builder(g).apply { line(MOON); addPath(addPathNodes(lit), fill = SolidColor(Color.Black)) }.build()
}
