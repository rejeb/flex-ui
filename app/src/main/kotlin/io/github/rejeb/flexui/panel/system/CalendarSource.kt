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

package io.github.rejeb.flexui.panel.system

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Instances
import androidx.core.content.ContextCompat

/** An event's title and start; all-day events start at midnight UTC, as Android stores them. */
/** [endsAt]: when it's over, if known (the line then asks for the next one). */
data class NextEvent(val title: String, val startsAt: Long, val allDay: Boolean, val endsAt: Long? = null)

interface CalendarSource {
    /** The calendar permission (asked for at runtime). */
    fun granted(): Boolean
    /** The next event within 24 hours of [nowMs], or one under way; null without the permission. */
    fun next(nowMs: Long): NextEvent?
}

/** Android's calendar provider: visible calendars, events not declined. */
class ProviderCalendarSource(context: Context) : CalendarSource {
    private val app = context.applicationContext

    override fun granted(): Boolean = ContextCompat.checkSelfPermission(app, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    override fun next(nowMs: Long): NextEvent? {
        if (!granted()) return null
        val uri = Instances.CONTENT_URI.buildUpon().also { ContentUris.appendId(it, nowMs); ContentUris.appendId(it, nowMs + DAY) }.build()
        val rows = try {
            app.contentResolver.query(uri, PROJECTION, SELECTION, null, "${Instances.BEGIN} ASC")?.use { c ->
                buildList<Row> {
                    while (c.moveToNext()) add(Row(c.getString(0).orEmpty(), c.getLong(1), c.getLong(2), c.getInt(3) == 1))
                }
            }
        } catch (_: SecurityException) {
            null
        } ?: return null
        return pick(rows, nowMs)
    }

    internal data class Row(val title: String, val begin: Long, val end: Long, val allDay: Boolean)

    internal companion object {
        const val DAY = 24L * 60 * 60 * 1000
        val PROJECTION = arrayOf(Instances.TITLE, Instances.BEGIN, Instances.END, Instances.ALL_DAY)
        const val SELECTION = "${Instances.VISIBLE} = 1 AND ${Instances.SELF_ATTENDEE_STATUS} != ${Attendees.ATTENDEE_STATUS_DECLINED}"

        /** The soonest timed event not yet over; today's all-day event only when there is none. */
        fun pick(rows: List<Row>, now: Long): NextEvent? {
            val live = rows.filter { it.end > now }
            val e = live.filter { !it.allDay }.minByOrNull { it.begin } ?: live.filter { it.allDay }.minByOrNull { it.begin }
            return e?.let { NextEvent(it.title, it.begin, it.allDay, it.end) }
        }
    }
}
