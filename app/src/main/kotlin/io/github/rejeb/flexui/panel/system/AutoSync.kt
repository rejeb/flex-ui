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

package io.github.rejeb.flexui.panel.system

import android.content.ContentResolver

/** Android's account auto-sync: any app may switch it (READ_SYNC_SETTINGS and WRITE_SYNC_SETTINGS are install-time). */
interface AutoSyncControl {
    fun on(): Boolean
    fun set(on: Boolean)
    /** Calls [onChange] (on any thread) when it's switched elsewhere, until closed. */
    fun watch(onChange: () -> Unit): AutoCloseable
}

class SystemAutoSync : AutoSyncControl {
    override fun on(): Boolean = ContentResolver.getMasterSyncAutomatically()
    override fun set(on: Boolean) = ContentResolver.setMasterSyncAutomatically(on)
    /** Without a sync service to listen to (none on Robolectric), nothing: the tile is read again on resume. */
    override fun watch(onChange: () -> Unit): AutoCloseable {
        val handle = try {
            ContentResolver.addStatusChangeListener(ContentResolver.SYNC_OBSERVER_TYPE_SETTINGS) { onChange() }
        } catch (_: RuntimeException) {
            return AutoCloseable { }
        }
        return AutoCloseable { ContentResolver.removeStatusChangeListener(handle) }
    }
}
