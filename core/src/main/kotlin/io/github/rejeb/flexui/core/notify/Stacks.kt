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

import kotlin.math.min

/**
 * One app's stack in the Stacks card style: its newest card in front with up to two peeking behind, or every card
 * when the user fanned it out. [key] (`app#userId`) names it across updates.
 */
data class StackView(val group: AppGroup, val expanded: Boolean) {
    val key: String get() = stackKey(group.app, group.userId)
    val peeks: Int get() = if (expanded) 0 else min(2, group.items.size - 1)
}

fun stackKey(app: String, userId: Int): String = "$app#$userId"

/** The listed notifications as stacks, newest stack first; only stacks of two or more can be [expanded]. */
fun stacks(items: List<NotificationItem>, expanded: Set<String>): List<StackView> =
    NotificationRules.groupByApp(NotificationRules.listable(items)).map { g ->
        StackView(g, g.items.size > 1 && stackKey(g.app, g.userId) in expanded)
    }
