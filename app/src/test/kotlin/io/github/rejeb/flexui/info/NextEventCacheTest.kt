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
import org.junit.Assert.assertEquals
import org.junit.Test

/** The home's line asks the calendar only when the answer may have changed, not on every minute's tick. */
class NextEventCacheTest {
    private val min = 60_000L
    private var asked = 0
    private var event: NextEvent? = NextEvent("Standup", 30 * min, false, endsAt = 45 * min)
    private val calendar = object : CalendarSource {
        override fun granted() = true
        override fun next(nowMs: Long): NextEvent? { asked++; return event }
    }
    private val cache = NextEventCache(calendar)

    @Test fun onceForMinutesOfTicks() {
        (0L..14L).forEach { assertEquals(event, cache.at(it * min)) }
        assertEquals(1, asked)
    }
    // A quarter of an hour on, again: an event may have come within the next 24 hours, the time zone changed.
    @Test fun againAfterAQuarterOfAnHour() { cache.at(0); cache.at(15 * min); assertEquals(2, asked) }
    // The event shown is over: the next one.
    @Test fun againWhenTheEventIsOver() { cache.at(40 * min); cache.at(44 * min); assertEquals(1, asked); cache.at(45 * min); assertEquals(2, asked) }
    // Nothing coming: still only every quarter of an hour.
    @Test fun noEventIsKeptToo() { event = null; cache.at(0); cache.at(10 * min); assertEquals(1, asked) }
    @Test fun againWhenTheCalendarChanged() { cache.at(0); cache.forget(); cache.at(min); assertEquals(2, asked) }
    // The clock set back: asked again.
    @Test fun againWhenTheClockWentBack() { cache.at(10 * min); cache.at(5 * min); assertEquals(2, asked) }
}
