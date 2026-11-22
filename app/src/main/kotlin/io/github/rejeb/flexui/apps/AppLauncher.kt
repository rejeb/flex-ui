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

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.net.Uri
import android.os.UserManager
import io.github.rejeb.flexui.core.settings.AppKey

/** Opening apps and their Android screens. */
interface AppLauncher {
    fun launch(key: AppKey, bounds: Rect?)
    fun appInfo(key: AppKey)
    fun uninstall(key: AppKey)

    /** The app's shortcuts for its popup; none unless Flex UI is the default home app (Android's rule). */
    fun shortcuts(key: AppKey): List<ShortcutInfo>
    fun startShortcut(s: ShortcutInfo)
}

/** Through LauncherApps, so apps in the work profile open in it. An app that just went away is ignored. */
class LauncherAppsLauncher(context: Context) : AppLauncher {
    private val app = context.applicationContext
    private val launcherApps = app.getSystemService(LauncherApps::class.java)
    private val users = app.getSystemService(UserManager::class.java)

    override fun launch(key: AppKey, bounds: Rect?) = safely {
        val user = users.getUserForSerialNumber(key.userId.toLong()) ?: return@safely
        launcherApps.startMainActivity(ComponentName(key.packageName, key.className), user, bounds, null)
    }

    override fun appInfo(key: AppKey) = safely {
        val user = users.getUserForSerialNumber(key.userId.toLong()) ?: return@safely
        launcherApps.startAppDetailsActivity(ComponentName(key.packageName, key.className), user, null, null)
    }

    override fun uninstall(key: AppKey) = safely {
        val user = users.getUserForSerialNumber(key.userId.toLong()) ?: return@safely
        app.startActivity(
            Intent(Intent.ACTION_DELETE, Uri.fromParts("package", key.packageName, null))
                .putExtra(Intent.EXTRA_USER, user)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    override fun shortcuts(key: AppKey): List<ShortcutInfo> {
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        val user = users.getUserForSerialNumber(key.userId.toLong()) ?: return emptyList()
        // Pinned ones are those this launcher pinned, and Flex UI pins none; asking for them costs nothing.
        val query = LauncherApps.ShortcutQuery()
            .setPackage(key.packageName)
            .setActivity(ComponentName(key.packageName, key.className))
            .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
        return try {
            // The app's own (manifest) shortcuts first, then the ones it added while running; each by its rank.
            launcherApps.getShortcuts(query, user).orEmpty()
                .filter { it.isEnabled }
                .sortedWith(compareBy({ !it.isDeclaredInManifest }, { it.rank }))
                .take(MAX_SHORTCUTS)
        } catch (e: IllegalStateException) {
            emptyList() // the work profile is locked
        } catch (e: SecurityException) {
            emptyList() // no longer the default home app
        }
    }

    override fun startShortcut(s: ShortcutInfo) = safely {
        try {
            launcherApps.startShortcut(s, null, null)
        } catch (e: IllegalStateException) {
            // The profile was locked or the shortcut removed meanwhile.
        }
    }

    private companion object {
        /** As many as fit a popup, like stock launchers. */
        const val MAX_SHORTCUTS = 4
    }

    private inline fun safely(block: () -> Unit) {
        try {
            block()
        } catch (e: ActivityNotFoundException) {
            // Uninstalled or disabled in the meantime: the catalogue drops it on its next refresh.
        } catch (e: SecurityException) {
            // Not exported to us, or the work profile is paused.
        }
    }
}
