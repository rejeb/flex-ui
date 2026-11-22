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

import io.github.rejeb.flexui.wallpaper.FlexWall
import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.core.app.NotificationManagerCompat
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.home.HomeRole
import io.github.rejeb.flexui.notify.NotificationAccess
import io.github.rejeb.flexui.panel.everywhere.PanelAccess
import io.github.rejeb.flexui.panel.system.CalendarSource
import io.github.rejeb.flexui.panel.system.DndControl
import io.github.rejeb.flexui.panel.system.SystemSettingsControl
import io.github.rejeb.flexui.wallpaper.FlexWallpaper

/** What Flex UI asks the user for that is on right now. Cheap reads, done on every check and every return. */
interface AccessReader {
    fun on(): Set<Need>
    /** Android 13+: Flex UI's notifications need the user. Before, Android grants them by itself. */
    val asksPost: Boolean
    /**
     * Allow on Flex UI's notifications shows Android's dialog: Android 13+, while the permission isn't granted. Granted
     * but switched off (or before 13), it opens Flex UI's notification settings instead.
     */
    val postDialog: Boolean
}

/**
 * Whether asking for Flex UI's notifications shows Android's dialog (see [AccessReader.postDialog]); true only on
 * Android 13+. The permission name is a constant string, read only once [sdk] is 33 or more.
 */
@SuppressLint("InlinedApi")
@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
internal fun postHasDialog(context: Context, sdk: Int = Build.VERSION.SDK_INT): Boolean =
    sdk >= Build.VERSION_CODES.TIRAMISU && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

class AndroidAccessReader(
    context: Context,
    private val calendar: CalendarSource,
    private val systemSettings: SystemSettingsControl,
    private val dnd: DndControl,
    private val panelAccess: PanelAccess,
    private val wallpaper: FlexWallpaper,
    private val sdk: Int = Build.VERSION.SDK_INT,
) : AccessReader {
    private val app = context.applicationContext

    override val asksPost: Boolean get() = sdk >= Build.VERSION_CODES.TIRAMISU

    override val postDialog: Boolean get() = postHasDialog(app, sdk)

    override fun on(): Set<Need> = buildSet {
        if (HomeRole(app).isDefault()) add(Need.HOME)
        if (wallpaper.isActive(FlexWall.BOARD)) add(Need.BOARD_WALLPAPER)
        if (wallpaper.isActive(FlexWall.INK)) add(Need.INK_WALLPAPER)
        if (calendar.granted()) add(Need.CALENDAR)
        if (NotificationAccess.granted(app)) add(Need.NOTIFICATIONS)
        if (systemSettings.canWrite()) add(Need.WRITE_SETTINGS)
        if (dnd.granted()) add(Need.DND)
        if (panelAccess.isOn()) add(Need.ANY_APP)
        if (canPost(app)) add(Need.POST)
    }
}

/** Flex UI may post: its notifications are allowed and the Setup channel isn't blocked (a missing channel isn't). */
internal fun canPost(context: Context): Boolean {
    if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
    val channel = context.getSystemService(NotificationManager::class.java)?.getNotificationChannel(SETUP_CHANNEL)
    return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
}
