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

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.role.RoleManager
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.fakes.FakeFlexWallpaper
import io.github.rejeb.flexui.fakes.FakePanelAccess
import io.github.rejeb.flexui.notify.setNotificationAccess
import io.github.rejeb.flexui.panel.system.ProviderCalendarSource
import io.github.rejeb.flexui.panel.system.SystemDndControl
import io.github.rejeb.flexui.panel.system.SystemSettings
import io.github.rejeb.flexui.panel.system.setCanWrite
import io.github.rejeb.flexui.panel.system.setDndAccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class AccessReaderTest {
    private val app = RuntimeEnvironment.getApplication()
    private val nm = app.getSystemService(NotificationManager::class.java)
    private val panel = FakePanelAccess()
    private val wallpaper = FakeFlexWallpaper()
    private fun reader() = AndroidAccessReader(app, ProviderCalendarSource(app), SystemSettings(app), SystemDndControl(app), panel, wallpaper)

    @Test fun readsEachAccess() {
        shadowOf(app.getSystemService(RoleManager::class.java)).addHeldRole(RoleManager.ROLE_HOME)
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR)
        setNotificationAccess(true); setCanWrite(true); setDndAccess(true)
        panel.on = true; wallpaper.active = true
        // One wallpaper at a time: Big Board's grid here, so Ink's paper is off (its own test is in plan 3, Task 3).
        assertEquals(Need.entries.toSet() - Need.INK_WALLPAPER, reader().on())
    }

    @Test fun paperOnWhenItIsTheWallpaper() {
        wallpaper.current = io.github.rejeb.flexui.wallpaper.FlexWall.INK
        val on = reader().on(); assertTrue(Need.INK_WALLPAPER in on); assertFalse(Need.BOARD_WALLPAPER in on)
    }

    @Test fun nothingGrantedButNotificationsMeansOnlyThose() {
        shadowOf(app).denyPermissions(Manifest.permission.READ_CALENDAR)
        setNotificationAccess(false); setCanWrite(false); setDndAccess(false)
        assertEquals(setOf(Need.POST), reader().on())
    }

    @Test fun notificationsBlockedMeansNoPost() {
        shadowOf(nm).setNotificationsEnabled(false)
        assertFalse(Need.POST in reader().on())
    }

    @Test fun blockedSetupChannelMeansNoNotifications() {
        nm.createNotificationChannel(NotificationChannel(SETUP_CHANNEL, "Setup", NotificationManager.IMPORTANCE_NONE))
        assertFalse(Need.POST in reader().on())
    }

    @Test fun aLowSetupChannelStillPosts() {
        nm.createNotificationChannel(NotificationChannel(SETUP_CHANNEL, "Setup", NotificationManager.IMPORTANCE_LOW))
        assertTrue(Need.POST in reader().on())
    }

    @Test fun asksPostFromAndroid13() = assertTrue(reader().asksPost)

    @Config(sdk = [32]) @Test fun asksPostOnlyFromAndroid13() = assertFalse(reader().asksPost)

    // Android 13+ shows its dialog only while the permission isn't granted; switched-off notifications get no dialog.
    @Test fun postHasADialogOnlyWhileNotGranted() {
        assertTrue(reader().postDialog)
        shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(reader().postDialog)
    }

    @Config(sdk = [32]) @Test fun postHasNoDialogBeforeAndroid13() = assertFalse(reader().postDialog)
}
