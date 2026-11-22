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
import org.junit.Assert.assertNull
import org.junit.Test

/** The walkthrough saved with the activity's state, so it comes back after Android ends the app in the background. */
class SetupWalkCodecTest {
    @Test fun roundTripEveryFieldChanged() {
        val w = SetupWalk(
            mode = WalkMode.FIX, steps = listOf(SetupStep.LOOK, SetupStep.PANEL, SetupStep.DONE), fix = listOf(Need.DND, Need.CALENDAR),
            index = 1, later = setOf(Need.CALENDAR), kept = setOf(Need.DND), stillOff = setOf(Need.ANY_APP), noScreen = setOf(Need.BOARD_WALLPAPER),
            queue = listOf(Need.WRITE_SETTINGS, Need.DND), popup = Need.DND, after = After.NEXT, asking = Need.DND, finished = true,
            quiet = true, opening = Need.CALENDAR,
        )
        assertEquals(w, SetupWalkCodec.decode(SetupWalkCodec.encode(w)))
    }

    @Test fun aFreshWalkRoundTrips() {
        val w = SetupWalk.start(WalkMode.SETUP, homeIsDefault = false, on = emptySet(), allowed = emptySet())
        assertEquals(w, SetupWalkCodec.decode(SetupWalkCodec.encode(w)))
    }

    @Test fun nothingSavedOrCorruptIsNoWalk() = listOf(null, "", "{not json", "[]", "{}", """{"mode":"SIDEWAYS"}""").forEach {
        assertNull(it, SetupWalkCodec.decode(it))
    }

    @Test fun unknownNamesAreDroppedAndTheIndexStaysOnAStep() {
        val w = SetupWalkCodec.decode("""{"mode":"REVIEW","steps":["LOOK","NOPE","DONE"],"index":9,"later":["CALENDAR","SUN"],"popup":"SUN","queue":["SUN"]}""")!!
        assertEquals(listOf(SetupStep.LOOK, SetupStep.DONE), w.steps); assertEquals(1, w.index)
        assertEquals(setOf(Need.CALENDAR), w.later); assertNull(w.popup); assertEquals(emptyList<Need>(), w.queue)
    }

    // Saved before Flex UI's notifications moved to the home app step (2026-12-06): the old step is dropped.
    @Test fun aWalkSavedWithTheOldNotificationsStepDecodes() {
        val w = SetupWalkCodec.decode(
            """{"mode":"SETUP","steps":["HOME","LOOK","HOME_SCREEN","NOTIFICATIONS","PANEL","PRIVACY","ALERTS","DONE"],"index":6}""",
        )!!
        assertEquals(7, w.steps.size); assertEquals(SetupStep.DONE, w.step)
    }

    // A popup must be one of the queue's, or the walk would show a popup nothing moves on from.
    @Test fun aPopupOutsideItsQueueIsDropped() {
        val w = SetupWalkCodec.decode("""{"mode":"SETUP","steps":["HOME","DONE"],"queue":["HOME"],"popup":"DND"}""")!!
        assertNull(w.popup); assertEquals(emptyList<Need>(), w.queue)
    }
}
