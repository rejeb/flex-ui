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

import io.github.rejeb.flexui.home.clockStyle
import io.github.rejeb.flexui.home.labelStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.ResourceFont
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.ExperimentalTextApi
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.font.FontFamily
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.FontId
import io.github.rejeb.flexui.core.style.Styles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class FlexThemeTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = RuntimeEnvironment.getApplication()

    private fun primaryOf(style: Style, dark: Boolean): Color {
        var seen = Color.Unspecified
        compose.setContent { FlexTheme(Styles.tokens(style, dark)) { seen = MaterialTheme.colorScheme.primary } }
        compose.waitForIdle()
        return seen
    }

    private fun assertPrimary(style: Style, dark: Boolean, expected: (Context) -> Color) =
        assertEquals(expected(context), primaryOf(style, dark))

    @Config(sdk = [31]) @Test fun phoneUsesThePhonesColoursOn12() {
        assertNotEquals("test needs distinct colours", lightColorScheme().primary, dynamicLightColorScheme(context).primary)
        assertPrimary(Style.PHONE, false) { dynamicLightColorScheme(it).primary }
    }

    @Config(sdk = [29]) @Test fun phoneUsesMaterialDefaultsOn10() = assertPrimary(Style.PHONE, false) { lightColorScheme().primary }

    @Config(sdk = [31], qualifiers = "night") @Test fun phoneFollowsDarkMode() {
        assertNotEquals("test needs distinct colours", dynamicLightColorScheme(context).primary, dynamicDarkColorScheme(context).primary)
        assertPrimary(Style.PHONE, true) { dynamicDarkColorScheme(it).primary }
    }

    @Test fun boardColoursTheMaterialScheme() = assertPrimary(Style.BOARD, true) { Color(0xFFFF3B3B) }

    // Later screens draw with LocalFlexTokens: for Phone they must carry the phone's colours too.
    @Config(sdk = [31]) @Test fun phoneTokensCarryThePhonesColours() {
        var accent = 0; var primary = 0
        compose.setContent {
            FlexTheme(Styles.tokens(Style.PHONE, false)) { accent = LocalFlexTokens.current.accent; primary = MaterialTheme.colorScheme.primary.toArgb() }
        }
        compose.waitForIdle()
        assertEquals(dynamicLightColorScheme(context).primary.toArgb(), accent); assertEquals(primary, accent)
    }

    // The fonts are under the SIL Open Font License: each one's licence text ships with the app (About shows it).
    @Test fun everyBundledFontShipsItsLicence() {
        val licences = context.assets.list("licences").orEmpty().toSet()
        FontId.entries.filter { it != FontId.SYSTEM }.forEach { assertTrue("$it", licenceFile(it) in licences) }
    }

    @Test fun fontsFollowTheStyle() {
        var phone: FontFamily? = null; var board: FontFamily? = null; var boardTitle: FontFamily? = null
        compose.setContent {
            FlexTheme(Styles.tokens(Style.PHONE, false)) { phone = MaterialTheme.typography.bodyMedium.fontFamily }
            FlexTheme(Styles.tokens(Style.BOARD, false)) {
                board = MaterialTheme.typography.bodyMedium.fontFamily; boardTitle = MaterialTheme.typography.headlineMedium.fontFamily
            }
        }
        compose.waitForIdle()
        assertEquals(FontFamily.Default, phone); assertEquals(fontFamily(FontId.PLEX_MONO), board); assertEquals(fontFamily(FontId.PLEX_MONO), boardTitle)
    }

    // A variable font draws its default instance (400) unless each entry sets its weight axis: Compose doesn't (final review).
    @OptIn(ExperimentalTextApi::class)
    @Test fun robotoFlexSetsItsWeightAxis() {
        val fonts = (fontFamily(FontId.ROBOTO_FLEX) as FontListFontFamily).fonts
        assertEquals(listOf(300, 400, 500, 600, 700), fonts.map { it.weight.weight })
        fonts.forEach { f ->
            val wght = (f as ResourceFont).variationSettings.settings.firstOrNull { it.axisName == "wght" }
            assertEquals("weight ${f.weight.weight}", f.weight.weight.toFloat(), wght?.toVariationValue(null))
        }
    }

    @OptIn(ExperimentalTextApi::class)
    @Test fun spaceGroteskSetsItsWeightAxis() {
        val fonts = (fontFamily(FontId.SPACE_GROTESK) as FontListFontFamily).fonts
        assertEquals(listOf(400, 500, 600, 700), fonts.map { it.weight.weight })
        fonts.forEach { f -> assertEquals(f.weight.weight.toFloat(), (f as ResourceFont).variationSettings.settings.first { it.axisName == "wght" }.toVariationValue(null)) }
    }

    @OptIn(ExperimentalTextApi::class)
    @Test fun manropeSetsItsWeightAxis() {
        val fonts = (fontFamily(FontId.MANROPE) as FontListFontFamily).fonts
        assertEquals(listOf(300, 400, 500, 600, 700, 800), fonts.map { it.weight.weight })
        fonts.forEach { f -> assertEquals(f.weight.weight.toFloat(), (f as ResourceFont).variationSettings.settings.first { it.axisName == "wght" }.toVariationValue(null)) }
    }

    @Test fun glassUsesManrope() {
        var body: FontFamily? = null; var title: FontFamily? = null
        compose.setContent {
            FlexTheme(Styles.tokens(Style.GLASS, false)) { body = MaterialTheme.typography.bodyMedium.fontFamily; title = MaterialTheme.typography.titleLarge.fontFamily }
        }
        compose.waitForIdle()
        assertEquals(fontFamily(FontId.MANROPE), body); assertEquals(fontFamily(FontId.MANROPE), title)
    }

    @Test fun inkUsesSpaceGrotesk() {
        var body: FontFamily? = null; var title: FontFamily? = null
        compose.setContent {
            FlexTheme(Styles.tokens(Style.INK, false)) { body = MaterialTheme.typography.bodyMedium.fontFamily; title = MaterialTheme.typography.titleLarge.fontFamily }
        }
        compose.waitForIdle()
        assertEquals(fontFamily(FontId.SPACE_GROTESK), body); assertEquals(fontFamily(FontId.SPACE_GROTESK), title)
    }

    @Test fun tonalUsesRobotoFlex() {
        var body: FontFamily? = null; var title: FontFamily? = null
        compose.setContent {
            FlexTheme(Styles.tokens(Style.TONAL, false)) { body = MaterialTheme.typography.bodyMedium.fontFamily; title = MaterialTheme.typography.titleLarge.fontFamily }
        }
        compose.waitForIdle()
        assertEquals(fontFamily(FontId.ROBOTO_FLEX), body); assertEquals(fontFamily(FontId.ROBOTO_FLEX), title)
    }

    // Glass: Material's containers (dialogs, setup's popups, sheets, menus, switches' tracks) are opaque, the token over
    // Glass's deep ink, so their white text never sits on what's behind them. Flex UI's own drawing keeps the
    // see-through tokens (final review).
    @Test fun glassContainersAreOpaque() {
        val t = Styles.tokens(Style.GLASS, false)
        var scheme: androidx.compose.material3.ColorScheme? = null; var provided: io.github.rejeb.flexui.core.style.StyleTokens? = null
        compose.setContent { FlexTheme(t) { scheme = MaterialTheme.colorScheme; provided = LocalFlexTokens.current } }
        compose.waitForIdle()
        val ink = Color(io.github.rejeb.flexui.core.style.GlassTints.SETTINGS)
        with(scheme!!) {
            listOf(background, surface, surfaceVariant, surfaceContainerLowest, surfaceContainerLow, surfaceContainer, surfaceContainerHigh,
                surfaceContainerHighest, primaryContainer, secondaryContainer).forEach { assertEquals(1f, it.alpha) }
            assertEquals(ink, background)
            assertEquals(Color(t.surface2).compositeOver(ink), surfaceContainerHigh)
        }
        assertEquals(t, provided)
    }
    @Test fun otherThemesKeepTheirContainers() {
        val t = Styles.tokens(Style.TONAL, false); var scheme: androidx.compose.material3.ColorScheme? = null
        compose.setContent { FlexTheme(t) { scheme = MaterialTheme.colorScheme } }
        compose.waitForIdle()
        assertEquals(Color(t.surface2), scheme!!.surfaceContainerHigh)
    }

    // ---- Deferred minors (plans 2–4) ----

    /** Every theme's Material colours, light and dark, from one composition. */
    private fun schemes(): Map<Pair<Style, Boolean>, ColorScheme> {
        val m = mutableMapOf<Pair<Style, Boolean>, ColorScheme>()
        compose.setContent { Style.entries.forEach { st -> listOf(false, true).forEach { d -> FlexTheme(Styles.tokens(st, d)) { m[st to d] = MaterialTheme.colorScheme } } } }
        compose.waitForIdle()
        return m
    }
    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    // The picked row in the settings list (secondaryContainer) stands out from the list's cards (surfaceContainer).
    @Test fun pickedRowsStandOut() {
        schemes().filterKeys { it.first != Style.PHONE }.forEach { (k, s) -> assertNotEquals("$k", s.secondaryContainer, s.surfaceContainer) }
    }

    // Tonal and Glass take Material's own mapping, as the phone's scheme does: dividers (outlineVariant) lighter than
    // borders (outline). Big Board's and Ink's lines are their look: unchanged. (Phone's scheme is the phone's.)
    @Test fun tonalAndGlassOutlinesFollowThePhone() {
        schemes().filterKeys { it.first != Style.PHONE }.forEach { (k, s) ->
            val t = Styles.tokens(k.first, k.second)
            val (outline, variant) = if (k.first == Style.TONAL || k.first == Style.GLASS) t.dim to t.line else t.line to t.dim
            assertEquals("$k outline", Color(outline), s.outline); assertEquals("$k variant", Color(variant), s.outlineVariant)
        }
    }

    // An unchecked switch's thumb and border read on its track under Glass, both over Glass's deep ink (≥ 3:1).
    @Test fun glassUncheckedSwitchReads() {
        var colors: SwitchColors? = null
        compose.setContent { FlexTheme(Styles.tokens(Style.GLASS, false)) { colors = flexSwitchColors() } }
        compose.waitForIdle()
        val ink = Color(io.github.rejeb.flexui.core.style.GlassTints.SETTINGS)
        with(colors!!) {
            val track = uncheckedTrackColor.compositeOver(ink)
            listOf(uncheckedThumbColor, uncheckedBorderColor).forEach { c ->
                val r = contrast(c.compositeOver(track), track)
                assertTrue("%.2f".format(r), r >= 3.0)
            }
        }
    }
    @Test fun otherThemesKeepMaterialsSwitches() {
        var colors: SwitchColors? = null; var material: SwitchColors? = null
        compose.setContent { FlexTheme(Styles.tokens(Style.TONAL, false)) { colors = flexSwitchColors(); material = SwitchDefaults.colors() } }
        compose.waitForIdle()
        assertEquals(material, colors)
    }

    // Tonal's names are Roboto Flex at 400, as the prototype's; the others stay at 500.
    @Test fun tonalNamesAreRegular() {
        val w = mutableMapOf<Style, FontWeight?>()
        compose.setContent { Style.entries.forEach { st -> val t = Styles.tokens(st, false); FlexTheme(t) { w[st] = labelStyle(t).fontWeight } } }
        compose.waitForIdle()
        assertEquals(Style.entries.associateWith { if (it == Style.TONAL) FontWeight.Normal else FontWeight.Medium }, w.toMap())
    }

    // Tonal's clock is Roboto Flex at its display optical size, as the prototype's `font-variation-settings: "opsz" 40`.
    @OptIn(ExperimentalTextApi::class)
    @Test fun clockSetsRobotoFlexsOpticalSize() {
        val family = clockStyle(Styles.tokens(Style.TONAL, false)).fontFamily
        val fonts = (family as FontListFontFamily).fonts
        assertTrue(fonts.isNotEmpty())
        fonts.forEach { f ->
            val settings = (f as ResourceFont).variationSettings.settings
            assertEquals(40f, settings.first { it.axisName == "opsz" }.toVariationValue(null))
            assertEquals(f.weight.weight.toFloat(), settings.first { it.axisName == "wght" }.toVariationValue(null))
        }
        assertEquals(fontFamily(FontId.PLEX_MONO), clockStyle(Styles.tokens(Style.BOARD, false)).fontFamily)
    }
}
