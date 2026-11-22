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

import io.github.rejeb.flexui.core.settings.AssistantStep

/** What Flex UI could read off the phone for a step: done, not done, or Android wouldn't say. */
enum class Check { DONE, NOT_DONE, UNKNOWN }

/**
 * The "No assistant" switch, what Flex UI read off the phone for the first two steps, the steps the user said they
 * did ([confirmed]) and the checked steps Flex UI once saw done ([seenDone]). The three steps show on every phone.
 */
data class AssistantInputs(
    val enabled: Boolean,
    val assistantNone: Check,
    val geminiOff: Check,
    val confirmed: Set<AssistantStep>,
    val seenDone: Set<AssistantStep>,
)

/**
 * A step is [done]; [needsConfirm] when only the user can say (Android doesn't tell apps); [undone] when Flex UI saw
 * it done and it isn't any more.
 */
data class StepStatus(val step: AssistantStep, val done: Boolean, val needsConfirm: Boolean, val undone: Boolean = false)

data class AssistantStatus(val state: State, val steps: List<StepStatus>) {
    /** OFF: the switch is off. BROKEN: a step Flex UI saw done is undone (an update turned Gemini back on). */
    enum class State { OFF, PENDING, DONE, BROKEN }
}

private fun AssistantInputs.check(step: AssistantStep): Check = when (step) {
    AssistantStep.NONE -> assistantNone
    AssistantStep.GEMINI_OFF -> geminiOff
    // No Android API tells apps what the power button does.
    AssistantStep.POWER_BUTTON -> Check.UNKNOWN
}

fun assistantStatus(i: AssistantInputs): AssistantStatus {
    val steps = AssistantStep.entries.map { s ->
        val c = i.check(s)
        StepStatus(
            s, done = c == Check.DONE || (c == Check.UNKNOWN && s in i.confirmed), needsConfirm = c == Check.UNKNOWN,
            undone = s in i.seenDone && c == Check.NOT_DONE,
        )
    }
    val state = when {
        !i.enabled -> AssistantStatus.State.OFF
        steps.any { it.undone } -> AssistantStatus.State.BROKEN
        steps.all { it.done } -> AssistantStatus.State.DONE
        else -> AssistantStatus.State.PENDING
    }
    return AssistantStatus(state, steps)
}

/** The steps Flex UI can read and reads as done now: remembered, so undoing one later shows as a warning. */
fun newlySeen(i: AssistantInputs): Set<AssistantStep> = AssistantStep.entries.filter { i.check(it) == Check.DONE }.toSet()
