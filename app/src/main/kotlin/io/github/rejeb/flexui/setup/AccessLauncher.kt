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
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.net.toUri
import io.github.rejeb.flexui.AppGraph
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.home.HomeRole
import io.github.rejeb.flexui.notify.NotificationAccess
import io.github.rejeb.flexui.panel.system.startFirst

/**
 * Opens Android's screen or dialog for a [Need] ([open]: false when this phone has nothing to open for it).
 * [viaAppInfo]: a runtime permission refused for good, whose [open] shows Flex UI's App info instead of a dialog.
 */
internal class AccessLauncher(val viaAppInfo: (Need) -> Boolean, val open: (Need) -> Boolean)

/**
 * The launcher for the walkthrough and the settings' cards. [onResult] runs when a dialog answers: `dialog` is true
 * for a runtime permission's dialog (its "Don't allow" is the user's answer), false for the home-app role (Flex UI
 * can't do without it). Screens come back through onResume.
 *
 * A runtime permission refused for good (Android stops showing its dialog) opens Flex UI's App info instead, where
 * the user can still turn it on. A refused home-app dialog opens Android's home-app screen the next time: some phones
 * refuse it without showing anything after "Don't ask again".
 */
@Composable
internal fun rememberAccessLauncher(graph: AppGraph, onResult: (dialog: Boolean) -> Unit): AccessLauncher {
    val context = LocalContext.current
    val activity = remember(context) { context.activity() }
    val result by rememberUpdatedState(onResult)
    val role = remember(context) { HomeRole(context) }
    var homeRefused by rememberSaveable { mutableStateOf(false) }
    var blocked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var asked by rememberSaveable { mutableStateOf<String?>(null) }

    val home = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (!role.isDefault()) homeRefused = true
        result(false)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val perm = asked
        asked = null
        // Refused while Android shows no rationale: it won't show its dialog again.
        if (!granted && perm != null && activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)) {
            blocked = blocked + perm
        }
        result(true)
    }
    val ask = { perm: String ->
        if (perm in blocked) {
            openAppInfo(context)
        } else {
            asked = perm
            permission.launch(perm)
            true
        }
    }
    return remember(graph, context) {
        val refused = { perm: String -> perm in blocked }
        AccessLauncher(
            viaAppInfo = { need ->
                when (need) {
                    Need.CALENDAR -> refused(Manifest.permission.READ_CALENDAR)
                    Need.POST -> postHasDialog(context) && refused(Manifest.permission.POST_NOTIFICATIONS)
                    else -> false
                }
            },
        ) { need ->
            when (need) {
                Need.HOME -> {
                    val intent = if (homeRefused) role.settingsIntent() else role.requestIntent()
                    try {
                        home.launch(intent)
                        true
                    } catch (_: android.content.ActivityNotFoundException) {
                        context.startFirst(listOf(role.settingsIntent()))
                    }
                }
                Need.CALENDAR -> ask(Manifest.permission.READ_CALENDAR)
                Need.POST ->
                    // Android 13+ asks with a dialog, unless the notifications are allowed and switched off (or the
                    // Setup channel is): no dialog would show then. Before 13, notifications are on unless blocked.
                    if (postHasDialog(context)) {
                        ask(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openNotificationSettings(context)
                    }
                Need.NOTIFICATIONS -> NotificationAccess.open(context)
                Need.WRITE_SETTINGS -> context.startFirst(listOf(graph.systemSettings.requestIntent()))
                Need.DND -> context.startFirst(listOf(graph.dnd.requestIntent()))
                Need.ANY_APP -> graph.panelAccess.open()
                Need.BOARD_WALLPAPER -> graph.wallpaper.offer(FlexWall.BOARD)
                Need.INK_WALLPAPER -> graph.wallpaper.offer(FlexWall.INK)
            }
        }
    }
}

/** Flex UI's App info, where a permission refused for good (or a restricted setting) is turned on. */
internal fun openAppInfo(context: Context): Boolean =
    context.startFirst(listOf(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())))

/** Flex UI's notification settings: its notifications, and the Setup channel. */
private fun openNotificationSettings(context: Context): Boolean {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    return context.startFirst(listOf(intent, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())))
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
