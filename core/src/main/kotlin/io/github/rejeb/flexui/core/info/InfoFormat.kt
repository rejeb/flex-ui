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

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

/** Each item's text, in the phone's [locale], time [zone] and 12/24-hour choice ([is24]; no AM/PM, as the clock). */
class InfoFormat(private val s: InfoStrings, private val locale: Locale, private val zone: ZoneId, private val is24: Boolean) {
    private val time = DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", locale)
    private val weekdayTime = DateTimeFormatter.ofPattern(if (is24) "EEE HH:mm" else "EEE h:mm", locale)

    private fun clock(ms: Long, z: ZoneId = zone) = time.format(Instant.ofEpochMilli(ms).atZone(z))
    private fun String.f(vararg args: Any) = String.format(locale, this, *args)

    fun battery(percent: Int, charging: Boolean) =
        InfoValue(InfoItem.BATTERY, s.battery.f(percent), if (charging) InfoGlyph.CHARGING else InfoGlyph.BATTERY)

    /** The alarm's time; with its weekday when it is a day or more away. */
    fun alarm(at: Long, now: Long): InfoValue {
        val text = if (at - now >= DAY_MS) weekdayTime.format(Instant.ofEpochMilli(at).atZone(zone)) else clock(at)
        return InfoValue(InfoItem.ALARM, text, InfoGlyph.ALARM)
    }

    /** "14:00 Dentist"; an all-day event shows its title only. */
    fun event(title: String, startsAt: Long, allDay: Boolean, @Suppress("UNUSED_PARAMETER") now: Long): InfoValue {
        val text = if (allDay) title else "${clock(startsAt)} $title"
        return InfoValue(InfoItem.EVENT, text, InfoGlyph.EVENT, long = true)
    }

    fun unread(count: Int): InfoValue? = if (count <= 0) null else InfoValue(InfoItem.UNREAD, s.unread.f(count))

    fun playing(title: String?): InfoValue? =
        title?.trim()?.takeIf { it.isNotEmpty() }?.let { InfoValue(InfoItem.PLAYING, it, InfoGlyph.MUSIC, long = true) }

    fun dnd(on: Boolean): InfoValue? = if (on) InfoValue(InfoItem.DND, s.dnd, InfoGlyph.DND) else null

    fun sound(mode: RingerMode): InfoValue? = when (mode) {
        RingerMode.NORMAL -> null
        RingerMode.VIBRATE -> InfoValue(InfoItem.SOUND, s.vibrate, InfoGlyph.SOUND)
        RingerMode.SILENT -> InfoValue(InfoItem.SOUND, s.silent, InfoGlyph.SOUND)
    }

    fun connection(c: Connection) = when (c) {
        Connection.WIFI -> InfoValue(InfoItem.CONNECTION, s.wifi, InfoGlyph.WIFI)
        Connection.MOBILE -> InfoValue(InfoItem.CONNECTION, s.mobile, InfoGlyph.MOBILE)
        Connection.OFFLINE -> InfoValue(InfoItem.CONNECTION, s.offline, InfoGlyph.OFFLINE)
    }

    /** Free space in GB (10⁹ bytes, as Android counts it): whole numbers, one decimal under 1 GB. */
    fun storage(freeBytes: Long): InfoValue {
        val gb = freeBytes / 1e9
        val amount = if (gb < 1) "%.1f".f(gb) else "%d".f(gb.toLong())
        return InfoValue(InfoItem.STORAGE, s.storage.f(amount), InfoGlyph.STORAGE)
    }

    /** The week number by the language's rules (ISO weeks for most of Europe). */
    fun week(now: Long): InfoValue {
        val n = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().get(WeekFields.of(locale).weekOfWeekBasedYear())
        return InfoValue(InfoItem.WEEK, s.week.f(n))
    }

    /** "NYC 05:42"; without a label, the zone's city ("America/New_York" → "New York"). */
    fun zone(now: Long, other: ZoneId, label: String): InfoValue {
        val name = label.trim().ifEmpty { other.id.substringAfterLast('/').replace('_', ' ') }
        return InfoValue(InfoItem.ZONE, "$name ${clock(now, other)}")
    }

    /** Days left to [date]; "Today: …" on the day; nothing after it or without a label. */
    fun countdown(label: String, date: LocalDate, today: LocalDate): InfoValue? {
        val name = label.trim().takeIf { it.isNotEmpty() } ?: return null
        val days = ChronoUnit.DAYS.between(today, date)
        val text = when {
            days < 0 -> return null
            days == 0L -> s.countdownToday.f(name)
            days == 1L -> s.countdownOne.f(days, name)
            else -> s.countdownMany.f(days, name)
        }
        return InfoValue(InfoItem.COUNTDOWN, text, long = true)
    }

    /** The moon's picture; its text is the phase's name, for TalkBack. */
    fun moon(now: Long): InfoValue {
        val phase = Astronomy.moonPhase(now)
        return InfoValue(InfoItem.MOON, s.moonPhases[phase], MOON_GLYPHS[phase])
    }

    private companion object {
        const val DAY_MS = 24L * 60 * 60 * 1000
        val MOON_GLYPHS = listOf(
            InfoGlyph.MOON_NEW, InfoGlyph.MOON_WAXING_CRESCENT, InfoGlyph.MOON_FIRST_QUARTER, InfoGlyph.MOON_WAXING_GIBBOUS,
            InfoGlyph.MOON_FULL, InfoGlyph.MOON_WANING_GIBBOUS, InfoGlyph.MOON_LAST_QUARTER, InfoGlyph.MOON_WANING_CRESCENT,
        )
    }
}
