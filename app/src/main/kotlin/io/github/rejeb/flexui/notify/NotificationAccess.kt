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

package io.github.rejeb.flexui.notify

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import io.github.rejeb.flexui.R
import java.util.Locale

/** Flex UI's notification access: whether Android granted it, and the screens to grant it or keep it running. */
object NotificationAccess {
    fun component(context: Context) = ComponentName(context, FlexNotificationListener::class.java)

    fun granted(context: Context): Boolean =
        context.getSystemService(android.app.NotificationManager::class.java)?.isNotificationListenerAccessGranted(component(context)) == true

    /** Flex UI's own switch on Android 11+, Android's list of notification apps before. */
    fun settingsIntent(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component(context).flattenToString())
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }

    /** Opens [settingsIntent]; phones without Flex UI's own switch screen get the list. */
    fun open(context: Context) = start(context, settingsIntent(context), Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    /** Android's battery optimisation list, where Flex UI can be let run; Settings when a phone hides it. */
    fun openBatterySettings(context: Context) =
        start(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), Intent(Settings.ACTION_SETTINGS))

    /**
     * One line of help for makers whose battery savers are known to stop listeners. Only the help text depends on
     * the maker; what Flex UI does never does.
     */
    @StringRes
    fun batteryHint(maker: String = Build.MANUFACTURER): Int? = when (maker.lowercase(Locale.ROOT)) {
        "xiaomi", "redmi", "poco" -> R.string.battery_hint_xiaomi
        "oppo", "realme", "oneplus" -> R.string.battery_hint_oppo
        "vivo", "iqoo" -> R.string.battery_hint_vivo
        "huawei", "honor" -> R.string.battery_hint_huawei
        "samsung" -> R.string.battery_hint_samsung
        else -> null
    }

    /** False when neither opens. */
    private fun start(context: Context, intent: Intent, fallback: Intent): Boolean {
        val newTask = { i: Intent -> i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return try {
            context.startActivity(newTask(intent))
            true
        } catch (e: ActivityNotFoundException) {
            try {
                context.startActivity(newTask(fallback))
                true
            } catch (e: ActivityNotFoundException) {
                // No settings app at all; nothing to open.
                false
            }
        }
    }
}
