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

package io.github.rejeb.flexui.setup

import android.app.Notification
import android.app.NotificationManager
import io.github.rejeb.flexui.settings.SettingsActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SetupNotifierTest {
    private val app = RuntimeEnvironment.getApplication()
    private val nm = app.getSystemService(NotificationManager::class.java)

    @Test fun postsTheFixedCopyOnALowChannelAndOpensTheFix() {
        AndroidSetupNotifier(app).post()
        val sent = shadowOf(nm).allNotifications.single()
        assertEquals("Flex UI needs a fix", sent.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Some permissions are missing. Tap to fix them.", sent.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(NotificationManager.IMPORTANCE_LOW, nm.getNotificationChannel(SETUP_CHANNEL).importance)
        assertEquals("Setup", nm.getNotificationChannel(SETUP_CHANNEL).name)
        assertTrue(sent.flags and Notification.FLAG_AUTO_CANCEL != 0)
        val opens = shadowOf(sent.contentIntent).savedIntent
        assertTrue(SetupIntents.isFix(opens)); assertEquals(SettingsActivity::class.java.name, opens.component?.className)
    }

    @Test fun postingAgainReplacesIt() {
        AndroidSetupNotifier(app).post(); AndroidSetupNotifier(app).post()
        assertEquals(1, shadowOf(nm).allNotifications.size)
    }

    @Test fun clearRemovesIt() {
        AndroidSetupNotifier(app).post(); AndroidSetupNotifier(app).clear()
        assertEquals(0, shadowOf(nm).allNotifications.size)
    }

    @Test fun onlyTheFixIntentIsAFix() {
        assertTrue(SetupIntents.isFix(SetupIntents.fix(app)))
        assertFalse(SetupIntents.isFix(null)); assertFalse(SetupIntents.isFix(android.content.Intent(app, SettingsActivity::class.java)))
    }
}
