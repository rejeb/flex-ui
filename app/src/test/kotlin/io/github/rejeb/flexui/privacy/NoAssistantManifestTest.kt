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

package io.github.rejeb.flexui.privacy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Flex UI never starts an assistant: nothing in its manifest answers the assist button, voice or web search. */
@RunWith(RobolectricTestRunner::class)
class NoAssistantManifestTest {
    @Test fun flexUiNeverHandlesAssistIntents() = listOf(
        Intent.ACTION_ASSIST, Intent.ACTION_VOICE_COMMAND, Intent.ACTION_SEARCH_LONG_PRESS, Intent.ACTION_WEB_SEARCH, "android.intent.action.VOICE_ASSIST",
    ).forEach { assertTrue(it, app.packageManager.queryIntentActivities(Intent(it).setPackage(app.packageName), 0).isEmpty()) }
    // Usage access and location went with the features that used them (Most used, favourites, screen time, sunrise).
    @Test fun asksForNeitherUsageAccessNorLocation() {
        val asked = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toList()
        assertFalse("android.permission.PACKAGE_USAGE_STATS" in asked)
        assertFalse(Manifest.permission.ACCESS_COARSE_LOCATION in asked)
    }
    @Test fun noVoiceInteractionService() = assertTrue(
        app.packageManager.queryIntentServices(Intent("android.service.voice.VoiceInteractionService").setPackage(app.packageName), 0).isEmpty(),
    )
}
