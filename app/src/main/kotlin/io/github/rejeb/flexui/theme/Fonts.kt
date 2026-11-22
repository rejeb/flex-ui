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

package io.github.rejeb.flexui.theme

import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.annotation.FontRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.style.FontId

// Bundled from github.com/google/fonts (SIL Open Font License); the app has no internet to download them.
// Variable fonts get one entry per weight, each setting the font's weight axis itself: without it Android draws the
// font's default instance (400) for every weight.

@OptIn(ExperimentalTextApi::class)
private fun variable(@FontRes res: Int, vararg weights: Int, opticalSize: Float? = null) = FontFamily(
    weights.map { w ->
        val extra = listOfNotNull(opticalSize?.let { FontVariation.Setting("opsz", it) }).toTypedArray()
        Font(res, FontWeight(w), FontStyle.Normal, variationSettings = FontVariation.Settings(FontWeight(w), FontStyle.Normal, *extra))
    },
)

private val plexMono = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_mono_semibold, FontWeight.SemiBold),
)
// Tonal: 300 for the clock, 400–700 for the rest.
private val robotoFlex = variable(R.font.roboto_flex, 300, 400, 500, 600, 700)
// Tonal's clock: Roboto Flex's display cut, as the prototype's `font-variation-settings: "opsz" 40`.
private val robotoFlexClock = variable(R.font.roboto_flex, 300, 400, 500, 600, 700, opticalSize = 40f)
private val spaceGrotesk = variable(R.font.space_grotesk, 400, 500, 600, 700)
private val manrope = variable(R.font.manrope, 300, 400, 500, 600, 700, 800)

/** [FontId.SYSTEM] is the phone's own font, including one the user picked in the phone's settings. */
fun fontFamily(id: FontId): FontFamily = when (id) {
    FontId.SYSTEM -> FontFamily.Default
    FontId.PLEX_MONO -> plexMono
    FontId.ROBOTO_FLEX -> robotoFlex
    FontId.SPACE_GROTESK -> spaceGrotesk
    FontId.MANROPE -> manrope
}

/** The clock's font: [fontFamily], with Roboto Flex at its display optical size. */
fun clockFontFamily(id: FontId): FontFamily = if (id == FontId.ROBOTO_FLEX) robotoFlexClock else fontFamily(id)

/** The font's licence in `assets/licences/`, shown in About. Null for the phone's font. */
fun licenceFile(id: FontId): String? = when (id) {
    FontId.SYSTEM -> null
    FontId.PLEX_MONO -> "OFL-IBMPlexMono.txt"
    FontId.ROBOTO_FLEX -> "OFL-RobotoFlex.txt"
    FontId.SPACE_GROTESK -> "OFL-SpaceGrotesk.txt"
    FontId.MANROPE -> "OFL-Manrope.txt"
}
