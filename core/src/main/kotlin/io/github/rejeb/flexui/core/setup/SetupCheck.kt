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

/**
 * What Flex UI remembers between checks. [setupDone]: the walkthrough was closed once. [setupOffered]: Home opened it
 * once already. [allowed]: every permission seen on. [notified]: the broken ones already reported.
 */
data class SetupMemory(
    val setupDone: Boolean = false,
    val setupOffered: Boolean = false,
    val allowed: Set<Need> = emptySet(),
    val notified: Set<Need> = emptySet(),
)

/** What ran the check: Home showing, a restart, a Flex UI update. */
/**
 * When the check runs. Only [HOME] can open the fix itself; after a restart, an update or the walkthrough closing in
 * settings ([SETTINGS]), a newly broken permission Flex UI can't notify about waits for the next Home.
 */
enum class Trigger { HOME, BOOT, UPDATE, SETTINGS }

/** NONE: nothing to do. CLEAR: remove the notification. NOTIFY: post it. OPEN: open the fix now. */
enum class CheckAction { NONE, CLEAR, NOTIFY, OPEN }

data class CheckResult(val allowed: Set<Need>, val broken: List<Need>, val action: CheckAction, val notified: Set<Need>)

/** Port of the prototype's setupCheck and keepOff (`js/setup.js`). */
object SetupCheck {
    /**
     * One check. A permission allowed before (or on now) that is off now is broken; only a newly broken one is
     * reported: by the notification when Flex UI may post one ([Need.POST] on), else by opening the fix the next
     * time Home shows. A dismissed notification stays dismissed until something else breaks, or a fixed one breaks again.
     */
    fun check(on: Set<Need>, mem: SetupMemory, trigger: Trigger): CheckResult {
        val allowed = Need.entries.filterTo(LinkedHashSet()) { it.checked && (it in on || it in mem.allowed) }
        val broken = allowed.filter { it !in on }
        val kept = mem.notified.filterTo(LinkedHashSet()) { it in broken }
        fun result(action: CheckAction, notified: Set<Need>) = CheckResult(allowed, broken, action, notified)
        return when {
            !mem.setupDone -> result(CheckAction.NONE, kept)
            broken.isEmpty() -> result(CheckAction.CLEAR, emptySet())
            broken.none { it !in mem.notified } -> result(CheckAction.NONE, kept)
            Need.POST in on -> result(CheckAction.NOTIFY, broken.toSet())
            trigger == Trigger.HOME -> result(CheckAction.OPEN, broken.toSet())
            // No way to tell the user yet: wait for Home.
            else -> result(CheckAction.NONE, kept)
        }
    }

    /** "Keep it off" in the fix: Flex UI forgets [need] was allowed, so it's never reported again. */
    fun keepOff(mem: SetupMemory, need: Need): SetupMemory = mem.copy(allowed = mem.allowed - need, notified = mem.notified - need)
}
