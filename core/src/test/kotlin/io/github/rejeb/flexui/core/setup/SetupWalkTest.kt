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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The prototype's walkthrough interactions that need no screen (`js/itests.js`, setup). */
class SetupWalkTest {
    private val all = Need.entries.toSet()
    private fun onBut(vararg off: Need) = all - off.toSet()
    private val s = FlexSettings()

    /** A walk in [mode] moved to [step] without asking anything. */
    private fun at(step: SetupStep, mode: WalkMode = WalkMode.REVIEW, home: Boolean = true): SetupWalk {
        var w = SetupWalk.start(mode, home, all, emptySet())
        while (w.step != step) w = w.next(s, all, true)
        return w
    }

    @Test fun startsOnTheFirstStepWithNothingOpen() {
        val w = SetupWalk.start(WalkMode.SETUP, homeIsDefault = false, on = emptySet(), allowed = emptySet())
        assertEquals(SetupStep.HOME, w.step); assertNull(w.popup); assertFalse(w.finished)
        assertEquals(SetupStep.LOOK, SetupWalk.start(WalkMode.SETUP, true, emptySet(), emptySet()).step)
    }

    // Owner, 2026-12-06: Next opens Android's screen or dialog at once, and the next one by itself on return.
    @Test fun nextOpensAndroidAtOnce() {
        val off = onBut(Need.WRITE_SETTINGS, Need.DND)
        var w = at(SetupStep.PANEL).next(s, off, true)
        assertEquals(SetupStep.PANEL, w.step); assertEquals(listOf(Need.WRITE_SETTINGS, Need.DND), w.queue); assertEquals(After.NEXT, w.after)
        assertNull(w.sheet); assertEquals(Need.WRITE_SETTINGS, w.opening); assertTrue(w.quiet)
        w = w.opened(); assertEquals(Need.WRITE_SETTINGS, w.asking); assertNull(w.opening)
        w = w.returned(onBut(Need.DND)); assertEquals(Need.DND, w.opening); assertNull(w.sheet); assertNull(w.asking)
        w = w.opened().returned(all); assertEquals(SetupStep.PRIVACY, w.step); assertNull(w.popup); assertEquals(emptyList<Need>(), w.queue)
    }

    @Test fun aNeedTurnedOnMeanwhileIsSkipped() {
        var w = at(SetupStep.PANEL).next(s, onBut(Need.WRITE_SETTINGS, Need.DND), true)
        w = w.opened().returned(all) // DND turned on too (another app, or the same screen)
        assertEquals(SetupStep.PRIVACY, w.step); assertNull(w.popup); assertNull(w.opening)
    }

    // "Don't allow" in Android's dialog is the user's answer: the walk goes on as with Not now (a line asks later).
    @Test fun aRefusedDialogMovesOnAsNotNow() {
        val es = s.copy(info = listOf(InfoItem.EVENT)); val off = onBut(Need.CALENDAR)
        val w = at(SetupStep.HOME_SCREEN).next(es, off, true).opened().returned(off, dialog = true)
        assertEquals(SetupStep.NOTIFICATIONS, w.step); assertEquals(setOf(Need.CALENDAR), w.later); assertNull(w.sheet); assertNull(w.opening)
    }

    // The dialog's answer, then onResume: the second return changes nothing.
    @Test fun aDialogAnswerSeenTwiceMovesOnce() {
        val es = s.copy(info = listOf(InfoItem.EVENT)); val off = onBut(Need.CALENDAR)
        val once = at(SetupStep.HOME_SCREEN).next(es, off, true).opened().returned(off, dialog = true)
        assertEquals(once, once.returned(off))
    }

    // Back from a screen still off is often being lost there: the popup shows, with Try again and the help.
    @Test fun aScreenStillOffShowsThePopup() {
        val off = onBut(Need.NOTIFICATIONS)
        var w = at(SetupStep.NOTIFICATIONS).next(s, off, true).opened().returned(off)
        assertEquals(Need.NOTIFICATIONS, w.sheet); assertEquals(setOf(Need.NOTIFICATIONS), w.stillOff); assertEquals(SetupStep.NOTIFICATIONS, w.step)
        assertNull(w.opening)
        w = w.allow(); assertEquals(Need.NOTIFICATIONS, w.opening)
        w = w.opened().returned(all)
        assertEquals(emptySet<Need>(), w.stillOff); assertEquals(SetupStep.PANEL, w.step)
    }

    // Play: the accessibility service only behind its notice and an explicit Allow.
    @Test fun openFromAnyAppShowsItsPopupFirst() {
        var w = at(SetupStep.PANEL).next(s, onBut(Need.ANY_APP), true)
        assertEquals(Need.ANY_APP, w.sheet); assertNull(w.opening)
        w = w.allow(); assertEquals(Need.ANY_APP, w.opening)
    }

    @Test fun anyAppAfterTheOthersShowsItsPopup() {
        var w = at(SetupStep.PANEL).next(s, onBut(Need.WRITE_SETTINGS, Need.ANY_APP), true)
        assertEquals(Need.WRITE_SETTINGS, w.opening)
        w = w.opened().returned(onBut(Need.ANY_APP))
        assertEquals(Need.ANY_APP, w.sheet); assertNull(w.opening)
    }

    // Owner, 2026-12-06: Flex UI's notifications right after the home app.
    @Test fun homeThenNotifications() {
        var w = SetupWalk.start(WalkMode.SETUP, false, emptySet(), emptySet()).next(s, emptySet(), true)
        assertEquals(listOf(Need.HOME, Need.POST), w.queue); assertEquals(Need.HOME, w.opening); assertNull(w.sheet)
        w = w.opened().returned(setOf(Need.HOME)); assertEquals(Need.POST, w.opening); assertNull(w.sheet)
        w = w.opened().returned(setOf(Need.HOME, Need.POST), dialog = true)
        assertEquals(SetupStep.LOOK, w.step); assertNull(w.popup)
    }

    // Flex UI can't be the home screen without it: refused, its popup stays (Try again / Cancel), even from a dialog.
    @Test fun homeRefusedKeepsItsPopup() {
        val w = SetupWalk.start(WalkMode.SETUP, false, emptySet(), emptySet()).next(s, emptySet(), true).opened().returned(emptySet(), dialog = true)
        assertEquals(Need.HOME, w.sheet); assertEquals(setOf(Need.HOME), w.stillOff); assertEquals(SetupStep.HOME, w.step); assertEquals(emptySet<Need>(), w.later)
    }

    @Test fun beforeAndroid13TheHomeStepAsksOnlyForTheHomeApp() {
        val w = SetupWalk.start(WalkMode.SETUP, false, on = emptySet(), allowed = emptySet()).next(s, emptySet(), false)
        assertEquals(listOf(Need.HOME), w.queue)
    }

    @Test fun nothingToOpenShowsThePopup() {
        val w = at(SetupStep.NOTIFICATIONS).next(s, onBut(Need.NOTIFICATIONS), true).opened().unopened()
        assertEquals(Need.NOTIFICATIONS, w.sheet); assertEquals(setOf(Need.NOTIFICATIONS), w.noScreen); assertNull(w.asking)
    }

    // Android would only open App info (a permission refused for good): the popup explains first.
    @Test fun loudShowsThePopupInsteadOfOpening() {
        val w = at(SetupStep.HOME_SCREEN).next(s.copy(info = listOf(InfoItem.EVENT)), onBut(Need.CALENDAR), true)
        assertEquals(Need.CALENDAR, w.opening)
        val loud = w.loud(); assertEquals(Need.CALENDAR, loud.sheet); assertNull(loud.opening)
    }

    @Test fun theFixKeepsItsPopups() {
        var w = SetupWalk.start(WalkMode.FIX, true, onBut(Need.CALENDAR), setOf(Need.CALENDAR))
        assertEquals(Need.CALENDAR, w.sheet); assertNull(w.opening)
        w = w.dismiss().askOne(Need.CALENDAR); assertEquals(Need.CALENDAR, w.sheet); assertNull(w.opening)
    }

    @Test fun returningWithoutHavingAskedChangesNothing() {
        val w = at(SetupStep.PANEL).next(s, onBut(Need.WRITE_SETTINGS), true)
        assertEquals(w, w.returned(all))
    }

    @Test fun notNowIsNotAskedAgainOnNext() {
        val off = onBut(Need.WRITE_SETTINGS)
        var w = at(SetupStep.PANEL).next(s, off, true).opened().returned(off).notNow(off)
        assertEquals(SetupStep.PRIVACY, w.step); assertEquals(setOf(Need.WRITE_SETTINGS), w.later)
        w = w.back(); assertEquals(SetupStep.PANEL, w.step)
        assertEquals(emptyList<Need>(), w.pending(s, off, true))
        w = w.next(s, off, true); assertNull(w.popup); assertEquals(SetupStep.PRIVACY, w.step)
    }

    @Test fun pendingFollowsTheChoices() {
        val w = at(SetupStep.HOME_SCREEN)
        val off = onBut(Need.CALENDAR)
        assertEquals(listOf(Need.CALENDAR), w.pending(s.copy(info = listOf(InfoItem.EVENT)), off, true))
        assertEquals(emptyList<Need>(), w.pending(s.copy(info = emptyList()), off, true))
    }

    // A put-off need's line asks again: straight in Android, no popup first.
    @Test fun aPutOffLineOpensAndroidAtOnce() {
        val off = onBut(Need.CALENDAR)
        val es = s.copy(info = listOf(InfoItem.EVENT))
        var w = at(SetupStep.HOME_SCREEN).next(es, off, true).opened().returned(off, dialog = true).back()
        assertEquals(SetupStep.HOME_SCREEN, w.step); assertEquals(setOf(Need.CALENDAR), w.later)
        w = w.askOne(Need.CALENDAR); assertEquals(Need.CALENDAR, w.opening); assertNull(w.sheet); assertEquals(After.STAY, w.after)
        w = w.opened().returned(all); assertNull(w.popup); assertEquals(SetupStep.HOME_SCREEN, w.step)
    }

    @Test fun dismissStaysOnTheStep() {
        val w = at(SetupStep.PANEL).next(s, onBut(Need.WRITE_SETTINGS, Need.DND), true).dismiss()
        assertNull(w.popup); assertEquals(emptyList<Need>(), w.queue); assertEquals(SetupStep.PANEL, w.step); assertEquals(After.STAY, w.after)
        assertNull(w.opening); assertFalse(w.quiet)
    }

    @Test fun lastStepFinishesAtOnce() {
        assertTrue(at(SetupStep.DONE).next(s, onBut(Need.POST), true).finished)
        assertTrue(at(SetupStep.DONE).next(s, all, true).finished)
    }

    @Test fun nextNeverGoesPastTheLastStep() {
        val w = at(SetupStep.DONE)
        assertEquals(w.steps.lastIndex, w.index)
    }

    @Test fun fixOpensItsPopupsRightAway() {
        val on = onBut(Need.NOTIFICATIONS, Need.ANY_APP)
        var w = SetupWalk.start(WalkMode.FIX, true, on, setOf(Need.HOME, Need.NOTIFICATIONS, Need.ANY_APP, Need.POST))
        assertEquals(listOf(Need.NOTIFICATIONS, Need.ANY_APP), w.fix); assertNull(w.step)
        assertEquals(Need.NOTIFICATIONS, w.popup); assertEquals(After.STAY, w.after)
        assertEquals(listOf(Need.NOTIFICATIONS, Need.ANY_APP), w.fixLeft(on))
        w = w.keepOff(on)
        assertEquals(setOf(Need.NOTIFICATIONS), w.kept); assertEquals(Need.ANY_APP, w.popup)
        assertEquals(listOf(Need.ANY_APP), w.fixLeft(on))
        w = w.allow().opened().returned(all)
        assertNull(w.popup); assertEquals(emptyList<Need>(), w.fixLeft(all)); assertFalse(w.finished)
    }

    @Test fun aFixWithNothingBrokenOpensNoPopup() {
        val w = SetupWalk.start(WalkMode.FIX, true, all, setOf(Need.HOME))
        assertEquals(emptyList<Need>(), w.fix); assertNull(w.popup)
    }

    @Test fun backNeverGoesBelowTheFirstStep() {
        val w = SetupWalk.start(WalkMode.SETUP, false, emptySet(), emptySet())
        assertEquals(0, w.back().index)
    }

    @Test fun backClosesAnOpenPopup() {
        val w = at(SetupStep.PANEL).next(s, onBut(Need.WRITE_SETTINGS), true).opened().returned(onBut(Need.WRITE_SETTINGS)).back()
        assertNull(w.popup); assertNull(w.opening); assertEquals(SetupStep.NOTIFICATIONS, w.step)
    }

    // Android had no screen to open: the popup stays and says so, until an Allow opens something.
    @Test fun nothingOpenedSaysSoUntilTheNextAllow() {
        var w = at(SetupStep.LOOK).next(s.copy(style = io.github.rejeb.flexui.core.settings.Style.BOARD), onBut(Need.BOARD_WALLPAPER), true)
        w = w.opened().unopened()
        assertEquals(Need.BOARD_WALLPAPER, w.sheet); assertNull(w.asking); assertEquals(setOf(Need.BOARD_WALLPAPER), w.noScreen)
        assertEquals(SetupStep.LOOK, w.step)
        w = w.allow().opened()
        assertEquals(emptySet<Need>(), w.noScreen); assertEquals(Need.BOARD_WALLPAPER, w.asking)
    }

    // Ink's paper is asked on the Look step like Big Board's grid.
    @Test fun inkAsksForThePaperOnNext() {
        val w = at(SetupStep.LOOK).next(s.copy(style = io.github.rejeb.flexui.core.settings.Style.INK), onBut(Need.INK_WALLPAPER), true)
        assertEquals(Need.INK_WALLPAPER, w.opening); assertNull(w.sheet); assertEquals(SetupStep.LOOK, w.step)
    }

    @Test fun nothingOpenedWithoutAskingChangesNothing() {
        val w = at(SetupStep.PANEL)
        assertEquals(w, w.unopened())
    }

    // The Setup row (owner, 2026-11-28): straight to what needs a fix, skipping the rest; all well, the last page.
    @Test fun theRowOpensTheFirstSetupWhileItIsntDone() {
        val w = SetupWalk.fromRow(setupDone = false, homeIsDefault = true, on = onBut(Need.DND), allowed = all)
        assertEquals(WalkMode.SETUP, w.mode); assertEquals(0, w.index)
    }

    @Test fun theRowOpensTheFixWhenSomethingNeedsOne() {
        val w = SetupWalk.fromRow(setupDone = true, homeIsDefault = true, on = onBut(Need.DND), allowed = all)
        assertEquals(WalkMode.FIX, w.mode); assertEquals(listOf(Need.DND), w.fix); assertEquals(Need.DND, w.popup)
    }

    // Off but never allowed ("All set · N off") is not broken: the last page names it, Back reaches its step.
    @Test fun theRowOpensTheLastPageWhenNothingIsBroken() {
        val w = SetupWalk.fromRow(setupDone = true, homeIsDefault = true, on = onBut(Need.DND), allowed = onBut(Need.DND))
        assertEquals(WalkMode.REVIEW, w.mode); assertEquals(SetupStep.DONE, w.step); assertNull(w.popup)
        assertEquals(SetupStep.PRIVACY, w.back().step)
    }
}
