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

package io.github.rejeb.flexui.setup

import io.github.rejeb.flexui.AppGraph
import io.github.rejeb.flexui.core.setup.CheckAction
import io.github.rejeb.flexui.core.setup.CheckResult
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupCheck
import io.github.rejeb.flexui.core.setup.Trigger
import kotlinx.coroutines.flow.first

/** What Home does after its check: nothing, open the fix, or open the walkthrough (Flex UI became home unopened). */
enum class HomeOutcome { NONE, OPEN_FIX, OPEN_SETUP }

/** Runs [SetupCheck] on the phone's permissions, saves what it learnt, and posts or clears the notification. */
class SetupChecker(private val access: AccessReader, private val store: SetupStore, private val notifier: SetupNotifier) {
    suspend fun run(trigger: Trigger): CheckAction {
        val on = access.on()
        var result: CheckResult? = null
        store.update { m -> SetupCheck.check(on, m, trigger).also { result = it }.let { m.copy(allowed = it.allowed, notified = it.notified) } }
        val action = result?.action ?: CheckAction.NONE
        when (action) {
            CheckAction.NOTIFY -> notifier.post()
            CheckAction.CLEAR -> notifier.clear()
            else -> Unit
        }
        return action
    }

    /** Home showing. Once per install, if Flex UI became the home app before it was ever opened: the walkthrough. */
    suspend fun onHome(): HomeOutcome {
        val mem = store.memory.first()
        if (!mem.setupDone && !mem.setupOffered && Need.HOME in access.on()) {
            store.update { it.copy(setupOffered = true) }
            return HomeOutcome.OPEN_SETUP
        }
        return if (run(Trigger.HOME) == CheckAction.OPEN) HomeOutcome.OPEN_FIX else HomeOutcome.NONE
    }
}

val AppGraph.setupChecker: SetupChecker get() = SetupChecker(access, setup, setupNotifier)
