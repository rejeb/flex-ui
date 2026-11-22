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

package io.github.rejeb.flexui.core.settings

/** Flex UI's themes: how it looks, never how it is laid out. */
enum class Style { PHONE, BOARD, TONAL, INK, GLASS }

/**
 * App icons' shape, in the order the Icons screen shows them. [NONE] draws icons with no border. Each theme starts
 * on its own shape ([io.github.rejeb.flexui.core.style.Styles.ownShape]) and keeps the one picked for it. No "Phone's"
 * (owner, 2026-11-28): a shape saved as `PHONE` by an earlier build is unknown, so that theme is back on its own.
 */
enum class IconShape { CIRCLE, SQUIRCLE, SQUARE, NONE }

/**
 * App icons' style (owner, 2026-11-28), in the order the Icons screen shows them: [NORMAL], the phone's built-in icons
 * (each app's own), or one theme's icon look, worn under any theme. Each theme starts on its own
 * ([io.github.rejeb.flexui.core.style.Styles.ownIconStyle]) and keeps the one picked for it.
 */
enum class IconStyle { NORMAL, PHONE, BOARD, TONAL, INK, GLASS }

/** The theme whose icon look this is; null for [IconStyle.NORMAL]. */
val IconStyle.theme: Style?
    get() = when (this) {
        IconStyle.NORMAL -> null
        IconStyle.PHONE -> Style.PHONE
        IconStyle.BOARD -> Style.BOARD
        IconStyle.TONAL -> Style.TONAL
        IconStyle.INK -> Style.INK
        IconStyle.GLASS -> Style.GLASS
    }

enum class BadgeStyle { DOT, COUNT, RING, GLOW, BAR, PREVIEW }

enum class CardStyle { COMPACT, BUBBLES, STACKED, MINIMAL, STACKS }

enum class PanelLayout { TILES, LIST, SPLIT, SIDES }

enum class PanelSection { TOGGLES, BRIGHTNESS, MEDIA, NOTIFICATIONS, NEXT_EVENT }

enum class AssistantStep { NONE, GEMINI_OFF, POWER_BUTTON }

data class SectionSetting(val section: PanelSection, val on: Boolean)
