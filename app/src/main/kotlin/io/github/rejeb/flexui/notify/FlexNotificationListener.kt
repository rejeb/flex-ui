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

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.rejeb.flexui.appGraph

/** Android runs this while Flex UI has notification access; it hands everything to the app's repository. */
class FlexNotificationListener : NotificationListenerService() {
    private val repository get() = applicationContext.appGraph.notifications

    override fun onListenerConnected() = repository.attach(this)
    override fun onListenerDisconnected() = repository.detach()
    override fun onNotificationPosted(sbn: StatusBarNotification) = repository.posted(sbn)
    override fun onNotificationRemoved(sbn: StatusBarNotification) = repository.removed(sbn)
}
