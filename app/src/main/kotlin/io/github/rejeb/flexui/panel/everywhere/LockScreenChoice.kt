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

package io.github.rejeb.flexui.panel.everywhere

import android.content.Context
import android.provider.Settings
import io.github.rejeb.flexui.core.notify.LockNotifications

/**
 * The phone's lock screen choice for notifications (Settings → Notifications → on the lock screen). Not every
 * phone lets apps read it: unknown means the careful choice, sensitive content hidden.
 */
internal fun lockScreenChoice(context: Context): LockNotifications {
    val r = context.contentResolver
    fun read(key: String): Int? = try { Settings.Secure.getInt(r, key) } catch (_: Settings.SettingNotFoundException) { null } catch (_: SecurityException) { null }
    if (read("lock_screen_show_notifications") == 0) return LockNotifications.NONE
    return if (read("lock_screen_allow_private_notifications") == 1) LockNotifications.ALL else LockNotifications.CONTENT_HIDDEN
}
