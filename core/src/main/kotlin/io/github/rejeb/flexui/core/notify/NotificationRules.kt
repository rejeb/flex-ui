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

/** What counts, how it's counted and how it reads. */
object NotificationRules {
    /**
     * Notifications as Flex UI's panel may show them over the lock screen, following the phone's [choice]: secret ones
     * never; private ones with their content replaced by the app's public version, else [hiddenText], unless the phone
     * shows everything; none when the phone shows none.
     */
    fun forLockScreen(items: List<NotificationItem>, choice: LockNotifications, hiddenText: String): List<NotificationItem> {
        if (choice == LockNotifications.NONE) return emptyList()
        return items.filter { it.lockVisibility != LockVisibility.SECRET }.map {
            if (choice == LockNotifications.ALL || it.lockVisibility == LockVisibility.PUBLIC) it
            else it.copy(title = it.publicTitle ?: hiddenText, text = it.publicText.orEmpty())
        }
    }

    private const val MAX_COUNT = 99

    /** Ongoing (music, calls, downloads), media and group-summary notifications are not listed or counted. */
    fun listable(items: List<NotificationItem>): List<NotificationItem> = items.filter { !it.ongoing && !it.media && !it.groupSummary }

    fun countFor(app: String, userId: Int, items: List<NotificationItem>): Int = listable(items).count { it.app == app && it.userId == userId }

    /** A count badge's text: none for 0, "99+" above 99. */
    fun badgeText(n: Int): String? = when {
        n <= 0 -> null
        n > MAX_COUNT -> "$MAX_COUNT+"
        else -> "$n"
    }

    /** "now", "5m ago", "3h ago", "2d ago"; a time in the future (a clock set back) reads as now. */
    fun ago(minutes: Long): String = when {
        minutes < 1 -> "now"
        minutes < 60 -> "${minutes}m ago"
        minutes < 1440 -> "${minutes / 60}h ago"
        else -> "${minutes / 1440}d ago"
    }

    /** One group per app and profile: the group with the newest notification first, and newest first inside. */
    fun groupByApp(items: List<NotificationItem>): List<AppGroup> =
        items.sortedByDescending { it.postedAt }
            .groupBy { it.app to it.userId }
            .map { (owner, list) -> AppGroup(owner.first, owner.second, list) }

    /** The Preview badge: the newest listed notification's text, or its title when it has no text. */
    /** An app in one profile: its package and the profile's serial number. */
    data class AppRef(val app: String, val userId: Int)

    /** An app's badge count and the text of its latest notification (null when it has none to show). */
    data class AppNotifications(val count: Int, val latestText: String?)

    /**
     * Every app's [AppNotifications] from [listed] (already [listable]), in one pass: the home works it out on each
     * post, so not once per installed app.
     */
    fun perApp(listed: List<NotificationItem>): Map<AppRef, AppNotifications> {
        val count = HashMap<AppRef, Int>()
        val latest = HashMap<AppRef, NotificationItem>()
        for (item in listed) {
            val ref = AppRef(item.app, item.userId)
            count.merge(ref, 1, Int::plus)
            if (latest[ref].let { it == null || item.postedAt > it.postedAt }) latest[ref] = item
        }
        return count.mapValues { (ref, n) -> AppNotifications(n, latest.getValue(ref).let { it.text.ifBlank { it.title } }.takeIf { it.isNotBlank() }) }
    }

    fun latestText(app: String, userId: Int, items: List<NotificationItem>): String? =
        listable(items).filter { it.app == app && it.userId == userId }.maxByOrNull { it.postedAt }
            ?.let { it.text.ifBlank { it.title } }?.takeIf { it.isNotBlank() }
}
