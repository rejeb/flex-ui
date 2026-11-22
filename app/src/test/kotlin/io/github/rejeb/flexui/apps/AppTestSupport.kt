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

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import com.google.common.collect.Multimap
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLauncherApps
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter

// Helpers over Robolectric's LauncherApps and UserManager for the app catalogue and icon tests.

internal val context: Context get() = RuntimeEnvironment.getApplication()
private val launcherApps get() = shadowOf(context.getSystemService(LauncherApps::class.java))

/** Installs a launchable `pkg/pkg.Main` for [user] (0 = personal, 10 = a work profile). */
internal fun addApp(pkg: String, label: String, user: Int = 0, category: Int = ApplicationInfo.CATEGORY_UNDEFINED) {
    val handle = userHandle(user)
    if (user != 0) shadowOf(context.getSystemService(UserManager::class.java)).addUserProfile(handle)
    launcherApps.addActivity(handle, launcherActivity(pkg, label, handle, category))
}

/** [pkg] publishes a dynamic shortcut named [label] on its launcher activity (as `pkg/pkg.Main`). */
internal fun addDynamicShortcut(pkg: String, label: String) {
    val info = ShortcutInfo.Builder(context, "$pkg/$label").setShortLabel(label)
        .setIntent(Intent(Intent.ACTION_VIEW)).setActivity(ComponentName(pkg, "$pkg.Main")).build()
    ReflectionHelpers.setField(info, "mPackageName", pkg) // the builder takes the publisher from its context
    launcherApps.addDynamicShortcut(info)
}

/** Android lets only the default home app read shortcuts. */
internal fun setHostPermission(on: Boolean) = launcherApps.setHasShortcutHostPermission(on)

/** Uninstalls [pkg] for every user. The shadow has no removal call, so this edits its list directly. */
internal fun removeApp(pkg: String) {
    val list: Multimap<UserHandle, LauncherActivityInfo> = ReflectionHelpers.getStaticField(ShadowLauncherApps::class.java, "activityList")
    list.entries().removeIf { it.value.componentName.packageName == pkg }
}

// UserHandle.of is hidden; a user's handle is the one of its first uid (Android gives each user 100000 uids).
internal fun userHandle(user: Int): UserHandle = UserHandle.getUserHandleForUid(user * 100_000)

/** The serial number Flex UI keys [user]'s apps by. */
internal fun serial(user: Int): Int = context.getSystemService(UserManager::class.java).getSerialNumberForUser(userHandle(user)).toInt()

internal fun notifyAdded(pkg: String) { launcherApps.notifyPackageAdded(pkg); idleMain() }
internal fun notifyRemoved(pkg: String) { launcherApps.notifyPackageRemoved(pkg); idleMain() }
internal fun idleMain() = shadowOf(Looper.getMainLooper()).idle()

// LauncherActivityInfo's constructors are hidden; on API 36 it is (Context, LauncherActivityInfoInternal).
private fun launcherActivity(pkg: String, label: String, user: UserHandle, category: Int): LauncherActivityInfo {
    val app = ApplicationInfo().apply { packageName = pkg; this.category = category }
    val activity = ActivityInfo().apply { packageName = pkg; name = "$pkg.Main"; applicationInfo = app; nonLocalizedLabel = label }
    val states = ReflectionHelpers.callConstructor(
        Class.forName("android.content.pm.IncrementalStatesInfo"),
        ClassParameter.from(Boolean::class.javaPrimitiveType, false),
        ClassParameter.from(Float::class.javaPrimitiveType, 1f),
        ClassParameter.from(Long::class.javaPrimitiveType, 0L),
    )
    val internalClass = Class.forName("android.content.pm.LauncherActivityInfoInternal")
    val internal = ReflectionHelpers.callConstructor(
        internalClass,
        ClassParameter.from(ActivityInfo::class.java, activity),
        ClassParameter.from(states.javaClass, states),
        ClassParameter.from(UserHandle::class.java, user),
        ClassParameter.from(Boolean::class.javaPrimitiveType, false),
    )
    return ReflectionHelpers.callConstructor(
        LauncherActivityInfo::class.java,
        ClassParameter.from(Context::class.java, context),
        ClassParameter.from(internalClass, internal),
    )
}

/** An adaptive icon: a red background and a blue foreground, optionally a monochrome layer (Android 13+). */
internal fun adaptiveIcon(monochrome: Drawable? = null): Drawable =
    if (monochrome != null) AdaptiveIconDrawable(ColorDrawable(Color.RED), ColorDrawable(Color.BLUE), monochrome)
    else AdaptiveIconDrawable(ColorDrawable(Color.RED), ColorDrawable(Color.BLUE))

internal fun pixels(b: ImageBitmap): IntArray {
    val bmp: Bitmap = b.asAndroidBitmap(); val out = IntArray(bmp.width * bmp.height)
    bmp.getPixels(out, 0, bmp.width, 0, 0, bmp.width, bmp.height); return out
}

internal fun pixelAt(b: ImageBitmap, x: Int, y: Int): Int = b.asAndroidBitmap().getPixel(x, y)
internal fun alphaAt(b: ImageBitmap, x: Int, y: Int): Int = Color.alpha(pixelAt(b, x, y))
internal fun opaqueColours(b: ImageBitmap): Set<Int> = pixels(b).filter { Color.alpha(it) == 255 }.toSet()
