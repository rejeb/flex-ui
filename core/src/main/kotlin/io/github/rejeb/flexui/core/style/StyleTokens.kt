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

package io.github.rejeb.flexui.core.style

import io.github.rejeb.flexui.core.settings.Style

enum class FontId { SYSTEM, PLEX_MONO, ROBOTO_FLEX, SPACE_GROTESK, MANROPE }

/**
 * One theme's look, as plain values: `:app` turns them into a `MaterialTheme` and Flex UI's own drawing.
 * Colours are ARGB. For [Style.PHONE] the colours are Material's baseline ones; `:app` replaces them with the
 * phone's Material You colours on Android 12+.
 */
data class StyleTokens(
    val style: Style,
    val usesPhoneColours: Boolean,
    /** Light content on dark surfaces (also picks light system-bar icons). */
    val dark: Boolean,
    val fg: Int,
    val soft: Int,
    val dim: Int,
    val accent: Int,
    val accentInk: Int,
    /** Notification badges and the text on them (the prototype's --ph-badge, --ph-badge-ink). */
    val badge: Int,
    val badgeInk: Int,
    val surface: Int,
    val surface2: Int,
    val surface3: Int,
    val line: Int,
    /** The home screen's own background; null means the phone's wallpaper shows. */
    val background: Int?,
    val displayFont: FontId,
    val bodyFont: FontId,
    val labelFont: FontId,
    /** Titles' size against Material's (the prototype's --ph-title-size). */
    val titleScale: Float,
    val squareCorners: Boolean,
    /** See-through surfaces made for the wallpaper (Glass). */
    val frosted: Boolean = false,
)
