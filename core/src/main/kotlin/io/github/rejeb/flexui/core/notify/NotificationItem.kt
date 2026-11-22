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

/**
 * One notification as Flex UI keeps it. [app] is the package and [userId] the profile's serial number, as in
 * app keys, so work-profile notifications stay apart. [postedAt] is in milliseconds since the epoch.
 */
data class NotificationItem(
    val key: String,
    val app: String,
    val userId: Int,
    val title: String,
    val text: String,
    val postedAt: Long,
    val ongoing: Boolean,
    val media: Boolean,
    val groupSummary: Boolean,
    /** What the app allows on the lock screen; [publicTitle]/[publicText] are its short public version, if any. */
    val lockVisibility: LockVisibility = LockVisibility.PRIVATE,
    val publicTitle: String? = null,
    val publicText: String? = null,
    /**
     * The Android notification this comes from. Usually [key] itself; a conversation's messages are one item each and
     * share their notification's key, so opening or dismissing one acts on the whole conversation.
     */
    val notificationKey: String = key,
)

/** An app's lock screen visibility for one notification (Android's PUBLIC, PRIVATE, SECRET). */
enum class LockVisibility { PUBLIC, PRIVATE, SECRET }

/** The phone's lock screen choice: all content, notifications with sensitive content hidden, or none. */
enum class LockNotifications { ALL, CONTENT_HIDDEN, NONE }

/** One app's notifications in one profile, newest first. */
data class AppGroup(val app: String, val userId: Int, val items: List<NotificationItem>)
