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
import io.github.rejeb.flexui.core.settings.SectionSetting
import io.github.rejeb.flexui.core.settings.Style
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The prototype's "setup:", "asks:" and "fix:" cases (docs/ui-prototype/js/tests.js). */
class SetupRulesTest {
    private val none = emptySet<Need>()
    private val all = Need.entries.toSet()
    private fun sections(vararg on: PanelSection) = PanelSection.entries.map { SectionSetting(it, it in on) }

    // Flex UI's notifications are asked right after the home app (owner, 2026-12-06): no step of their own.
    @Test fun stepsWithoutTheirOwnNotificationsStep() {
        assertEquals(
            listOf(SetupStep.HOME, SetupStep.LOOK, SetupStep.HOME_SCREEN, SetupStep.NOTIFICATIONS, SetupStep.PANEL, SetupStep.PRIVACY, SetupStep.DONE),
            SetupRules.walkSteps(homeIsDefault = false),
        )
        assertEquals(SetupStep.LOOK, SetupRules.walkSteps(homeIsDefault = true).first())
    }

    @Test fun homeStepOnlyWhileFlexUiIsNotHome() {
        assertEquals(SetupStep.entries, SetupRules.walkSteps(homeIsDefault = false))
        assertEquals(SetupStep.entries - SetupStep.HOME, SetupRules.walkSteps(homeIsDefault = true))
    }

    @Test fun onlyTheWallpapersAreNeverCheckedLater() =
        assertEquals(listOf(Need.BOARD_WALLPAPER, Need.INK_WALLPAPER), Need.entries.filterNot { it.checked })

    @Test fun inkAsksForItsPaper() = assertEquals(listOf(Need.INK_WALLPAPER), SetupRules.uses(SetupStep.LOOK, FlexSettings(style = Style.INK), true))
    @Test fun bigBoardStillAsksForTheGrid() = assertEquals(listOf(Need.BOARD_WALLPAPER), SetupRules.uses(SetupStep.LOOK, FlexSettings(style = Style.BOARD), true))
    @Test fun thePaperIsAskedOnTheLookStep() = assertEquals(SetupStep.LOOK, SetupRules.askStep(Need.INK_WALLPAPER, FlexSettings()))

    @Test fun eachStepAsksOnlyWhatItsChoicesUse() {
        val s = FlexSettings(style = Style.BOARD, info = listOf(InfoItem.EVENT))
        assertEquals(listOf(Need.HOME, Need.POST), SetupRules.asks(SetupStep.HOME, s, none, true))
        assertEquals(listOf(Need.BOARD_WALLPAPER), SetupRules.asks(SetupStep.LOOK, s, none, true))
        assertEquals(emptyList<Need>(), SetupRules.asks(SetupStep.LOOK, s.copy(style = Style.PHONE), none, true))
        assertEquals(listOf(Need.CALENDAR), SetupRules.asks(SetupStep.HOME_SCREEN, s, none, true))
        assertEquals(emptyList<Need>(), SetupRules.asks(SetupStep.HOME_SCREEN, s.copy(info = listOf(InfoItem.BATTERY)), none, true))
        assertEquals(listOf(Need.NOTIFICATIONS), SetupRules.asks(SetupStep.NOTIFICATIONS, s, none, true))
        assertEquals(listOf(Need.WRITE_SETTINGS, Need.DND, Need.CALENDAR, Need.ANY_APP), SetupRules.asks(SetupStep.PANEL, s, none, true))
        assertEquals(emptyList<Need>(), SetupRules.asks(SetupStep.PRIVACY, s, none, true))
    }

    @Test fun panelFollowsItsSections() {
        val noAnyApp = FlexSettings(anyApp = false)
        val brightness = noAnyApp.copy(panelSections = sections(PanelSection.BRIGHTNESS, PanelSection.MEDIA))
        assertEquals(listOf(Need.WRITE_SETTINGS), SetupRules.asks(SetupStep.PANEL, brightness, none, true))
        assertEquals(emptyList<Need>(), SetupRules.asks(SetupStep.PANEL, noAnyApp.copy(panelSections = sections(PanelSection.MEDIA)), none, true))
        assertEquals(listOf(Need.WRITE_SETTINGS, Need.DND), SetupRules.asks(SetupStep.PANEL, noAnyApp.copy(panelSections = sections(PanelSection.TOGGLES)), none, true))
    }

    // "Open from any app" is on by default (owner, 2026-11-29): the panel's Next asks for it, unless switched off.
    @Test fun panelAsksForOpenFromAnyAppUnlessSwitchedOff() {
        val media = sections(PanelSection.MEDIA)
        assertEquals(listOf(Need.ANY_APP), SetupRules.asks(SetupStep.PANEL, FlexSettings(panelSections = media), none, true))
        assertEquals(emptyList<Need>(), SetupRules.asks(SetupStep.PANEL, FlexSettings(panelSections = media, anyApp = false), none, true))
        assertEquals(listOf(SetupStep.PANEL), SetupStep.entries.filter { Need.ANY_APP in SetupRules.asks(it, FlexSettings(), none, true) })
    }

    @Test fun nothingAlreadyOnIsAsked() = SetupStep.entries.forEach {
        assertEquals("$it", emptyList<Need>(), SetupRules.asks(it, FlexSettings(style = Style.BOARD, info = listOf(InfoItem.EVENT)), all, true))
    }

    @Test fun notificationsComeWithTheHomeApp() {
        assertEquals(listOf(Need.HOME, Need.POST), SetupRules.asks(SetupStep.HOME, FlexSettings(), none, asksPost = true))
        assertEquals(listOf(Need.HOME), SetupRules.asks(SetupStep.HOME, FlexSettings(), none, asksPost = false))
    }

    // Flex UI already the home app: no home app step, so the first step, Look, asks for them.
    @Test fun notificationsOnLookWhenTheHomeStepIsHidden() {
        assertEquals(listOf(Need.POST), SetupRules.asks(SetupStep.LOOK, FlexSettings(), none, true, homeShown = false))
        assertEquals(listOf(Need.BOARD_WALLPAPER, Need.POST), SetupRules.asks(SetupStep.LOOK, FlexSettings(style = Style.BOARD), none, true, homeShown = false))
        assertEquals(emptyList<Need>(), SetupRules.asks(SetupStep.LOOK, FlexSettings(), none, true, homeShown = true))
    }

    @Test fun beforeAndroid13NotificationsAreNeverAsked() = SetupStep.entries.forEach {
        assertTrue("$it", Need.POST !in SetupRules.asks(it, FlexSettings(), none, asksPost = false, homeShown = false))
    }

    @Test fun theLastStepAsksForNothing() = assertEquals(emptyList<Need>(), SetupRules.asks(SetupStep.DONE, FlexSettings(), none, asksPost = true))

    @Test fun leftOffNeverListsTheWallpaperNorWhatIsUnused() {
        val left = SetupRules.leftOff(FlexSettings(style = Style.BOARD, info = emptyList(), panelSections = sections(PanelSection.MEDIA), anyApp = false), none, true)
        assertEquals(listOf(Need.HOME, Need.NOTIFICATIONS, Need.POST), left)
    }

    @Test fun leftOffIsInNeedOrderAcrossSteps() = assertEquals(
        listOf(Need.CALENDAR, Need.WRITE_SETTINGS, Need.DND, Need.ANY_APP),
        SetupRules.leftOff(FlexSettings(info = listOf(InfoItem.EVENT)), all - Need.CALENDAR - Need.WRITE_SETTINGS - Need.DND - Need.ANY_APP, false),
    )

    @Test fun fixAsksOnlyBrokenInOrder() = assertEquals(
        listOf(Need.NOTIFICATIONS, Need.ANY_APP),
        SetupRules.fixNeeds(setOf(Need.HOME, Need.POST), setOf(Need.HOME, Need.ANY_APP, Need.NOTIFICATIONS, Need.POST)),
    )

    @Test fun fixNeverAsksForTheWallpaper() =
        assertEquals(emptyList<Need>(), SetupRules.fixNeeds(none, setOf(Need.BOARD_WALLPAPER)))

    @Test fun calendarIsFixedUnderTheStepThatUsesIt() {
        assertEquals(SetupStep.HOME_SCREEN, SetupRules.askStep(Need.CALENDAR, FlexSettings(info = listOf(InfoItem.EVENT))))
        assertEquals(SetupStep.PANEL, SetupRules.askStep(Need.CALENDAR, FlexSettings(info = emptyList())))
        assertEquals(SetupStep.PANEL, SetupRules.askStep(Need.ANY_APP, FlexSettings()))
        assertEquals(SetupStep.PANEL, SetupRules.askStep(Need.WRITE_SETTINGS, FlexSettings()))
        assertEquals(SetupStep.PANEL, SetupRules.askStep(Need.DND, FlexSettings()))
        assertEquals(SetupStep.NOTIFICATIONS, SetupRules.askStep(Need.NOTIFICATIONS, FlexSettings()))
        assertEquals(SetupStep.HOME, SetupRules.askStep(Need.HOME, FlexSettings()))
        assertEquals(SetupStep.LOOK, SetupRules.askStep(Need.BOARD_WALLPAPER, FlexSettings()))
        assertEquals(SetupStep.HOME, SetupRules.askStep(Need.POST, FlexSettings()))
    }

    @Test fun usesIgnoresWhatIsOn() = assertTrue(Need.HOME in SetupRules.uses(SetupStep.HOME, FlexSettings(), true))
}
