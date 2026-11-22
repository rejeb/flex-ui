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

package io.github.rejeb.flexui.core.panel

import io.github.rejeb.flexui.core.home.PanelSide
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.PanelLayout
import io.github.rejeb.flexui.core.settings.PanelSection
import io.github.rejeb.flexui.core.settings.SectionSetting

/** Which panel sections show, where, and how settings reorder them. Ports of the prototype's panel rules. */
object PanelRules {
    /** Split's left column: the controls. The rest (media, notifications, next event) go right. */
    private val CONTROLS = setOf(PanelSection.TOGGLES, PanelSection.BRIGHTNESS)

    /** The sections switched on, in the stored order. */
    fun visible(s: FlexSettings): List<PanelSection> = s.panelSections.filter { it.on }.map { it.section }

    /** [section] one place up or down, keeping every on/off; nothing changes at either end. */
    fun move(list: List<SectionSetting>, section: PanelSection, up: Boolean): List<SectionSetting> {
        val i = list.indexOfFirst { it.section == section }
        val j = if (up) i - 1 else i + 1
        if (i < 0 || j !in list.indices) return list
        return list.toMutableList().apply { this[i] = list[j]; this[j] = list[i] }
    }

    /** [section] switched on or off, in its place. */
    fun setOn(list: List<SectionSetting>, section: PanelSection, on: Boolean): List<SectionSetting> =
        list.map { if (it.section == section) it.copy(on = on) else it }

    /** Two sides: the left half is the notifications, the right half the rest. Other layouts show them all. */
    fun sectionsFor(layout: PanelLayout, side: PanelSide?, visible: List<PanelSection>): List<PanelSection> = when {
        layout != PanelLayout.SIDES || side == null -> visible
        side == PanelSide.LEFT -> visible.filter { it == PanelSection.NOTIFICATIONS }
        else -> visible.filter { it != PanelSection.NOTIFICATIONS }
    }

    /** Split's two columns, each in the stored order: controls, then the rest. */
    fun split(visible: List<PanelSection>): Pair<List<PanelSection>, List<PanelSection>> = visible.partition { it in CONTROLS }
}
