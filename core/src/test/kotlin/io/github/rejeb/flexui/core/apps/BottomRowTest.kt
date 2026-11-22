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

package io.github.rejeb.flexui.core.apps

import io.github.rejeb.flexui.core.home.SizeClass
import io.github.rejeb.flexui.core.settings.AppKey
import org.junit.Assert.assertEquals
import org.junit.Test

class BottomRowTest {
    private fun key(l: String) = AppKey.of("p.$l", "p.$l.Main", 0)
    private val all = BottomRowApp.entries.associateWith { key(it.name.lowercase()) }

    @Test fun phonesHoldPhoneMessagesBrowserAndCamera() = assertEquals(
        listOf(BottomRowApp.PHONE, BottomRowApp.MESSAGES, BottomRowApp.BROWSER, BottomRowApp.CAMERA), BottomRow.apps(SizeClass.PHONE),
    )

    @Test fun largeScreensAddContactsAndMail() = assertEquals(
        listOf(BottomRowApp.PHONE, BottomRowApp.MESSAGES, BottomRowApp.BROWSER, BottomRowApp.CONTACTS, BottomRowApp.MAIL, BottomRowApp.CAMERA),
        BottomRow.apps(SizeClass.LARGE),
    )

    @Test fun keysFollowTheRowsOrder() {
        assertEquals(listOf("phone", "messages", "browser", "camera").map(::key), BottomRow.keys(SizeClass.PHONE, all))
        assertEquals(listOf("phone", "messages", "browser", "contacts", "mail", "camera").map(::key), BottomRow.keys(SizeClass.LARGE, all))
    }

    // A phone without a browser (or any of them): the row holds the others.
    @Test fun anAppThePhoneLacksIsLeftOut() =
        assertEquals(listOf("phone", "camera").map(::key), BottomRow.keys(SizeClass.PHONE, all - BottomRowApp.MESSAGES - BottomRowApp.BROWSER))

    // One app can be both (a phone app that is also the contacts): it shows once, in its first place.
    @Test fun anAppForTwoShowsOnce() =
        assertEquals(listOf("phone", "messages", "browser", "mail", "camera").map(::key), BottomRow.keys(SizeClass.LARGE, all + (BottomRowApp.CONTACTS to key("phone"))))
}
