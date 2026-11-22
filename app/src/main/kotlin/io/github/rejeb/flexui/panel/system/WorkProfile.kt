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

import android.content.Context
import android.os.Process
import android.os.UserHandle
import android.os.UserManager

/**
 * The work profile, paused or not. Android lets the foreground default launcher pause it, so over another app it
 * may refuse: [set] then says false.
 */
interface WorkProfile {
    val present: Boolean
    /** On: work apps run (the profile isn't paused). */
    fun on(): Boolean
    fun set(on: Boolean): Boolean
}

class SystemWorkProfile(context: Context) : WorkProfile {
    private val users = context.applicationContext.getSystemService(UserManager::class.java)
    private val profile: UserHandle? get() = users?.userProfiles?.firstOrNull { it != Process.myUserHandle() }

    override val present: Boolean get() = profile != null
    override fun on(): Boolean = profile?.let { users?.isQuietModeEnabled(it) == false } == true
    override fun set(on: Boolean): Boolean {
        val p = profile ?: return false
        return try {
            // False back means Android asks for the work challenge first: it shows it, nothing more to do.
            users?.requestQuietModeEnabled(!on, p)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
