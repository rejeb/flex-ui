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

import io.github.rejeb.flexui.core.apps.BottomRowApp
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.provider.MediaStore
import io.github.rejeb.flexui.core.settings.AppKey
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class DefaultAppsTest {
    /** [pkg] handles [filter] in a separate activity from the one in the launcher, as dialers often do. */
    private fun handles(pkg: String, filter: IntentFilter) {
        val handler = ComponentName(pkg, "$pkg.Handler")
        shadowOf(context.packageManager).apply { addActivityIfNotPresent(handler); addIntentFilterForActivity(handler, filter) }
    }
    private fun filter(action: String, scheme: String? = null) =
        IntentFilter(action).apply { addCategory(Intent.CATEGORY_DEFAULT); scheme?.let(::addDataScheme) }

    @Test fun findsEachDefaultAppByItsLauncherEntry() {
        addApp("com.dialer", "Phone"); handles("com.dialer", filter(Intent.ACTION_DIAL))
        addApp("com.mail", "Mail"); handles("com.mail", filter(Intent.ACTION_SENDTO, "mailto"))
        assertEquals(
            mapOf(BottomRowApp.PHONE to AppKey.of("com.dialer", "com.dialer.Main", serial(0)), BottomRowApp.MAIL to AppKey.of("com.mail", "com.mail.Main", serial(0))),
            AndroidDefaultApps(context).find(),
        )
    }

    // Contacts apps say so in their launcher entry (Android's "contacts app" category), with no "default" to pick.
    @Test fun contactsIsTheAppMarkedAsContacts() {
        addApp("com.people", "People"); handles("com.people", IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_CONTACTS) })
        assertEquals(mapOf(BottomRowApp.CONTACTS to AppKey.of("com.people", "com.people.Main", serial(0))), AndroidDefaultApps(context).find())
    }

    // A handler that isn't in the launcher (no icon to show) is skipped.
    @Test fun handlerWithoutALauncherEntryIsSkipped() {
        handles("com.hidden", filter(Intent.ACTION_VIEW, "https"))
        assertEquals(emptyMap<BottomRowApp, AppKey>(), AndroidDefaultApps(context).find())
    }

    // Phone, messages, browser, contacts, mail, camera: each asked of Android the way it knows it.
    @Test fun eachAppHasItsQuestion() {
        val i = AndroidDefaultApps.INTENTS
        assertEquals(BottomRowApp.entries.toSet(), i.keys)
        assertEquals(Intent.ACTION_DIAL, i.getValue(BottomRowApp.PHONE).action)
        assertEquals("smsto", i.getValue(BottomRowApp.MESSAGES).data?.scheme); assertEquals(Intent.ACTION_SENDTO, i.getValue(BottomRowApp.MESSAGES).action)
        assertEquals("https", i.getValue(BottomRowApp.BROWSER).data?.scheme); assertEquals(Intent.ACTION_VIEW, i.getValue(BottomRowApp.BROWSER).action)
        assertEquals(setOf(Intent.CATEGORY_APP_CONTACTS), i.getValue(BottomRowApp.CONTACTS).categories); assertEquals(Intent.ACTION_MAIN, i.getValue(BottomRowApp.CONTACTS).action)
        assertEquals("mailto", i.getValue(BottomRowApp.MAIL).data?.scheme); assertEquals(Intent.ACTION_SENDTO, i.getValue(BottomRowApp.MAIL).action)
        assertEquals(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA, i.getValue(BottomRowApp.CAMERA).action)
    }
}
