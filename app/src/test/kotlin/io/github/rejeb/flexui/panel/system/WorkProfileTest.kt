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

import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class WorkProfileTest {
    private val users get() = app.getSystemService(UserManager::class.java)
    private fun addWork(): UserHandle {
        shadowOf(users).addProfile(Process.myUserHandle().hashCode(), WORK, "Work", FLAG_MANAGED_PROFILE)
        return UserHandle.getUserHandleForUid(WORK * 100_000)
    }

    @Test fun absentWithOneProfile() = assertFalse(SystemWorkProfile(app).present)
    @Test fun presentWithAWorkProfile() { addWork(); assertTrue(SystemWorkProfile(app).present) }
    @Test fun onIsNotQuiet() {
        val work = addWork(); assertTrue(SystemWorkProfile(app).on())
        users.requestQuietModeEnabled(true, work); assertFalse(SystemWorkProfile(app).on())
    }
    @Test fun setRequestsQuietMode() {
        val work = addWork(); val p = SystemWorkProfile(app)
        assertTrue(p.set(false)); assertTrue(users.isQuietModeEnabled(work))
        assertTrue(p.set(true)); assertFalse(users.isQuietModeEnabled(work))
    }
    // Over another app Flex UI isn't the foreground launcher: Android may refuse.
    @Test fun refusedReturnsFalse() { addWork(); shadowOf(users).enforcePermissionChecks(true); assertFalse(SystemWorkProfile(app).set(false)) }

    private companion object {
        const val WORK = 10
        const val FLAG_MANAGED_PROFILE = 0x20
    }
}
