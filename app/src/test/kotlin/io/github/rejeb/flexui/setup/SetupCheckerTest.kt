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

import io.github.rejeb.flexui.core.setup.CheckAction
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupMemory
import io.github.rejeb.flexui.core.setup.Trigger
import io.github.rejeb.flexui.fakes.FakeAccessReader
import io.github.rejeb.flexui.fakes.FakeSetupNotifier
import io.github.rejeb.flexui.fakes.FakeSetupStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupCheckerTest {
    private val n = FakeSetupNotifier()
    private fun checker(on: Set<Need>, mem: SetupMemory, store: FakeSetupStore = FakeSetupStore(mem)) =
        SetupChecker(FakeAccessReader(on = on), SetupStore(store), n) to store

    @Test fun aSwitchedOffAccessPostsTheNotificationOnce() = runTest {
        val (c, store) = checker(Need.entries.toSet() - Need.ANY_APP, SetupMemory(setupDone = true, allowed = setOf(Need.HOME, Need.ANY_APP, Need.POST)))
        assertEquals(CheckAction.NOTIFY, c.run(Trigger.UPDATE)); assertEquals(1, n.posts)
        assertEquals(setOf(Need.ANY_APP), store.state.value.notified)
        assertEquals(CheckAction.NONE, c.run(Trigger.HOME)); assertEquals(1, n.posts)
    }

    @Test fun whatIsOnIsRememberedAsAllowed() = runTest {
        val (c, store) = checker(setOf(Need.HOME, Need.DND), SetupMemory(setupDone = true, allowed = setOf(Need.CALENDAR)))
        c.run(Trigger.BOOT)
        assertTrue(store.state.value.allowed.containsAll(setOf(Need.HOME, Need.DND, Need.CALENDAR)))
    }

    @Test fun everythingBackOnClearsIt() = runTest {
        val (c, store) = checker(Need.entries.toSet(), SetupMemory(setupDone = true, allowed = setOf(Need.ANY_APP), notified = setOf(Need.ANY_APP)))
        assertEquals(CheckAction.CLEAR, c.run(Trigger.HOME)); assertEquals(1, n.clears); assertEquals(0, n.posts)
        assertEquals(emptySet<Need>(), store.state.value.notified)
    }

    @Test fun homeOffersTheWalkthroughOnceWhenFlexUiBecameHomeUnopened() = runTest {
        val (c, store) = checker(setOf(Need.HOME), SetupMemory())
        assertEquals(HomeOutcome.OPEN_SETUP, c.onHome()); assertTrue(store.state.value.setupOffered)
        assertEquals(HomeOutcome.NONE, c.onHome())
    }

    @Test fun homeOpensTheFixWithoutNotifications() = runTest {
        val (c, _) = checker(Need.entries.toSet() - Need.ANY_APP - Need.POST, SetupMemory(setupDone = true, setupOffered = true, allowed = setOf(Need.ANY_APP)))
        assertEquals(HomeOutcome.OPEN_FIX, c.onHome()); assertEquals(0, n.posts)
        assertEquals(HomeOutcome.NONE, c.onHome())
    }

    @Test fun homeWithNotificationsPostsInsteadOfOpening() = runTest {
        val (c, _) = checker(Need.entries.toSet() - Need.ANY_APP, SetupMemory(setupDone = true, setupOffered = true, allowed = setOf(Need.ANY_APP)))
        assertEquals(HomeOutcome.NONE, c.onHome()); assertEquals(1, n.posts)
    }
}
