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

package io.github.rejeb.flexui.info

import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.info.InfoValue
import io.github.rejeb.flexui.core.settings.FlexSettings
import kotlinx.coroutines.flow.Flow

/** The phone's state for the line under the time. */
interface InfoSource {
    /**
     * The values of [items], in that order, leaving out those with nothing to show or no access; again whenever one
     * changes. Collecting listens to the phone, stopping lets go. [settings] gives the zone and countdown.
     */
    fun values(items: List<InfoItem>, settings: FlexSettings): Flow<List<InfoValue>>

    /** Whether [item] waits for an access the user hasn't given (calendar, notifications, usage, location). */
    fun missingAccess(item: InfoItem): Boolean
}
