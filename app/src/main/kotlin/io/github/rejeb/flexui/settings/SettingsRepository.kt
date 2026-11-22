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

package io.github.rejeb.flexui.settings

import androidx.datastore.core.DataStore
import io.github.rejeb.flexui.core.settings.FlexSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import java.io.IOException

class SettingsRepository(private val store: DataStore<FlexSettings>) {
    /** The saved settings. A file Android can't read gives the defaults, so the home screen always shows. */
    val settings: Flow<FlexSettings> = store.data.catch { e ->
        if (e is IOException) emit(FlexSettings()) else throw e
    }

    suspend fun update(transform: (FlexSettings) -> FlexSettings) {
        store.updateData { transform(it) }
    }
}
