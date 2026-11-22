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

import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import android.content.Context
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.ui.graphics.compositeOver
import io.github.rejeb.flexui.core.style.GlassTints
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.core.style.Styles

/** The current style's tokens, for Flex UI's own drawing (grid, badges, cards). Phone's carry the phone's colours. */
val LocalFlexTokens = staticCompositionLocalOf { Styles.tokens(Style.PHONE, false) }

@Composable
fun FlexTheme(tokens: StyleTokens, content: @Composable () -> Unit) {
    val scheme = if (tokens.usesPhoneColours) phoneScheme(tokens.dark) else schemeFrom(tokens)
    val provided = if (tokens.usesPhoneColours) tokens.withColoursOf(scheme) else tokens
    MaterialTheme(colorScheme = scheme, typography = typographyFor(tokens), shapes = shapesFor(tokens)) {
        CompositionLocalProvider(LocalFlexTokens provides provided, content = content)
    }
}

/** The phone's own colours: Material You on Android 12+, Material's baseline before; [dark]: the phone's dark mode. */
@Composable
private fun phoneScheme(dark: Boolean): ColorScheme = phoneSchemeOf(LocalContext.current, dark)

private fun phoneSchemeOf(context: Context, dark: Boolean): ColorScheme = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    dark -> darkColorScheme()
    else -> lightColorScheme()
}

/**
 * Phone's tokens in the phone's own colours, as [FlexTheme] gives them: Phone's icon style under any theme. Built once
 * per screen, not for every icon: kept until the context, its configuration (a new wallpaper's colours) or [dark]
 * change.
 */
@Composable
internal fun phoneTokens(dark: Boolean): StyleTokens {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration, dark) { Styles.tokens(Style.PHONE, dark).withColoursOf(phoneSchemeOf(context, dark)) }
}

private fun c(argb: Int) = Color(argb)

/**
 * A Flex UI style's colours as Material's roles, so Material components take the style's look. Glass's surfaces are
 * see-through: Material's containers (dialogs, setup's popups, sheets, menus) get them laid over Glass's deep ink, so
 * their white text never sits on what's behind them; Flex UI's own drawing keeps the see-through tokens (final review).
 */
private fun schemeFrom(t: StyleTokens): ColorScheme {
    val ink = Color(GlassTints.SETTINGS)
    fun box(argb: Int) = if (t.frosted) c(argb).compositeOver(ink) else c(argb)
    return (if (t.dark) darkColorScheme() else lightColorScheme()).copy(
        primary = c(t.accent), onPrimary = c(t.accentInk),
        primaryContainer = box(t.surface3), onPrimaryContainer = c(t.fg),
        secondary = c(t.soft), onSecondary = c(t.surface),
        // The picked row in a list: a step above the list's cards (surfaceContainer).
        secondaryContainer = box(t.surface3), onSecondaryContainer = c(t.fg),
        tertiary = c(t.accent), onTertiary = c(t.accentInk),
        background = if (t.frosted) ink else c(t.background ?: t.surface), onBackground = c(t.fg),
        surface = box(t.surface), onSurface = c(t.fg),
        surfaceVariant = box(t.surface2), onSurfaceVariant = c(t.soft),
        surfaceContainerLowest = box(t.surface), surfaceContainerLow = box(t.surface),
        surfaceContainer = box(t.surface2), surfaceContainerHigh = box(t.surface2), surfaceContainerHighest = box(t.surface3),
        // Tonal and Glass: Material's mapping, as the phone's scheme (borders darker than dividers). Big Board's and
        // Ink's lines are their look.
        outline = c(if (t.materialOutlines) t.dim else t.line), outlineVariant = c(if (t.materialOutlines) t.line else t.dim),
    )
}

/** Phone: Flex UI's own drawing uses the same roles as [schemeFrom], read back from the phone's scheme. */
private fun StyleTokens.withColoursOf(s: ColorScheme) = copy(
    fg = s.onSurface.toArgb(), soft = s.onSurfaceVariant.toArgb(), dim = s.outline.toArgb(),
    accent = s.primary.toArgb(), accentInk = s.onPrimary.toArgb(),
    badge = s.error.toArgb(), badgeInk = s.onError.toArgb(),
    surface = s.surface.toArgb(), surface2 = s.surfaceContainer.toArgb(), surface3 = s.surfaceContainerHighest.toArgb(),
    line = s.outlineVariant.toArgb(),
)

private fun typographyFor(t: StyleTokens): Typography {
    val display = fontFamily(t.displayFont)
    val body = fontFamily(t.bodyFont)
    val label = fontFamily(t.labelFont)
    fun TextStyle.title() = copy(fontFamily = display, fontSize = fontSize * t.titleScale, lineHeight = lineHeight * t.titleScale)
    fun TextStyle.with(f: FontFamily) = copy(fontFamily = f)
    return with(Typography()) {
        Typography(
            displayLarge = displayLarge.title(), displayMedium = displayMedium.title(), displaySmall = displaySmall.title(),
            headlineLarge = headlineLarge.title(), headlineMedium = headlineMedium.title(), headlineSmall = headlineSmall.title(),
            titleLarge = titleLarge.title(), titleMedium = titleMedium.with(body), titleSmall = titleSmall.with(body),
            bodyLarge = bodyLarge.with(body), bodyMedium = bodyMedium.with(body), bodySmall = bodySmall.with(body),
            labelLarge = labelLarge.with(label), labelMedium = labelMedium.with(label), labelSmall = labelSmall.with(label),
        )
    }
}

private val square = RoundedCornerShape(0.dp)

private fun shapesFor(t: StyleTokens): Shapes =
    if (t.squareCorners) Shapes(extraSmall = square, small = square, medium = square, large = square, extraLarge = square) else Shapes()

private val StyleTokens.materialOutlines get() = style == Style.TONAL || style == Style.GLASS

/**
 * The switches' colours under the theme in use: Material's, but under Glass an unchecked switch's thumb and border
 * are its soft white, which reads on the see-through track (its outline, 62 % white, is 2.4:1 there).
 */
@Composable
fun flexSwitchColors(): SwitchColors {
    val t = LocalFlexTokens.current
    return if (t.frosted) SwitchDefaults.colors(uncheckedThumbColor = Color(t.soft), uncheckedBorderColor = Color(t.soft)) else SwitchDefaults.colors()
}
