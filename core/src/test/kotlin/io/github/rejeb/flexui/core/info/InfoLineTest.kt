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

package io.github.rejeb.flexui.core.info

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InfoLineTest {
    private val utc: ZoneId = ZoneOffset.UTC
    private val f = InfoFormat(InfoStrings(), Locale.UK, utc, is24 = true)
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int) = LocalDateTime.of(y, mo, d, h, mi).toInstant(ZoneOffset.UTC).toEpochMilli()

    // ---- fit: the date always shows; items follow in order while they fit ----

    @Test fun fitAlwaysKeepsDate() = assertEquals(1, InfoLine.fit(listOf(500f, 50f), 10f, 100f) { false })

    @Test fun fitStopsAtFirstMisfit() = assertEquals(3, InfoLine.fit(listOf(100f, 40f, 40f, 40f), 10f, 210f) { false })

    @Test fun laterSmallItemDoesNotJumpAhead() = assertEquals(2, InfoLine.fit(listOf(100f, 40f, 200f, 5f), 10f, 210f) { false })

    @Test fun longLastItemEllipsizes() = assertEquals(3, InfoLine.fit(listOf(100f, 40f, 200f), 10f, 210f) { it == 2 })

    // A long item needs room for a few letters and the "…" to be worth showing.
    @Test fun longItemNeedsSomeRoom() = assertEquals(2, InfoLine.fit(listOf(100f, 85f, 200f), 10f, 210f) { it == 2 })

    @Test fun everythingFits() = assertEquals(3, InfoLine.fit(listOf(100f, 40f, 40f), 10f, 1000f) { false })

    // ---- formatting ----

    @Test fun battery() {
        assertEquals(InfoValue(InfoItem.BATTERY, "84%", InfoGlyph.BATTERY), f.battery(84, false))
        assertEquals(InfoGlyph.CHARGING, f.battery(84, true).glyph)
    }

    @Test fun alarmTodayAndLater() {
        val now = at(2026, 11, 22, 10, 0)
        assertEquals("07:00", f.alarm(at(2026, 11, 23, 7, 0), now).text)
        assertEquals("Wed 07:00", f.alarm(at(2026, 11, 25, 7, 0), now).text)
    }

    @Test fun twelveHourHasNoMarker() =
        assertEquals("7:00", InfoFormat(InfoStrings(), Locale.US, utc, is24 = false).alarm(at(2026, 11, 23, 19, 0), at(2026, 11, 23, 10, 0)).text)

    @Test fun event() {
        val now = at(2026, 11, 22, 10, 0)
        val e = f.event("Dentist", at(2026, 11, 22, 14, 0), allDay = false, now)
        assertEquals("14:00 Dentist", e.text); assertTrue(e.long)
        assertEquals("Holiday", f.event("Holiday", at(2026, 11, 22, 0, 0), allDay = true, now).text)
    }

    @Test fun unread() { assertNull(f.unread(0)); assertEquals("3 new", f.unread(3)?.text) }

    @Test fun playing() { assertNull(f.playing(null)); assertNull(f.playing(" ")); assertTrue(f.playing("Song")!!.long) }

    @Test fun dndAndSound() {
        assertNull(f.dnd(false)); assertEquals("DND", f.dnd(true)?.text)
        assertNull(f.sound(RingerMode.NORMAL)); assertEquals("Vibrate", f.sound(RingerMode.VIBRATE)?.text); assertEquals("Silent", f.sound(RingerMode.SILENT)?.text)
    }

    @Test fun connection() = assertEquals(listOf("Wi-Fi", "Mobile", "Offline"), Connection.entries.map { f.connection(it).text })

    @Test fun storage() {
        assertEquals("38 GB free", f.storage(38L * 1_000_000_000 + 5).text)
        assertEquals("0.6 GB free", f.storage(600_000_000).text)
    }

    @Test fun week() = assertEquals("W47", f.week(at(2026, 11, 22, 12, 0)).text)

    @Test fun zone() {
        val now = at(2026, 11, 22, 10, 42)
        assertEquals("New York 05:42", f.zone(now, ZoneId.of("America/New_York"), "").text)
        assertEquals("NYC 05:42", f.zone(now, ZoneId.of("America/New_York"), "NYC").text)
    }

    @Test fun countdown() {
        val today = LocalDate.of(2026, 11, 22)
        assertEquals("12 days to Holiday", f.countdown("Holiday", LocalDate.of(2026, 12, 4), today)?.text)
        assertEquals("1 day to Holiday", f.countdown("Holiday", LocalDate.of(2026, 11, 23), today)?.text)
        assertEquals("Today: Holiday", f.countdown("Holiday", today, today)?.text)
        assertNull(f.countdown("Holiday", LocalDate.of(2026, 11, 21), today))
        assertNull(f.countdown("", LocalDate.of(2026, 12, 4), today))
    }

    @Test fun moonShowsGlyphNamedForTalkBack() {
        val m = f.moon(Astronomy.FULL_MOON_2024_01_25)
        assertEquals(InfoGlyph.MOON_FULL, m.glyph); assertEquals("Full moon", m.text)
    }
}
