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

package io.github.rejeb.flexui.core.settings

/**
 * One launchable app activity in one user profile, written `package/activity#userId`.
 * [userId] is the profile's user serial number (`UserManager.getSerialNumberForUser`): public, stable across
 * reboots and never reused, unlike Android's user id. It keeps the personal and work-profile copies apart.
 */
@JvmInline
value class AppKey(val value: String) {
    val packageName: String get() = value.substringBefore('/')
    val className: String get() = value.substringAfter('/').substringBeforeLast('#')
    val userId: Int get() = value.substringAfterLast('#').toInt()

    override fun toString(): String = value

    companion object {
        private val FORMAT = Regex("""^([^/#\s]+)/([^/#\s]+)#(\d{1,9})$""")

        fun of(pkg: String, cls: String, userId: Int): AppKey = AppKey("$pkg/$cls#$userId")

        /** Null unless [s] is exactly `package/activity#userId`. */
        fun parse(s: String): AppKey? = if (FORMAT.matches(s)) AppKey(s) else null
    }
}
