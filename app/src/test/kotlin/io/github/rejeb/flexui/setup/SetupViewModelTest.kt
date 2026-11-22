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

import androidx.datastore.core.DataStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.github.rejeb.flexui.AppGraph
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupMemory
import io.github.rejeb.flexui.core.setup.SetupStep
import io.github.rejeb.flexui.core.setup.WalkMode
import io.github.rejeb.flexui.fakes.FakeAccessReader
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Saves that must land although settings close (and the view model is cleared) right after them. */
@RunWith(RobolectricTestRunner::class)
class SetupViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    /** Like DataStore: the write runs in the caller's coroutine, so a cancelled caller loses it. */
    private class SlowStore(initial: SetupMemory) : DataStore<SetupMemory> {
        val state = MutableStateFlow(initial)
        val gate = CompletableDeferred<Unit>()
        override val data = state
        override suspend fun updateData(transform: suspend (t: SetupMemory) -> SetupMemory): SetupMemory {
            gate.await()
            return transform(state.value).also { state.value = it }
        }
    }

    private fun graph(store: SlowStore): AppGraph {
        val fake = FakeAppGraph(setup = SetupMemory())
        return object : AppGraph by fake { override val setup = SetupStore(store) }
    }

    @Test fun closingTheFirstSetupIsSavedEvenWhenSettingsCloseAtOnce() {
        val store = SlowStore(SetupMemory())
        val vm = SetupViewModel(graph(store), SavedStateHandle())
        vm.start(WalkMode.SETUP, at = SetupStep.DONE)
        vm.next()
        assertTrue(vm.closeSettings.value)
        vm.viewModelScope.cancel() // settings finished: the view model is cleared
        store.gate.complete(Unit)
        assertTrue(store.state.value.setupDone)
    }

    @Test fun keepItOffIsSavedEvenWhenSettingsCloseAtOnce() {
        val store = SlowStore(SetupMemory(setupDone = true, allowed = setOf(Need.DND), notified = setOf(Need.DND)))
        val g = graph(store)
        (g.access as FakeAccessReader).on = Need.entries.toSet() - Need.DND
        val vm = SetupViewModel(g, SavedStateHandle())
        vm.start(WalkMode.FIX, memory = store.state.value)
        vm.keepOff()
        vm.viewModelScope.cancel()
        store.gate.complete(Unit)
        assertEquals(emptySet<Need>(), store.state.value.allowed)
    }

    // ---- the deferred minors ----

    // Closing a review can't open the fix itself: a newly broken permission is left for the next Home, not marked reported.
    @Test fun closingAReviewLeavesANewlyBrokenPermissionForHome() {
        val access = FakeAccessReader(on = Need.entries.toSet() - Need.CALENDAR - Need.POST, asksPost = false)
        val graph = FakeAppGraph(setup = SetupMemory(setupDone = true, setupOffered = true, allowed = setOf(Need.CALENDAR)), access = access)
        val vm = SetupViewModel(graph, SavedStateHandle())
        vm.start(WalkMode.REVIEW, at = SetupStep.DONE)
        vm.next()
        assertEquals(null, vm.walk.value)
        assertEquals(emptySet<Need>(), graph.setupStore.state.value.notified)
        assertEquals(HomeOutcome.OPEN_FIX, runBlocking { graph.setupChecker.onHome() })
    }

    /** Memory that hasn't loaded yet: nothing is read until [gate] opens. */
    private class LateStore(initial: SetupMemory) : DataStore<SetupMemory> {
        val state = MutableStateFlow(initial)
        val gate = CompletableDeferred<Unit>()
        override val data = flow { gate.await(); emitAll(state) }
        override suspend fun updateData(transform: suspend (t: SetupMemory) -> SetupMemory): SetupMemory =
            transform(state.value).also { state.value = it }
    }

    @Test fun theSetupRowWaitsForTheMemoryBeforeChoosing() {
        val store = LateStore(SetupMemory(setupDone = true, setupOffered = true))
        val fake = FakeAppGraph()
        val vm = SetupViewModel(object : AppGraph by fake { override val setup = SetupStore(store) }, SavedStateHandle())
        vm.review()
        store.gate.complete(Unit)
        assertEquals(WalkMode.REVIEW, vm.walk.value?.mode)
    }

    // The Setup row once set up: the fix when a permission that was allowed is off, and Done goes back to About.
    @Test fun theSetupRowOpensTheFixWhenSomethingNeedsOne() {
        val all = Need.entries.toSet()
        val graph = FakeAppGraph(setup = SetupMemory(setupDone = true, setupOffered = true, allowed = all), access = FakeAccessReader(on = all - Need.DND))
        val vm = SetupViewModel(graph, SavedStateHandle())
        vm.review()
        assertEquals(WalkMode.FIX, vm.walk.value?.mode); assertEquals(listOf(Need.DND), vm.walk.value?.fix)
        vm.done()
        assertNull(vm.walk.value); assertFalse(vm.closeSettings.value)
    }

    @Test fun theSetupRowOpensTheLastPageWhenAllIsWell() {
        val vm = SetupViewModel(FakeAppGraph(setup = SetupMemory(setupDone = true, setupOffered = true)), SavedStateHandle())
        vm.review()
        assertEquals(WalkMode.REVIEW, vm.walk.value?.mode); assertEquals(SetupStep.DONE, vm.walk.value?.step)
    }

    /** The view model's saved state as Android hands it back after ending the app. */
    private fun restored(handle: SavedStateHandle) = SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) })

    // Often while the user is in Android's settings: the step, the popup and the open screen come back.
    @Test fun theWalkthroughComesBackAfterAndroidEndsTheApp() {
        val access = FakeAccessReader(on = Need.entries.toSet() - Need.HOME)
        val graph = FakeAppGraph(setup = SetupMemory(), access = access)
        val handle = SavedStateHandle()
        val before = SetupViewModel(graph, handle)
        before.open(fixRequested = false)
        before.next(); before.opened() // the activity opened Android's dialog
        assertEquals(Need.HOME, before.walk.value?.asking)

        val after = SetupViewModel(graph, restored(handle))
        after.open(fixRequested = false)
        assertTrue(after.decided.value)
        assertEquals(before.walk.value, after.walk.value)
        assertNull("opened again on return", after.walk.value?.opening)
        access.on = Need.entries.toSet()
        after.returned()
        assertEquals(SetupStep.LOOK, after.walk.value?.step)
    }

    @Test fun aWalkthroughFromTheSetupRowStillReturnsToTheListAfterAndroidEndsTheApp() {
        val graph = FakeAppGraph(setup = SetupMemory(), access = FakeAccessReader(asksPost = false))
        val handle = SavedStateHandle()
        val before = SetupViewModel(graph, handle)
        before.open(fixRequested = false)
        before.leave(); before.review()

        val after = SetupViewModel(graph, restored(handle))
        after.open(fixRequested = false)
        while (after.walk.value != null) after.next()
        assertFalse(after.closeSettings.value)
        assertTrue(graph.setupStore.state.value.setupDone)
    }

    @Test fun backToTheListStaysTheListAfterAndroidEndsTheApp() {
        val graph = FakeAppGraph(setup = SetupMemory())
        val handle = SavedStateHandle()
        val before = SetupViewModel(graph, handle)
        before.open(fixRequested = false)
        before.leave()

        val after = SetupViewModel(graph, restored(handle))
        after.open(fixRequested = false)
        assertTrue(after.decided.value)
        assertNull(after.walk.value)
    }
}
