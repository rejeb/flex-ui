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
import io.github.rejeb.flexui.core.settings.PanelSection.BRIGHTNESS
import io.github.rejeb.flexui.core.settings.PanelSection.MEDIA
import io.github.rejeb.flexui.core.settings.PanelSection.NOTIFICATIONS
import io.github.rejeb.flexui.core.settings.PanelSection.TOGGLES
import io.github.rejeb.flexui.core.settings.SectionSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PanelRulesTest {
    private fun secs(vararg p: Pair<PanelSection, Boolean>) = p.map { (s, on) -> SectionSetting(s, on) }

    @Test fun storedOrderHiddenDropped() =
        assertEquals(listOf(MEDIA, NOTIFICATIONS), PanelRules.visible(FlexSettings(panelSections = secs(MEDIA to true, TOGGLES to false, NOTIFICATIONS to true))))
    @Test fun allHiddenIsEmpty() =
        assertEquals(emptyList<PanelSection>(), PanelRules.visible(FlexSettings(panelSections = PanelSection.entries.map { SectionSetting(it, false) })))

    @Test fun moveUpFromTopChangesNothing() { val l = FlexSettings().panelSections; assertEquals(l, PanelRules.move(l, l.first().section, up = true)) }
    @Test fun moveDownFromTheBottomChangesNothing() { val l = FlexSettings().panelSections; assertEquals(l, PanelRules.move(l, l.last().section, up = false)) }
    @Test fun moveDownSwapsKeepsOnOff() = assertEquals(
        secs(TOGGLES to false, MEDIA to true, BRIGHTNESS to true),
        PanelRules.move(secs(MEDIA to true, TOGGLES to false, BRIGHTNESS to true), MEDIA, up = false),
    )
    @Test fun moveUpSwapsWithTheOneBefore() =
        assertEquals(secs(TOGGLES to false, MEDIA to true), PanelRules.move(secs(MEDIA to true, TOGGLES to false), TOGGLES, up = true))
    @Test fun switchingASectionKeepsItsPlace() =
        assertEquals(secs(MEDIA to true, TOGGLES to true), PanelRules.setOn(secs(MEDIA to true, TOGGLES to false), TOGGLES, on = true))

    @Test fun sidesSplitsNotificationsFromTheRest() {
        val v = PanelSection.entries
        assertEquals(listOf(NOTIFICATIONS), PanelRules.sectionsFor(PanelLayout.SIDES, PanelSide.LEFT, v))
        assertFalse(NOTIFICATIONS in PanelRules.sectionsFor(PanelLayout.SIDES, PanelSide.RIGHT, v))
        assertEquals(v - NOTIFICATIONS, PanelRules.sectionsFor(PanelLayout.SIDES, PanelSide.RIGHT, v))
    }
    @Test fun sidesLeftIsEmptyWithNotificationsHidden() =
        assertEquals(emptyList<PanelSection>(), PanelRules.sectionsFor(PanelLayout.SIDES, PanelSide.LEFT, listOf(TOGGLES, MEDIA)))
    @Test fun otherLayoutsShowEverySection() = PanelLayout.entries.filter { it != PanelLayout.SIDES }.forEach { l ->
        assertEquals(listOf(MEDIA, TOGGLES), PanelRules.sectionsFor(l, null, listOf(MEDIA, TOGGLES)))
    }

    // The prototype's Split: toggles, brightness and Android's menu on the left; the rest on the right.
    @Test fun splitPutsControlsLeft() = assertEquals(
        listOf(TOGGLES, BRIGHTNESS) to listOf(MEDIA, NOTIFICATIONS),
        PanelRules.split(listOf(MEDIA, TOGGLES, NOTIFICATIONS, BRIGHTNESS)),
    )
}
