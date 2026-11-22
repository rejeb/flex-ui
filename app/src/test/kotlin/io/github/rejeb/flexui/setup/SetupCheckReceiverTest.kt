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
import android.content.Intent
import android.content.pm.PackageManager
import io.github.rejeb.flexui.core.setup.CheckAction
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupMemory
import io.github.rejeb.flexui.fakes.FakeAccessReader
import io.github.rejeb.flexui.fakes.FakeAppGraph
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** The check after a restart (OS updates always restart) and after a Flex UI update. */
@RunWith(RobolectricTestRunner::class)
class SetupCheckReceiverTest {
    private val app = RuntimeEnvironment.getApplication()

    @Test fun registeredForRestartAndUpdate() {
        listOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED).forEach { a ->
            val r = app.packageManager.queryBroadcastReceivers(Intent(a).setPackage(app.packageName), 0)
            assertTrue(a, r.any { it.activityInfo.name == SetupCheckReceiver::class.java.name && !it.activityInfo.exported })
        }
    }

    @Test fun manifestAsksToPostNotificationsAndToHearRestarts() {
        val asked = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toList()
        assertTrue(Manifest.permission.POST_NOTIFICATIONS in asked)
        assertTrue(Manifest.permission.RECEIVE_BOOT_COMPLETED in asked)
    }

    @Test fun anUpdateThatTurnedAccessibilityOffNotifies() = runTest {
        val graph = FakeAppGraph(
            access = FakeAccessReader(on = Need.entries.toSet() - Need.ANY_APP),
            setup = SetupMemory(setupDone = true, setupOffered = true, allowed = setOf(Need.ANY_APP, Need.POST)),
        )
        assertEquals(CheckAction.NOTIFY, SetupCheckReceiver.check(graph, Intent.ACTION_MY_PACKAGE_REPLACED))
        assertEquals(1, graph.setupNotifier.posts)
    }

    @Test fun aRestartWithNothingNewStaysQuiet() = runTest {
        val graph = FakeAppGraph(
            access = FakeAccessReader(on = Need.entries.toSet() - Need.ANY_APP),
            setup = SetupMemory(setupDone = true, setupOffered = true, allowed = setOf(Need.ANY_APP, Need.POST), notified = setOf(Need.ANY_APP)),
        )
        assertEquals(CheckAction.NONE, SetupCheckReceiver.check(graph, Intent.ACTION_BOOT_COMPLETED))
        assertEquals(0, graph.setupNotifier.posts)
    }

    @Test fun otherBroadcastsDoNothing() = runTest { assertNull(SetupCheckReceiver.check(FakeAppGraph(), Intent.ACTION_SCREEN_ON)) }
}
