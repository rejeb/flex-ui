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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AutoSyncTest {
    private val sync = SystemAutoSync()

    @Test fun setSwitchesMasterSync() {
        sync.set(true); assertTrue(ContentResolver.getMasterSyncAutomatically())
        sync.set(false); assertFalse(ContentResolver.getMasterSyncAutomatically())
    }
    // No sync service to watch (Robolectric here): the panel still opens; the tile is read again on resume.
    @Test fun watchWithoutASyncServiceDoesNothing() = sync.watch { }.close()
    @Test fun onReadsIt() {
        ContentResolver.setMasterSyncAutomatically(true); assertTrue(sync.on())
        ContentResolver.setMasterSyncAutomatically(false); assertFalse(sync.on())
    }
}
