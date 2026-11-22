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

package io.github.rejeb.flexui.core.setup

import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.PanelSection
import io.github.rejeb.flexui.core.settings.Style

/**
 * What Flex UI asks the user for, in the order the walkthrough meets them. Only what Android needs the user for:
 * nothing Android grants by itself. [checked]: watched by the check later (Big Board's and Ink's backgrounds aren't).
 */
enum class Need(val checked: Boolean = true) {
    HOME,
    BOARD_WALLPAPER(checked = false),
    INK_WALLPAPER(checked = false),
    CALENDAR,
    NOTIFICATIONS,
    WRITE_SETTINGS,
    DND,
    /** "Open from any app", the accessibility service. The panel step's Next asks while it's wanted (FlexSettings.anyApp). */
    ANY_APP,
    /** Flex UI's own notifications. Android 13+ asks; before, Android grants them unless the user blocked them. */
    POST,
}

/** The walkthrough's steps, in order. Flex UI's own notifications are asked with the home app (owner, 2026-12-06). */
enum class SetupStep { HOME, LOOK, HOME_SCREEN, NOTIFICATIONS, PANEL, PRIVACY, DONE }

/** Ports of the prototype's stepUses, stepAsks, walkSteps, setupLeftOff, askStep and fixAsks (`js/setup.js`). */
object SetupRules {
    /** The home app step shows only while Flex UI isn't the home app. */
    fun walkSteps(homeIsDefault: Boolean): List<SetupStep> = SetupStep.entries.filter { it != SetupStep.HOME || !homeIsDefault }

    /**
     * What [step]'s current choices use, on or not. [asksPost]: Android 13+, where Flex UI's notifications need the
     * user. They come right after the home app (owner, 2026-12-06), or on Look when the home app step isn't shown
     * ([homeShown] false: Flex UI is already the home app).
     */
    fun uses(step: SetupStep, s: FlexSettings, asksPost: Boolean, homeShown: Boolean = true): List<Need> = when (step) {
        SetupStep.HOME -> listOfNotNull(Need.HOME, Need.POST.takeIf { asksPost })
        SetupStep.LOOK -> listOfNotNull(
            when (s.style) {
                Style.BOARD -> Need.BOARD_WALLPAPER
                Style.INK -> Need.INK_WALLPAPER
                else -> null
            },
            Need.POST.takeIf { asksPost && !homeShown },
        )
        SetupStep.HOME_SCREEN -> if (InfoItem.EVENT in s.info) listOf(Need.CALENDAR) else emptyList()
        SetupStep.NOTIFICATIONS -> listOf(Need.NOTIFICATIONS)
        SetupStep.PANEL -> buildList {
            if (s.sectionOn(PanelSection.BRIGHTNESS) || s.sectionOn(PanelSection.TOGGLES)) add(Need.WRITE_SETTINGS)
            if (s.sectionOn(PanelSection.TOGGLES)) add(Need.DND)
            if (s.sectionOn(PanelSection.NEXT_EVENT)) add(Need.CALENDAR)
            if (s.anyApp) add(Need.ANY_APP)
        }
        SetupStep.PRIVACY, SetupStep.DONE -> emptyList()
    }

    /** What [step]'s Next asks for: what it uses that is still off. */
    fun asks(step: SetupStep, s: FlexSettings, on: Set<Need>, asksPost: Boolean, homeShown: Boolean = true): List<Need> =
        uses(step, s, asksPost, homeShown).filter { it !in on }

    /** What the chosen setup uses that is still off, across all steps, in [Need] order (checked needs only). */
    fun leftOff(s: FlexSettings, on: Set<Need>, asksPost: Boolean): List<Need> {
        val used = SetupStep.entries.flatMapTo(HashSet()) { uses(it, s, asksPost) }
        return Need.entries.filter { it.checked && it in used && it !in on }
    }

    /** The step that asks for [need] (the fix names it under that step). */
    fun askStep(need: Need, s: FlexSettings): SetupStep = when (need) {
        Need.HOME -> SetupStep.HOME
        Need.BOARD_WALLPAPER, Need.INK_WALLPAPER -> SetupStep.LOOK
        Need.CALENDAR -> if (InfoItem.EVENT in s.info) SetupStep.HOME_SCREEN else SetupStep.PANEL
        Need.NOTIFICATIONS -> SetupStep.NOTIFICATIONS
        Need.WRITE_SETTINGS, Need.DND, Need.ANY_APP -> SetupStep.PANEL
        Need.POST -> SetupStep.HOME
    }

    /** The fix: what the user had allowed that is off now, in [Need] order. */
    fun fixNeeds(on: Set<Need>, allowed: Set<Need>): List<Need> = Need.entries.filter { it.checked && it in allowed && it !in on }

    private fun FlexSettings.sectionOn(section: PanelSection) = panelSections.any { it.section == section && it.on }
}
