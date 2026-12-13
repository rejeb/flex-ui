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

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.settings.SettingsActivity

/** Flex UI's "Setup" channel: low, so no sound and no pop-up, but in the shade and the status bar. */
internal const val SETUP_CHANNEL = "setup"
private const val NOTICE_ID = 1

/** "Flex UI needs a fix": one notification, replaced each time, never a list of what broke. */
interface SetupNotifier {
    fun post()
    fun clear()
}

class AndroidSetupNotifier(context: Context) : SetupNotifier {
    private val app = context.applicationContext
    private val nm = app.getSystemService(NotificationManager::class.java)

    override fun post() {
        nm.createNotificationChannel(NotificationChannel(SETUP_CHANNEL, app.getString(R.string.setup_channel), NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(app, 0, SetupIntents.fix(app), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notice = NotificationCompat.Builder(app, SETUP_CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(app.getString(R.string.setup_notice_title))
            .setContentText(app.getString(R.string.setup_notice_text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        // Only called when Flex UI may post; Android drops it anyway if that changed meanwhile.
        try {
            nm.notify(NOTICE_ID, notice)
        } catch (_: SecurityException) {
        }
    }

    override fun clear() = nm.cancel(NOTICE_ID)
}

/** The notification's intent: Flex UI's settings, opening the fix. And Home's, opening the first walkthrough. */
object SetupIntents {
    const val EXTRA = "setup"
    const val FIX = "fix"

    fun fix(context: Context): Intent = Intent(context, SettingsActivity::class.java)
        .putExtra(EXTRA, FIX)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

    /**
     * The first walkthrough, opened as the app icon opens it: a walkthrough already open comes back. Flex UI made the
     * home app on its first step, Android shows Home, and Home must return to that walkthrough, not start a second.
     */
    fun setup(context: Context): Intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setClass(context, SettingsActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)

    fun isFix(intent: Intent?): Boolean = intent?.getStringExtra(EXTRA) == FIX
}
