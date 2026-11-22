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

package io.github.rejeb.flexui.info

import io.github.rejeb.flexui.panel.system.CalendarSource
import io.github.rejeb.flexui.panel.system.NextEvent

/**
 * The home's line asks the calendar only when the answer may have changed, not on every minute's tick: when the
 * calendar changed ([forget]), when the event shown is over, when the clock went back, and at least every
 * [maxAgeMs] (an event coming within the next 24 hours, a time zone change). One per collection of the line.
 */
internal class NextEventCache(private val calendar: CalendarSource, private val maxAgeMs: Long = 15 * 60_000L) {
    private var askedAt: Long? = null
    private var event: NextEvent? = null

    fun at(nowMs: Long): NextEvent? {
        val asked = askedAt
        val stale = asked == null || nowMs < asked || nowMs - asked >= maxAgeMs || event?.endsAt?.let { nowMs >= it } == true
        if (stale) {
            event = calendar.next(nowMs)
            askedAt = nowMs
        }
        return event
    }

    /** The calendar changed: asked again next time. */
    fun forget() { askedAt = null }
}
