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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StacksTest {
    private var next = 0
    private fun n(app: String, user: Int = 0, media: Boolean = false, at: Long = (next).toLong()) =
        NotificationItem("k${next++}", app, user, "t", "x", at, false, media, false)

    @Test fun collapsedStackPeeksTwo() = assertEquals(2, stacks(listOf(n("a"), n("a"), n("a")), emptySet()).single().peeks)
    @Test fun neverMoreThanTwoPeek() = assertEquals(2, stacks(List(5) { n("a") }, emptySet()).single().peeks)
    @Test fun twoPeekOne() = assertEquals(1, stacks(listOf(n("a"), n("a")), emptySet()).single().peeks)
    @Test fun singleHasNoPeeks() = assertEquals(0, stacks(listOf(n("a")), emptySet()).single().peeks)
    @Test fun expandedListsAll() = stacks(listOf(n("a"), n("a")), setOf("a#0")).single().run { assertEquals(0, peeks); assertTrue(expanded) }
    @Test fun aSingleNotificationNeverExpands() = assertFalse(stacks(listOf(n("a")), setOf("a#0")).single().expanded)
    @Test fun mediaStaysOut() = assertTrue(stacks(listOf(n("m", media = true)), emptySet()).isEmpty())
    @Test fun oneStackPerAppAndProfileNewestFirst() {
        val s = stacks(listOf(n("a", at = 1), n("b", at = 5), n("a", user = 10, at = 9)), setOf("a#10"))
        assertEquals(listOf("a#10", "b#0", "a#0"), s.map { it.key })
    }
}
