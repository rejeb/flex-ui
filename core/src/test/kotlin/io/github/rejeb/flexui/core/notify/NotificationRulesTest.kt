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

package io.github.rejeb.flexui.core.notify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationRulesTest {
    private var next = 0
    private fun n(
        app: String, user: Int = 0, ongoing: Boolean = false, media: Boolean = false, summary: Boolean = false,
        at: Long = 0, title: String = "", text: String = "",
    ) = NotificationItem("k${next++}", app, user, title, text, at, ongoing, media, summary)

    // Badges and previews for every app in one pass over the notifications (once per post, not once per app).
    @Test fun perAppCountsAndLatestTextInOnePass() {
        val items = listOf(
            n("a", at = 1, text = "old"), n("a", at = 3, text = "new"), n("a", user = 10, at = 2, title = "work only"),
            n("b", at = 5, title = "B", text = ""), n("c", text = "  "),
        )
        assertEquals(
            mapOf(
                NotificationRules.AppRef("a", 0) to NotificationRules.AppNotifications(2, "new"),
                NotificationRules.AppRef("a", 10) to NotificationRules.AppNotifications(1, "work only"),
                NotificationRules.AppRef("b", 0) to NotificationRules.AppNotifications(1, "B"),
                NotificationRules.AppRef("c", 0) to NotificationRules.AppNotifications(1, null),
            ),
            NotificationRules.perApp(items),
        )
    }

    @Test fun ongoingMediaAndSummariesDontCount() =
        assertEquals(1, NotificationRules.countFor("a", 0, listOf(n("a"), n("a", ongoing = true), n("a", media = true), n("a", summary = true))))
    @Test fun countsArePerProfile() = assertEquals(1, NotificationRules.countFor("a", 10, listOf(n("a", user = 0), n("a", user = 10))))
    @Test fun listableKeepsOnlyRealNotifications() {
        val keep = n("a"); assertEquals(listOf(keep), NotificationRules.listable(listOf(n("a", ongoing = true), keep, n("b", media = true), n("c", summary = true))))
    }

    @Test fun badgeText() {
        assertNull(NotificationRules.badgeText(0)); assertEquals("7", NotificationRules.badgeText(7))
        assertEquals("99", NotificationRules.badgeText(99)); assertEquals("99+", NotificationRules.badgeText(120))
    }

    @Test fun ago() = assertEquals(listOf("now", "5m ago", "3h ago", "2d ago"), listOf(0L, 5, 180, 2880).map(NotificationRules::ago))
    @Test fun agoAtTheBoundaries() = assertEquals(
        listOf("now", "59m ago", "1h ago", "2h ago", "23h ago", "1d ago", "2d ago"),
        listOf(-3L, 59, 60, 130, 1439, 1440, 3000).map(NotificationRules::ago), // a clock set back reads as now
    )

    // Port of the prototype's "groupByApp: newest group first, newest item first" (times there are minutes ago).
    @Test fun groupByAppNewestFirst() {
        val g = NotificationRules.groupByApp(listOf(n("a", at = 70), n("b", at = 95), n("a", at = 98)))
        assertEquals(listOf("a", "b"), g.map { it.app }); assertEquals(listOf(98L, 70L), g[0].items.map { it.postedAt })
    }
    @Test fun groupsArePerProfile() =
        assertEquals(listOf("a" to 10, "a" to 0), NotificationRules.groupByApp(listOf(n("a", at = 1), n("a", user = 10, at = 2))).map { it.app to it.userId })

    @Test fun latestTextIsTheNewestListedOne() {
        val items = listOf(n("a", at = 1, text = "old"), n("a", at = 5, text = "new"), n("a", at = 9, text = "playing", media = true), n("a", user = 10, at = 7, text = "work"))
        assertEquals("new", NotificationRules.latestText("a", 0, items))
    }
    @Test fun latestTextFallsBackToTheTitle() = assertEquals("Ana", NotificationRules.latestText("a", 0, listOf(n("a", title = "Ana"))))
    @Test fun noLatestTextWithoutNotifications() = assertNull(NotificationRules.latestText("a", 0, listOf(n("b", text = "x"))))

    // ---- Over the lock screen, Flex UI's panel follows the phone's lock screen choice ----
    private fun lock(vis: LockVisibility, publicTitle: String? = null, publicText: String? = null) =
        n("a", title = "Ana", text = "See you at 8").copy(lockVisibility = vis, publicTitle = publicTitle, publicText = publicText)

    @Test fun lockScreenShowsContentWhenPhoneDoes() {
        val shown = NotificationRules.forLockScreen(listOf(lock(LockVisibility.PRIVATE), lock(LockVisibility.PUBLIC)), LockNotifications.ALL, "Hidden")
        assertEquals(listOf("Ana", "Ana"), shown.map { it.title }); assertEquals("See you at 8", shown[0].text)
    }

    @Test fun lockScreenHidesPrivateContent() {
        val shown = NotificationRules.forLockScreen(listOf(lock(LockVisibility.PRIVATE), lock(LockVisibility.PUBLIC)), LockNotifications.CONTENT_HIDDEN, "Hidden")
        assertEquals("Hidden", shown[0].title); assertEquals("", shown[0].text)
        assertEquals("Ana", shown[1].title)
    }

    // An app's own short version for the lock screen ("1 new message") is shown instead of the hidden content.
    @Test fun lockScreenUsesTheAppsPublicVersion() {
        val shown = NotificationRules.forLockScreen(listOf(lock(LockVisibility.PRIVATE, "Messages", "1 new message")), LockNotifications.CONTENT_HIDDEN, "Hidden")
        assertEquals("Messages", shown[0].title); assertEquals("1 new message", shown[0].text)
    }

    @Test fun secretNotificationsNeverShowOnTheLockScreen() =
        assertEquals(emptyList<NotificationItem>(), NotificationRules.forLockScreen(listOf(lock(LockVisibility.SECRET)), LockNotifications.ALL, "Hidden"))

    @Test fun noneWhenThePhoneShowsNone() =
        assertEquals(emptyList<NotificationItem>(), NotificationRules.forLockScreen(listOf(lock(LockVisibility.PUBLIC)), LockNotifications.NONE, "Hidden"))
}
