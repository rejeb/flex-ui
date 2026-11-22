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

package io.github.rejeb.flexui.apps

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Process
import android.os.UserManager
import android.provider.MediaStore
import androidx.core.net.toUri
import io.github.rejeb.flexui.core.apps.BottomRowApp
import io.github.rejeb.flexui.core.settings.AppKey

/** The phone's default apps the bottom row holds; one the phone doesn't have is left out. */
fun interface DefaultApps {
    fun find(): Map<BottomRowApp, AppKey>
}

/**
 * Asks Android which app handles each of [INTENTS], then takes that app's launcher entry (dialers often handle
 * "dial" in another activity than the one with the icon). Any maker's apps: nothing here names a package.
 */
class AndroidDefaultApps(context: Context) : DefaultApps {
    private val app = context.applicationContext
    private val pm = app.packageManager
    private val launcherApps = app.getSystemService(LauncherApps::class.java)
    private val users = app.getSystemService(UserManager::class.java)

    override fun find(): Map<BottomRowApp, AppKey> {
        val me = Process.myUserHandle()
        val serial = users.getSerialNumberForUser(me).toInt()
        return INTENTS.mapNotNull { (app, intent) ->
            handler(intent)?.let { pkg -> launcherApps.getActivityList(pkg, me).firstOrNull()?.let { app to AppKey.of(pkg, it.componentName.className, serial) } }
        }.toMap()
    }

    /** The default app; when none is chosen (Android would ask), the first app that has an icon. */
    private fun handler(intent: Intent): String? {
        // A launcher entry marked as the contacts app doesn't say it is a "default" one: match it without.
        val flags = if (intent.action == Intent.ACTION_MAIN) 0 else PackageManager.MATCH_DEFAULT_ONLY
        val chosen = pm.resolveActivity(intent, flags)?.activityInfo?.packageName
        if (chosen != null && chosen != ANDROID_CHOOSER) return chosen
        return pm.queryIntentActivities(intent, flags)
            .map { it.activityInfo.packageName }
            .firstOrNull { launcherApps.getActivityList(it, Process.myUserHandle()).isNotEmpty() }
    }

    companion object {
        /** Android's "choose an app" screen answers for intents without a default. */
        private const val ANDROID_CHOOSER = "android"

        val INTENTS: Map<BottomRowApp, Intent> = mapOf(
            BottomRowApp.PHONE to Intent(Intent.ACTION_DIAL),
            BottomRowApp.MESSAGES to Intent(Intent.ACTION_SENDTO, "smsto:".toUri()),
            BottomRowApp.BROWSER to Intent(Intent.ACTION_VIEW, "https://".toUri()),
            BottomRowApp.CONTACTS to Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CONTACTS),
            BottomRowApp.MAIL to Intent(Intent.ACTION_SENDTO, "mailto:".toUri()),
            BottomRowApp.CAMERA to Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        )
    }
}
