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

package io.github.rejeb.flexui.fakes

import androidx.datastore.core.DataStore
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupMemory
import io.github.rejeb.flexui.setup.AccessReader
import io.github.rejeb.flexui.setup.SetupNotifier
import kotlinx.coroutines.flow.MutableStateFlow

/** The permissions as a test sets them: [on] (every one by default); [asksPost]: Android 13+. */
class FakeAccessReader(
    var on: Set<Need> = Need.entries.toSet(),
    override var asksPost: Boolean = true,
    override var postDialog: Boolean = asksPost,
) : AccessReader {
    override fun on(): Set<Need> = on
}

/** Counts the notifications posted and cleared. */
class FakeSetupNotifier : SetupNotifier {
    var posts = 0
    var clears = 0
    override fun post() { posts++ }
    override fun clear() { clears++ }
}

/** The setup memory in memory. */
class FakeSetupStore(initial: SetupMemory = SetupMemory()) : DataStore<SetupMemory> {
    val state = MutableStateFlow(initial)
    override val data = state
    override suspend fun updateData(transform: suspend (t: SetupMemory) -> SetupMemory): SetupMemory =
        transform(state.value).also { state.value = it }
}
