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

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import io.github.rejeb.flexui.FlexApplication
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupMemory
import io.github.rejeb.flexui.core.setup.SetupStep
import io.github.rejeb.flexui.core.setup.WalkMode
import io.github.rejeb.flexui.fakes.FakeAccessReader
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.home.HomeViewModel
import io.github.rejeb.flexui.home.toWindowDp
import io.github.rejeb.flexui.theme.FlexTheme
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import org.robolectric.RuntimeEnvironment

val ALL = Need.entries.toSet()

data class SetupUnderTest(val graph: FakeAppGraph, val vm: SetupViewModel, val launched: MutableList<Need>, private val idle: () -> Unit) {
    /** Back from Android's screen with [on] now on (onResume). */
    fun back(on: Set<Need>) { idle(); graph.access.on = on; vm.returned(); idle() }

    /** Android's permission dialog answered with [on] now on: its result, then onResume. */
    fun answer(on: Set<Need>) { idle(); graph.access.on = on; vm.returned(dialog = true); vm.returned(); idle() }
}

/**
 * The walkthrough in [mode] on a fake graph with [settings], [on] the permissions on now, [setup] the memory; [at]
 * starts on that step. What Android would open is recorded in `launched` (nothing opens for [unopenable]; Android
 * would only open App info for [viaAppInfo]); [SetupUnderTest.back] and [SetupUnderTest.answer] play the return.
 * [postDialog]: Flex UI's notifications would be asked with Android's dialog.
 */
fun ComposeContentTestRule.setupScreen(
    mode: WalkMode,
    settings: FlexSettings = FlexSettings(),
    on: Set<Need> = ALL,
    asksPost: Boolean = true,
    setup: SetupMemory = SetupMemory(),
    at: SetupStep? = null,
    postDialog: Boolean = asksPost,
    unopenable: Set<Need> = emptySet(),
    viaAppInfo: Set<Need> = emptySet(),
): SetupUnderTest {
    val graph = FakeAppGraph(apps = 3, settings = settings, setup = setup, access = FakeAccessReader(on, asksPost, postDialog))
    (RuntimeEnvironment.getApplication() as FlexApplication).graph = graph
    val home = HomeViewModel(graph, RuntimeEnvironment.getApplication().resources.configuration.toWindowDp(), io = Dispatchers.Unconfined)
    val vm = SetupViewModel(graph, SavedStateHandle())
    vm.start(mode, at)
    val launched = mutableListOf<Need>()
    // The activity's own wiring, with a launcher that only records.
    val actions = vm.actions(launch = { need -> launched.add(need); need !in unopenable }, viaAppInfo = { it in viaAppInfo }, appInfo = {})
    setContent {
        val state by home.state.collectAsState()
        val walk by vm.walk.collectAsState()
        val now by vm.on.collectAsState()
        FlexTheme(state.tokens) {
            walk?.let { SetupScreen(it, state, now, vm.asksPost, vm.postDialog, actions, home::updateSettings) }
        }
    }
    return SetupUnderTest(graph, vm, launched) { waitForIdle() }
}
