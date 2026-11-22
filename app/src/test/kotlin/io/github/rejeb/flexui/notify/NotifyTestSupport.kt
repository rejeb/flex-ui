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

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import io.github.rejeb.flexui.apps.context
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowNotificationListenerService

/** Android grants or withdraws Flex UI's notification access. */
internal fun setNotificationAccess(on: Boolean) =
    shadowOf(context.getSystemService(NotificationManager::class.java)).setNotificationListenerAccessGranted(NotificationAccess.component(context), on)

/** Flex UI's listener as Android would create it (not yet connected). */
internal fun newListener(): FlexNotificationListener = Robolectric.setupService(FlexNotificationListener::class.java)

internal val FlexNotificationListener.shadow: ShadowNotificationListenerService get() = Shadow.extract(this)

/** A notification with [title] and [text]; tapping it starts [opens] when given. */
internal fun note(title: String, text: String, opens: String? = null, build: Notification.Builder.() -> Unit = {}): Notification =
    Notification.Builder(context, "test").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(text)
        .apply { if (opens != null) setContentIntent(PendingIntent.getActivity(context, 0, Intent(opens), PendingIntent.FLAG_IMMUTABLE)) }
        .apply(build).build()

/** [pkg] posts [n] while the listener runs: Android adds it, then tells the listener. Returns its key. */
internal fun FlexNotificationListener.post(pkg: String, id: Int, n: Notification, repo: NotificationRepository): String {
    val key = shadow.addActiveNotification(pkg, id, n)
    repo.posted(activeNotifications.last { it.key == key }) // an update: Robolectric keeps the old copy before it
    return key
}
