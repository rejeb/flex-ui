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
import android.app.Activity
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import io.github.rejeb.flexui.FlexApplication
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** What Allow opens for each permission: Android's own screen or dialog. */
@RunWith(RobolectricTestRunner::class)
class AccessLauncherTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val main = MainDispatcherRule()
    private val app = RuntimeEnvironment.getApplication()
    private val graph = FakeAppGraph()
    private var results = 0
    private val dialogs = mutableListOf<Boolean>()
    private lateinit var launcher: AccessLauncher
    private val launch get() = launcher.open

    @Before fun show() {
        (app as FlexApplication).graph = graph
        compose.setContent { launcher = rememberAccessLauncher(graph) { dialog -> results++; dialogs += dialog } }
    }

    private fun ask(need: Need) = compose.runOnUiThread { launch(need) }
    private fun started() = shadowOf(app).nextStartedActivity

    @Test fun eachNeedOpensItsAndroidScreen() {
        ask(Need.NOTIFICATIONS); assertEquals(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS, started().action)
        ask(Need.WRITE_SETTINGS); assertEquals(Settings.ACTION_MANAGE_WRITE_SETTINGS, started().action)
        ask(Need.DND); assertEquals(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, started().action)
        ask(Need.ANY_APP); assertEquals(1, graph.panelAccess.opens)
        ask(Need.BOARD_WALLPAPER); assertEquals(1, graph.wallpaper.offers)
    }

    @Test fun paperOpensThePreview() { ask(Need.INK_WALLPAPER); assertEquals(listOf(io.github.rejeb.flexui.wallpaper.FlexWall.INK), graph.wallpaper.offered) }

    @Test fun calendarAsksAndroidsDialog() {
        ask(Need.CALENDAR)
        assertEquals(listOf(Manifest.permission.READ_CALENDAR), shadowOf(compose.activity).lastRequestedPermission.requestedPermissions.toList())
    }

    @Test fun notificationsAskAndroidsDialogFromAndroid13() {
        ask(Need.POST)
        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), shadowOf(compose.activity).lastRequestedPermission.requestedPermissions.toList())
    }

    private fun answer(granted: Boolean) {
        val request = shadowOf(compose.activity).lastRequestedPermission
        val result = if (granted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
        compose.runOnUiThread { compose.activity.onRequestPermissionsResult(request.requestCode, request.requestedPermissions, IntArray(request.requestedPermissions.size) { result }) }
    }

    // The walkthrough takes a dialog's "Don't allow" as the answer; the home role's refusal isn't (its popup stays).
    @Test fun aDialogsAnswerSaysSo() {
        ask(Need.CALENDAR); answer(granted = false)
        assertEquals(listOf(true), dialogs)
        shadowOf(app.getSystemService(RoleManager::class.java)).addAvailableRole(RoleManager.ROLE_HOME)
        val activity = shadowOf(compose.activity)
        ask(Need.HOME)
        val role = activity.nextStartedActivityForResult
        compose.runOnUiThread { activity.receiveResult(role.intent, Activity.RESULT_CANCELED, null) }
        assertEquals(listOf(true, false), dialogs)
    }

    // Android would only open App info once a permission is refused for good: the walkthrough explains first.
    @Test fun viaAppInfoOnlyOnceRefusedForGood() {
        assertFalse(launcher.viaAppInfo(Need.CALENDAR))
        ask(Need.CALENDAR); answer(granted = false)
        assertTrue(launcher.viaAppInfo(Need.CALENDAR))
        assertFalse(launcher.viaAppInfo(Need.NOTIFICATIONS)); assertFalse(launcher.viaAppInfo(Need.POST))
    }

    // Refused twice, Android stops showing its dialog (no rationale any more): Allow opens Flex UI's App info instead.
    @Test fun aPermissionRefusedForGoodOpensAppInfo() {
        ask(Need.CALENDAR); answer(granted = false)
        assertEquals(1, results)
        ask(Need.CALENDAR)
        val info = started()
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, info.action); assertEquals("package:${app.packageName}", info.dataString)
    }

    @Test fun aPermissionRefusedOnceIsAskedAgain() {
        shadowOf(app.packageManager).setShouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR, true)
        ask(Need.CALENDAR); answer(granted = false)
        ask(Need.CALENDAR)
        assertEquals(listOf(Manifest.permission.READ_CALENDAR), shadowOf(compose.activity).lastRequestedPermission.requestedPermissions.toList())
    }

    // Android 12 and older have no dialog: notifications blocked by the user are turned back on in the app's settings.
    @Config(sdk = [32]) @Test fun beforeAndroid13NotificationsOpenTheAppsNotificationSettings() {
        ask(Need.POST)
        val opened = started()
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, opened.action); assertEquals(app.packageName, opened.getStringExtra(Settings.EXTRA_APP_PACKAGE))
    }

    // Allowed, but the user turned the notifications (or the Setup channel) off: no dialog would show.
    @Test fun notificationsAllowedButSwitchedOffOpenTheAppsNotificationSettings() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(app.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)
        ask(Need.POST)
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, started().action)
    }

    // Android may refuse the role dialog without showing it (e.g. after "Don't ask again"): Android's home-app screen then.
    @Test fun homeAfterARefusalOpensAndroidsHomeAppScreen() {
        shadowOf(app.getSystemService(RoleManager::class.java)).addAvailableRole(RoleManager.ROLE_HOME)
        val activity = shadowOf(compose.activity)
        ask(Need.HOME)
        val first = activity.nextStartedActivityForResult
        assertEquals(REQUEST_ROLE, first.intent.action)
        compose.runOnUiThread { activity.receiveResult(first.intent, Activity.RESULT_CANCELED, null) }
        assertEquals(1, results)
        ask(Need.HOME)
        assertEquals(Settings.ACTION_HOME_SETTINGS, activity.nextStartedActivityForResult.intent.action)
    }

    // The launcher says whether Android opened anything, so the popup can say so when it didn't.
    @Test fun saysWhetherAnythingOpened() {
        assertTrue(ask(Need.BOARD_WALLPAPER))
        graph.wallpaper.canOffer = false
        assertFalse(ask(Need.BOARD_WALLPAPER))
        assertTrue(ask(Need.CALENDAR)); assertTrue(ask(Need.DND))
    }
}

// RoleManager.ACTION_REQUEST_ROLE is hidden from the public SDK.
private const val REQUEST_ROLE = "android.app.role.action.REQUEST_ROLE"
