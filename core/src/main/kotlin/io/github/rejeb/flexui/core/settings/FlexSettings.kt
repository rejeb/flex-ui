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

import io.github.rejeb.flexui.core.info.InfoItem

/**
 * Everything the user sets in Flex UI. Defaults follow the spec's Settings section.
 * Live Android states (access granted, default home app, Gemini enabled) are not settings.
 */
data class FlexSettings(
    // Theme
    val style: Style = Style.PHONE,
    /** The shape picked for each theme; a theme missing here uses its own. */
    val iconShapes: Map<Style, IconShape> = emptyMap(),
    /** The icon style picked for each theme; a theme missing here uses its own. */
    val iconStyles: Map<Style, IconStyle> = emptyMap(),
    // Home screen
    val cols: Int = 5,
    val rows: Int = 6,
    val largeCols: Int = 6,
    val largeRows: Int = 5,
    val rotateOnPhone: Boolean = false,
    val searchBar: Boolean = false,
    /** The line under the time: what follows the date, in order (only the items switched on). */
    val info: List<InfoItem> = listOf(InfoItem.BATTERY, InfoItem.ALARM),
    /** Second time zone (IANA id) and its short label; empty label → the zone's city. */
    val infoZone: String? = null,
    val infoZoneLabel: String = "",
    /** Countdown: its label and day (ISO yyyy-MM-dd). */
    val infoCountdownLabel: String = "",
    val infoCountdownDate: String? = null,
    /**
     * The home screen's cells, the user's own layout (see HomeLayout): an app key, or null for an empty cell. Empty
     * until the first layout is placed.
     */
    val layout: List<AppKey?> = emptyList(),
    // Notifications
    val badge: BadgeStyle = BadgeStyle.DOT,
    val cards: CardStyle = CardStyle.COMPACT,
    // Panel
    val panelLayout: PanelLayout = PanelLayout.TILES,
    val panelSections: List<SectionSetting> = PanelSection.entries.map { SectionSetting(it, true) },
    /**
     * "Open from any app" wanted: the setup's panel step asks for the accessibility service on Next. Android owns
     * the service's switch (an app can't turn its own on), so this is the wish, not whether it's on.
     */
    val anyApp: Boolean = true,
    // No assistant
    val noAssistant: Boolean = false,
    val assistantConfirmed: Set<AssistantStep> = emptySet(),
    val assistantSeenDone: Set<AssistantStep> = emptySet(),
) {
    companion object {
        val COLS = 4..6
        val ROWS = 5..7
        val LARGE_COLS = 5..10
        val LARGE_ROWS = 4..8
        const val INFO_LABEL_MAX = 24
    }
}

