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

import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.info.InfoValue
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.info.InfoSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart

/** Every item's value as a test sets it in [all]; [values] keeps the asked items, in the asked order. */
class FakeInfoSource(initial: List<InfoValue> = emptyList(), var missing: Set<InfoItem> = emptySet()) : InfoSource {
    val all = MutableStateFlow(initial)
    /** How many collections are running now (the home screen collects only while it shows). */
    var collecting = 0
    /** How many times a collection started. */
    var starts = 0

    override fun values(items: List<InfoItem>, settings: FlexSettings): Flow<List<InfoValue>> =
        all.map { vs -> items.mapNotNull { i -> vs.firstOrNull { it.item == i }?.takeIf { i !in missing } } }
            .onStart { collecting++; starts++ }.onCompletion { collecting-- }

    override fun missingAccess(item: InfoItem): Boolean = item in missing
}
