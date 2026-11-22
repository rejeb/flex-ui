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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** The prototype's "check:" and "keep it off:" cases (docs/ui-prototype/js/tests.js). */
class SetupCheckTest {
    private fun done(allowed: Set<Need>, notified: Set<Need> = emptySet()) = SetupMemory(setupDone = true, allowed = allowed, notified = notified)

    @Test fun aPermissionSeenOnIsRememberedAsAllowed() =
        assertEquals(setOf(Need.HOME, Need.DND), SetupCheck.check(setOf(Need.HOME, Need.DND), done(setOf(Need.HOME)), Trigger.HOME).allowed)

    @Test fun newlyBrokenPostsOnceThenStaysQuiet() {
        val r = SetupCheck.check(setOf(Need.HOME, Need.POST), done(setOf(Need.HOME, Need.ANY_APP, Need.POST)), Trigger.UPDATE)
        assertEquals(listOf(Need.ANY_APP), r.broken); assertEquals(CheckAction.NOTIFY, r.action); assertEquals(setOf(Need.ANY_APP), r.notified)
        assertEquals(CheckAction.NONE, SetupCheck.check(setOf(Need.HOME, Need.POST), done(r.allowed, r.notified), Trigger.HOME).action)
    }

    @Test fun somethingElseBreakingPostsANewNotification() {
        val r = SetupCheck.check(setOf(Need.HOME, Need.POST), done(setOf(Need.HOME, Need.NOTIFICATIONS, Need.ANY_APP, Need.POST), setOf(Need.ANY_APP)), Trigger.HOME)
        assertEquals(CheckAction.NOTIFY, r.action); assertEquals(setOf(Need.NOTIFICATIONS, Need.ANY_APP), r.notified)
        assertEquals(listOf(Need.NOTIFICATIONS, Need.ANY_APP), r.broken)
    }

    @Test fun aFixedPermissionThatBreaksAgainIsNewAgain() {
        val fixed = SetupCheck.check(setOf(Need.HOME, Need.ANY_APP, Need.POST), done(setOf(Need.HOME, Need.ANY_APP, Need.POST), setOf(Need.ANY_APP)), Trigger.HOME)
        assertEquals(CheckAction.CLEAR, fixed.action); assertEquals(emptySet<Need>(), fixed.notified)
        assertEquals(CheckAction.NOTIFY, SetupCheck.check(setOf(Need.HOME, Need.POST), done(fixed.allowed, fixed.notified), Trigger.HOME).action)
    }

    @Test fun aNeverAllowedPermissionIsNeverReported() =
        assertEquals(CheckAction.CLEAR, SetupCheck.check(setOf(Need.HOME, Need.POST), done(setOf(Need.HOME, Need.POST)), Trigger.HOME).action)

    @Test fun withoutNotificationsHomeOpensTheFixAndBootWaits() {
        val boot = SetupCheck.check(setOf(Need.HOME), done(setOf(Need.HOME, Need.ANY_APP)), Trigger.BOOT)
        assertEquals(CheckAction.NONE, boot.action); assertEquals(emptySet<Need>(), boot.notified)
        val home = SetupCheck.check(setOf(Need.HOME), done(boot.allowed, boot.notified), Trigger.HOME)
        assertEquals(CheckAction.OPEN, home.action); assertEquals(setOf(Need.ANY_APP), home.notified)
    }

    @Test fun anUpdateWithoutNotificationsAlsoWaitsForHome() =
        assertEquals(CheckAction.NONE, SetupCheck.check(setOf(Need.HOME), done(setOf(Need.HOME, Need.ANY_APP)), Trigger.UPDATE).action)

    @Test fun theNotificationsThemselvesBrokenOpenTheFixFromHome() {
        val r = SetupCheck.check(setOf(Need.HOME), done(setOf(Need.HOME, Need.POST)), Trigger.HOME)
        assertEquals(listOf(Need.POST), r.broken); assertEquals(CheckAction.OPEN, r.action)
    }

    @Test fun nothingBeforeTheWalkthroughIsFinished() {
        val r = SetupCheck.check(setOf(Need.DND), SetupMemory(setupDone = false, allowed = setOf(Need.HOME)), Trigger.HOME)
        assertEquals(CheckAction.NONE, r.action); assertEquals(setOf(Need.HOME, Need.DND), r.allowed)
    }

    @Test fun theWallpaperIsNeverChecked() {
        val r = SetupCheck.check(setOf(Need.BOARD_WALLPAPER, Need.POST), done(setOf(Need.POST)), Trigger.HOME)
        assertFalse(Need.BOARD_WALLPAPER in r.allowed)
        val off = SetupCheck.check(setOf(Need.POST), done(setOf(Need.POST, Need.BOARD_WALLPAPER)), Trigger.HOME)
        assertEquals(CheckAction.CLEAR, off.action); assertFalse(Need.BOARD_WALLPAPER in off.allowed)
    }

    @Test fun keepItOffForgetsItSoItIsNeverReportedAgain() {
        val m = SetupCheck.keepOff(done(setOf(Need.HOME, Need.ANY_APP), setOf(Need.ANY_APP)), Need.ANY_APP)
        assertEquals(setOf(Need.HOME), m.allowed); assertEquals(emptySet<Need>(), m.notified)
        assertEquals(CheckAction.CLEAR, SetupCheck.check(setOf(Need.HOME, Need.POST), m, Trigger.HOME).action)
    }

    // The walkthrough closed in settings: like a restart, it can't open the fix there, so the next Home does.
    @Test fun closingTheWalkthroughLeavesANewlyBrokenOneForHome() {
        val mem = done(setOf(Need.HOME, Need.CALENDAR))
        val r = SetupCheck.check(setOf(Need.HOME), mem, Trigger.SETTINGS)
        assertEquals(CheckAction.NONE, r.action); assertEquals(emptySet<Need>(), r.notified)
        assertEquals(CheckAction.OPEN, SetupCheck.check(setOf(Need.HOME), mem.copy(allowed = r.allowed, notified = r.notified), Trigger.HOME).action)
    }
}
