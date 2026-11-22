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

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.rejeb.flexui.AppGraph
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupCheck
import io.github.rejeb.flexui.core.setup.SetupMemory
import io.github.rejeb.flexui.core.setup.SetupStep
import io.github.rejeb.flexui.core.setup.SetupWalk
import io.github.rejeb.flexui.core.setup.SetupWalkCodec
import io.github.rejeb.flexui.core.setup.Trigger
import io.github.rejeb.flexui.core.setup.WalkMode
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The walkthrough over Flex UI's settings: which step, which popup, and what is on. Kept in a view model, so a
 * rotation keeps the step, the open popup and the "Not now" answers, and in [saved], so they also come back after
 * Android ends Flex UI in the background (often while the user is in Android's settings).
 */
class SetupViewModel(private val graph: AppGraph, private val saved: SavedStateHandle) : ViewModel() {
    private val _walk = MutableStateFlow(SetupWalkCodec.decode(saved[WALK]))
    /** The walkthrough showing, or null for the settings list. */
    val walk: StateFlow<SetupWalk?> = _walk.asStateFlow()

    private var current: SetupWalk?
        get() = _walk.value
        set(w) {
            _walk.value = w
            saved[WALK] = w?.let(SetupWalkCodec::encode)
        }

    private val _on = MutableStateFlow(graph.access.on())
    val on: StateFlow<Set<Need>> = _on.asStateFlow()

    /** The setup memory; null until first read. */
    val memory: StateFlow<SetupMemory?> = graph.setup.memory.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val settings: StateFlow<FlexSettings> = graph.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, FlexSettings())

    val asksPost: Boolean get() = graph.access.asksPost

    /** Allow on Flex UI's notifications shows Android's dialog (else their settings open). */
    val postDialog: Boolean get() = graph.access.postDialog

    // Restored: the choice between the walkthrough and the list was made before Android ended the app.
    private var opened = saved.get<Boolean>(OPENED) == true

    private val _decided = MutableStateFlow(opened)
    /** Whether [open] has decided between the walkthrough and the list, so the list never flashes first. */
    val decided: StateFlow<Boolean> = _decided.asStateFlow()

    private val _closeSettings = MutableStateFlow(false)
    /** True once a first setup or a fix opened with settings is closed: the activity finishes. */
    val closeSettings: StateFlow<Boolean> = _closeSettings.asStateFlow()

    /** Opened from the Setup row: closing it goes back to the settings list. */
    private var fromRow: Boolean
        get() = saved.get<Boolean>(FROM_ROW) == true
        set(v) {
            saved[FROM_ROW] = v
        }

    /** Once per view model: the fix when the notification asked for it, else the first setup while it isn't done. */
    fun open(fixRequested: Boolean) {
        if (opened) return
        opened = true
        viewModelScope.launch {
            val mem = graph.setup.memory.first()
            when {
                fixRequested -> start(WalkMode.FIX, memory = mem)
                !mem.setupDone -> start(WalkMode.SETUP, memory = mem)
            }
            saved[OPENED] = true
            _decided.value = true
        }
    }

    /** The notification tapped while settings are open. */
    fun openFix() {
        opened = true
        fromRow = false
        viewModelScope.launch {
            start(WalkMode.FIX, memory = graph.setup.memory.first())
            saved[OPENED] = true
            _decided.value = true
        }
    }

    /**
     * The Setup row: the first setup while it isn't done, else the fix when something needs one, else the last page
     * ([SetupWalk.fromRow]). Waits for the memory if it isn't read yet.
     */
    fun review() {
        fromRow = true
        viewModelScope.launch {
            val mem = graph.setup.memory.first()
            refresh()
            val now = _on.value
            current = SetupWalk.fromRow(mem.setupDone, Need.HOME in now, now, mem.allowed)
        }
    }

    /** Starts the walkthrough in [mode]; [at] starts on that step (tests). */
    internal fun start(mode: WalkMode, at: SetupStep? = null, memory: SetupMemory? = this.memory.value) {
        refresh()
        val now = _on.value
        val w = SetupWalk.start(mode, Need.HOME in now, now, memory?.allowed.orEmpty())
        current = if (at == null) w else w.copy(index = w.steps.indexOf(at).coerceAtLeast(0))
    }

    /** Reads the permissions again (every return to settings). */
    fun refresh() {
        _on.value = graph.access.on()
    }

    fun next() = move { it.next(settings.value, _on.value, asksPost) }

    fun back() = move { it.back() }

    /** Allow or Try again on the popup: the activity opens its need's Android screen or dialog. */
    fun allow() = move { it.allow() }

    /** The activity opened the walk's `opening`. */
    fun opened() = move { it.opened() }

    /** Android would only open App info (refused for good): the popup explains first. */
    fun loud() = move { it.loud() }

    /** Back from Android's screen or dialog ([dialog]: the answer of a runtime permission's dialog). */
    fun returned(dialog: Boolean = false) {
        refresh()
        move { it.returned(_on.value, dialog) }
    }

    /** Allow found nothing to open on this phone: the popup says so. */
    fun unopened() = move { it.unopened() }

    fun notNow() = move { it.notNow(_on.value) }

    /** The fix's "Keep it off": Flex UI forgets the permission was allowed. */
    fun keepOff() {
        val need = current?.popup ?: return
        // Done may close settings at once: the save must land after the view model is cleared.
        viewModelScope.launch { withContext(NonCancellable) { graph.setup.update { SetupCheck.keepOff(it, need) } } }
        move { it.keepOff(_on.value) }
    }

    fun dismiss() = move { it.dismiss() }

    fun askOne(need: Need) = move { it.askOne(need) }

    /** The fix's Done. */
    fun done() {
        current?.let { finish(it.mode) }
    }

    /** Back on a step: the settings list. */
    fun leave() {
        current = null
    }

    private fun move(change: (SetupWalk) -> SetupWalk) {
        val w = current ?: return
        val next = change(w)
        current = next
        if (next.finished) finish(next.mode)
    }

    private fun finish(mode: WalkMode) {
        // Settings may close right after: the saves must land after the view model is cleared.
        viewModelScope.launch {
            withContext(NonCancellable) {
                if (mode == WalkMode.SETUP) graph.setup.update { it.copy(setupDone = true) }
                // What the user allowed meanwhile is remembered, and a notification left from before is cleared. Not
                // the Home trigger: settings can't open the fix, so a newly broken one is left for the next Home.
                graph.setupChecker.run(Trigger.SETTINGS)
            }
        }
        current = null
        if (mode != WalkMode.REVIEW && !fromRow) _closeSettings.value = true
    }

    companion object {
        private const val WALK = "walk"
        private const val OPENED = "opened"
        private const val FROM_ROW = "fromRow"

        fun factory(graph: AppGraph): ViewModelProvider.Factory = viewModelFactory { initializer { SetupViewModel(graph, createSavedStateHandle()) } }
    }
}
