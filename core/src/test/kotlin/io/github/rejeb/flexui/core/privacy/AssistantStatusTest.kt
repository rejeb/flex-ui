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

package io.github.rejeb.flexui.core.privacy

import io.github.rejeb.flexui.core.privacy.AssistantStatus.State
import io.github.rejeb.flexui.core.settings.AssistantStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantStatusTest {
    private fun inputs(
        enabled: Boolean = true, none: Check = Check.NOT_DONE, gemini: Check = Check.NOT_DONE,
        confirmed: Set<AssistantStep> = emptySet(), seen: Set<AssistantStep> = emptySet(),
    ) = AssistantInputs(enabled, none, gemini, confirmed, seen)
    private fun AssistantStatus.step(s: AssistantStep) = steps.first { it.step == s }

    @Test fun switchOff() = assertEquals(State.OFF, assistantStatus(inputs(enabled = false)).state)
    @Test fun threeStepsOnEveryPhone() = assistantStatus(inputs()).run { assertEquals(State.PENDING, state); assertEquals(AssistantStep.entries, steps.map { it.step }) }
    @Test fun powerButtonAlwaysNeedsConfirmation() = assertTrue(assistantStatus(inputs()).steps.last().needsConfirm)
    @Test fun allDone() = assertEquals(State.DONE, assistantStatus(inputs(none = Check.DONE, gemini = Check.DONE, confirmed = setOf(AssistantStep.POWER_BUTTON))).state)
    @Test fun brandsMapAndUnknownIsOther() {
        assertEquals(Brand.SAMSUNG, brandOf("samsung")); assertEquals(Brand.OPPO_ONEPLUS_REALME, brandOf("OnePlus")); assertEquals(Brand.OTHER, brandOf("Fairphone"))
        assertEquals(Brand.GOOGLE, brandOf("Google")); assertEquals(Brand.XIAOMI, brandOf("Xiaomi")); assertEquals(Brand.XIAOMI, brandOf("POCO")); assertEquals(Brand.XIAOMI, brandOf("Redmi"))
        assertEquals(Brand.OPPO_ONEPLUS_REALME, brandOf("OPPO")); assertEquals(Brand.OPPO_ONEPLUS_REALME, brandOf("realme")); assertEquals(Brand.VIVO, brandOf("vivo"))
        assertEquals(Brand.MOTOROLA, brandOf(" motorola ")); assertEquals(Brand.HONOR, brandOf("HONOR")); assertEquals(Brand.OTHER, brandOf(""))
    }
    @Test fun everyBrandHasAPath() = Brand.entries.forEach { assertTrue(PowerButtonHelp.pathFor(it).isNotBlank()) }
    @Test fun unknownNeedsConfirmation() = assistantStatus(inputs(none = Check.UNKNOWN, gemini = Check.DONE)).run { assertTrue(steps.first().needsConfirm); assertEquals(State.PENDING, state) }
    @Test fun confirmedUnknownCountsAsDone() = assertEquals(State.DONE, assistantStatus(inputs(none = Check.UNKNOWN, gemini = Check.DONE, confirmed = setOf(AssistantStep.NONE, AssistantStep.POWER_BUTTON))).state)
    // A check that can be read wins over an old "yes": the assistant is set again.
    @Test fun aReadableCheckBeatsAConfirmation() = assistantStatus(inputs(none = Check.NOT_DONE, confirmed = setOf(AssistantStep.NONE))).step(AssistantStep.NONE).run { assertFalse(done); assertFalse(needsConfirm) }
    @Test fun geminiBackOnResumeIsBroken() = assertEquals(State.BROKEN, assistantStatus(inputs(none = Check.DONE, gemini = Check.NOT_DONE, seen = setOf(AssistantStep.GEMINI_OFF))).state)
    @Test fun fixedAgainIsNoLongerBroken() = assertEquals(
        State.DONE, assistantStatus(inputs(none = Check.DONE, gemini = Check.DONE, confirmed = setOf(AssistantStep.POWER_BUTTON), seen = setOf(AssistantStep.GEMINI_OFF))).state,
    )
    // The warning names what came back: Gemini, or an assistant app.
    @Test fun undoneStepsAreMarked() = assistantStatus(inputs(none = Check.NOT_DONE, gemini = Check.NOT_DONE, seen = setOf(AssistantStep.NONE))).run {
        assertTrue(step(AssistantStep.NONE).undone); assertFalse(step(AssistantStep.GEMINI_OFF).undone); assertFalse(step(AssistantStep.POWER_BUTTON).undone)
    }
    @Test fun neverSeenDoneIsOnlyPending() = assertEquals(State.PENDING, assistantStatus(inputs(none = Check.DONE, gemini = Check.NOT_DONE)).state)
    @Test fun switchingOffKeepsTheSteps() = assistantStatus(inputs(enabled = false, gemini = Check.DONE, seen = setOf(AssistantStep.NONE))).run {
        assertEquals(State.OFF, state); assertTrue(step(AssistantStep.GEMINI_OFF).done); assertEquals(3, steps.size)
    }
    @Test fun newlySeenIsTheCheckedStepsDoneNow() {
        assertEquals(setOf(AssistantStep.NONE), newlySeen(inputs(none = Check.DONE, gemini = Check.NOT_DONE, confirmed = setOf(AssistantStep.POWER_BUTTON))))
        assertEquals(emptySet<AssistantStep>(), newlySeen(inputs(none = Check.UNKNOWN, confirmed = setOf(AssistantStep.NONE))))
        assertEquals(setOf(AssistantStep.NONE, AssistantStep.GEMINI_OFF), newlySeen(inputs(none = Check.DONE, gemini = Check.DONE)))
    }
}
