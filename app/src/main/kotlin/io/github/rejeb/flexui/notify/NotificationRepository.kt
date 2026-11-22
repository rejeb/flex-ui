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

package io.github.rejeb.flexui.notify

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import io.github.rejeb.flexui.core.notify.LockVisibility
import io.github.rejeb.flexui.core.notify.NotificationItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * - NO_ACCESS: the user hasn't granted notification access.
 * - CONNECTED: access is granted, and the listener runs or may still connect.
 * - STOPPED: access is granted but the listener didn't come back when asked, usually a battery saver's doing.
 */
enum class ListenerState { NO_ACCESS, CONNECTED, STOPPED }

/**
 * The notifications Flex UI shows, kept by its listener while Android lets it run. One per process; the listener
 * reports to it, the screens read it.
 */
class NotificationRepository(
    private val context: Context,
    private val scope: CoroutineScope,
    /** How long a reconnect may take before the listener counts as stopped. */
    private val rebindWait: Long = 10_000,
) {
    private val _items = MutableStateFlow<List<NotificationItem>>(emptyList())
    val items: StateFlow<List<NotificationItem>> = _items.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private val _state = MutableStateFlow(if (NotificationAccess.granted(context)) ListenerState.CONNECTED else ListenerState.NO_ACCESS)
    val state: StateFlow<ListenerState> = _state.asStateFlow()

    private val users = context.getSystemService(UserManager::class.java)
    private var listener: NotificationListenerService? = null
    private var waiting: Job? = null

    /** What opening a notification needs and the item doesn't carry, by key. */
    private class Extra(val contentIntent: PendingIntent?, val autoCancel: Boolean)
    private val extras = mutableMapOf<String, Extra>()

    /** The listener connected: it lists what's on the phone now. */
    fun attach(l: NotificationListenerService) {
        listener = l
        waiting?.cancel()
        waiting = null
        val active = try {
            l.activeNotifications.orEmpty().toList()
        } catch (e: SecurityException) {
            emptyList() // access was withdrawn meanwhile
        }
        synchronized(extras) { extras.clear() }
        _items.value = active.flatMap(::remember)
        _connected.value = true
        _state.value = ListenerState.CONNECTED
    }

    /** The listener disconnected: nothing is known until it's back, so ask for it at once. */
    fun detach() {
        listener = null
        _items.value = emptyList()
        synchronized(extras) { extras.clear() }
        _connected.value = false
        check()
    }

    /** A new or updated notification replaces everything it showed before (an updated conversation, all its messages). */
    fun posted(sbn: StatusBarNotification) {
        val items = remember(sbn)
        _items.update { list -> list.filter { it.notificationKey != sbn.key } + items }
    }

    fun removed(sbn: StatusBarNotification) = forget(setOf(sbn.key))

    /**
     * Looks again at access and the listener (at start and whenever Flex UI comes back to the screen). Granted but
     * not connected: Android is asked once to reconnect the listener, and if it isn't back in [rebindWait], it
     * counts as stopped.
     */
    fun check() {
        if (!NotificationAccess.granted(context)) {
            waiting?.cancel()
            waiting = null
            _state.value = ListenerState.NO_ACCESS
            return
        }
        if (_connected.value) {
            _state.value = ListenerState.CONNECTED
            return
        }
        if (waiting?.isActive == true) return
        if (_state.value == ListenerState.NO_ACCESS) _state.value = ListenerState.CONNECTED
        NotificationListenerService.requestRebind(NotificationAccess.component(context))
        waiting = scope.launch {
            delay(rebindWait)
            if (!_connected.value) _state.value = ListenerState.STOPPED
        }
    }

    /**
     * Opens the notification as the shade would: its content intent, which Flex UI may start from the home
     * screen; an auto-cancel one then goes away.
     */
    fun open(key: String) {
        val extra = synchronized(extras) { extras[notificationOf(key)] } ?: return
        val intent = extra.contentIntent ?: return
        try {
            intent.send(context, 0, null, null, null, null, startOptions())
        } catch (e: PendingIntent.CanceledException) {
            return // the app withdrew it
        }
        if (extra.autoCancel) cancel(listOf(key))
    }

    /** Dismisses the notifications (they leave Android's shade too); a conversation's message dismisses the conversation. */
    fun cancel(keys: List<String>) {
        val notifications = keys.map(::notificationOf).toSet()
        val l = listener
        if (l != null) {
            notifications.forEach { key ->
                try {
                    l.cancelNotification(key)
                } catch (e: SecurityException) {
                    // Access was withdrawn meanwhile; the next check shows it.
                }
            }
        }
        forget(notifications)
    }

    /** The Android notification an item's [key] belongs to. */
    private fun notificationOf(key: String): String = _items.value.firstOrNull { it.key == key }?.notificationKey ?: key

    /** Drops these Android notifications and every item they gave. */
    private fun forget(notifications: Set<String>) {
        synchronized(extras) { notifications.forEach(extras::remove) }
        _items.update { list -> list.filter { it.notificationKey !in notifications } }
    }

    /**
     * The items one Android notification gives: itself, or for a conversation (messaging style: Messages, WhatsApp,
     * Signal…, one notification per chat, updated with each message) one item per message from someone else, so
     * counts and cards see every message. The user's own replies don't count; a conversation with none from others
     * stays one item, as Android shows it.
     */
    private fun remember(sbn: StatusBarNotification): List<NotificationItem> {
        val item = notification(sbn)
        val chat = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(sbn.notification) ?: return listOf(item)
        val user = chat.user.key
        val group = chat.conversationTitle?.toString()?.takeIf { chat.isGroupConversation && it.isNotBlank() }
        val seen = mutableMapOf<Long, Int>()
        val fromOthers = chat.messages.mapNotNull { m ->
            val sender = m.person?.takeIf { user == null || it.key != user } ?: return@mapNotNull null
            // Messages are told apart by their time (an index would shift as old ones drop off the notification).
            val n = seen.merge(m.timestamp, 1, Int::plus)!!
            val name = sender.name?.toString()?.takeIf { it.isNotBlank() } ?: item.title
            item.copy(
                key = "${sbn.key}#${m.timestamp}" + if (n > 1) ".$n" else "",
                title = if (group != null) "$name · $group" else name,
                text = m.text?.toString().orEmpty(),
                postedAt = m.timestamp,
            )
        }
        return fromOthers.ifEmpty { listOf(item) }
    }

    private fun notification(sbn: StatusBarNotification): NotificationItem {
        val n = sbn.notification
        synchronized(extras) { extras[sbn.key] = Extra(n.contentIntent, n.flags and Notification.FLAG_AUTO_CANCEL != 0) }
        val e = n.extras
        val template = e.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        return NotificationItem(
            key = sbn.key,
            app = sbn.packageName,
            userId = serial(sbn.user),
            title = e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
            text = (e.getCharSequence(Notification.EXTRA_TEXT) ?: e.getCharSequence(Notification.EXTRA_BIG_TEXT))?.toString().orEmpty(),
            postedAt = sbn.postTime,
            ongoing = sbn.isOngoing,
            media = e.containsKey(Notification.EXTRA_MEDIA_SESSION) || template.endsWith("MediaStyle"),
            groupSummary = n.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            lockVisibility = when (n.visibility) {
                Notification.VISIBILITY_PUBLIC -> LockVisibility.PUBLIC
                Notification.VISIBILITY_SECRET -> LockVisibility.SECRET
                else -> LockVisibility.PRIVATE
            },
            publicTitle = n.publicVersion?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
            publicText = n.publicVersion?.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
        )
    }

    /** The profile's serial number, as in app keys; a notification for every user (no serial) counts as this user's. */
    private fun serial(user: UserHandle): Int {
        val own = users?.getSerialNumberForUser(user) ?: -1
        return (if (own >= 0) own else users?.getSerialNumberForUser(Process.myUserHandle()) ?: 0).toInt()
    }

    /** From Android 14, a PendingIntent sent from the home screen may start the app only when the sender allows it. */
    private fun startOptions() = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA -> ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE).toBundle()
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> @Suppress("DEPRECATION") ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle()
        else -> null
    }
}
