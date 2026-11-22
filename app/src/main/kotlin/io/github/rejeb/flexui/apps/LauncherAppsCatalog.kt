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
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import androidx.compose.ui.graphics.asAndroidBitmap
import io.github.rejeb.flexui.core.apps.AppCategory
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.core.apps.IconColour
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.IconShape
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * The apps LauncherApps lists for every profile, refreshed on its install, update and removal events.
 * Each app's hue comes from a 48 px render of its icon, off the main thread, and is kept until the app changes.
 */
class LauncherAppsCatalog(
    context: Context,
    scope: CoroutineScope,
    private val icons: IconRepository = IconRepository(context),
    worker: CoroutineDispatcher = Dispatchers.IO,
) : AppCatalog {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val users = context.getSystemService(UserManager::class.java)
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    override val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    // NaN stands for "no hue" (a grey icon), so a computed null is remembered too.
    private val hues = ConcurrentHashMap<AppKey, Float>()
    private val refreshes = Channel<Unit>(Channel.CONFLATED)

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackageRemoved(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackageChanged(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = changed(*packageNames)
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = changed(*packageNames)
        override fun onPackagesSuspended(packageNames: Array<out String>, user: UserHandle) = changed()
        override fun onPackagesUnsuspended(packageNames: Array<out String>, user: UserHandle) = changed()
    }

    init {
        scope.launch(worker) {
            for (ignored in refreshes) {
                val listed = load()
                _apps.value = listed
                if (listed.any { !hues.containsKey(it.key) }) _apps.value = listed.map { it.copy(hue = hueOf(it.key)) }
            }
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        refreshes.trySend(Unit)
    }

    private fun changed(vararg packageNames: String) {
        packageNames.forEach { pkg -> hues.keys.removeIf { it.packageName == pkg }; icons.invalidate(pkg) }
        refreshes.trySend(Unit)
    }

    private fun load(): List<AppEntry> = users.userProfiles
        .flatMap { user -> launcherApps.getActivityList(null, user).map { entry(it, user) } }
        .sortedBy { it.label.lowercase() }

    private fun entry(info: LauncherActivityInfo, user: UserHandle): AppEntry {
        val app = info.applicationInfo
        val key = AppKey.of(info.componentName.packageName, info.componentName.className, users.getSerialNumberForUser(user).toInt())
        return AppEntry(
            key = key,
            label = info.label.toString(),
            category = AppCategory.from(app.category, app.flags and ApplicationInfo.FLAG_SYSTEM != 0),
            installedAt = info.firstInstallTime,
            hue = hues[key]?.takeUnless { it.isNaN() },
        )
    }

    private suspend fun hueOf(key: AppKey): Float? {
        hues[key]?.let { return it.takeUnless(Float::isNaN) }
        val bmp = icons.icon(key, IconShape.SQUARE, sizePx = 48, keep = false).asAndroidBitmap()
        val px = IntArray(bmp.width * bmp.height).also { bmp.getPixels(it, 0, bmp.width, 0, 0, bmp.width, bmp.height) }
        return IconColour.dominantHue(px).also { hues[key] = it ?: Float.NaN }
    }
}
