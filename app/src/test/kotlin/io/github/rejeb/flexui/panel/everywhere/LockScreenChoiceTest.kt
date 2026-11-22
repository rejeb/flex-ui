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

import android.provider.Settings
import io.github.rejeb.flexui.core.notify.LockNotifications
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** The phone's own lock screen choice for notifications, read for Flex UI's panel over the lock screen. */
@RunWith(RobolectricTestRunner::class)
class LockScreenChoiceTest {
    private val app = RuntimeEnvironment.getApplication()
    private fun put(key: String, v: Int) = Settings.Secure.putInt(app.contentResolver, key, v)

    // Unknown (setting missing or unreadable): the careful choice.
    @Test fun unknownHidesContent() = assertEquals(LockNotifications.CONTENT_HIDDEN, lockScreenChoice(app))

    @Test fun phoneShowsAll() {
        put("lock_screen_show_notifications", 1); put("lock_screen_allow_private_notifications", 1)
        assertEquals(LockNotifications.ALL, lockScreenChoice(app))
    }

    @Test fun phoneHidesSensitive() {
        put("lock_screen_show_notifications", 1); put("lock_screen_allow_private_notifications", 0)
        assertEquals(LockNotifications.CONTENT_HIDDEN, lockScreenChoice(app))
    }

    @Test fun phoneShowsNone() {
        put("lock_screen_show_notifications", 0); put("lock_screen_allow_private_notifications", 1)
        assertEquals(LockNotifications.NONE, lockScreenChoice(app))
    }
}
