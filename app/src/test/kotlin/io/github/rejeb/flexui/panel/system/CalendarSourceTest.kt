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
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** The calendar provider: returns [rows] for whatever columns it is asked for, and records the query. */
class FakeCalendarProvider : ContentProvider() {
    companion object { var rows = listOf<Map<String, Any?>>(); var lastUri: Uri? = null }
    override fun onCreate() = true
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor {
        lastUri = uri
        val cols = projection ?: emptyArray()
        return MatrixCursor(cols).apply { rows.forEach { r -> addRow(cols.map { r[it] }) } }
    }
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0
}

@RunWith(RobolectricTestRunner::class)
class CalendarSourceTest {
    private val now = 1_800_000_000_000L
    private val hour = 3_600_000L
    private fun event(title: String, begin: Long, end: Long, allDay: Boolean = false) = mapOf(
        CalendarContract.Instances.TITLE to title, CalendarContract.Instances.BEGIN to begin,
        CalendarContract.Instances.END to end, CalendarContract.Instances.ALL_DAY to if (allDay) 1 else 0,
    )
    private fun granted() = shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR)

    @Before fun provider() { FakeCalendarProvider.rows = emptyList(); FakeCalendarProvider.lastUri = null; Robolectric.setupContentProvider(FakeCalendarProvider::class.java, CalendarContract.AUTHORITY) }

    @Test fun noPermissionNoEvent() {
        FakeCalendarProvider.rows = listOf(event("Standup", now + hour, now + 2 * hour))
        assertFalse(ProviderCalendarSource(app).granted()); assertNull(ProviderCalendarSource(app).next(0)); assertNull(FakeCalendarProvider.lastUri)
    }
    @Test fun theNextEventWithinADay() {
        granted(); FakeCalendarProvider.rows = listOf(event("Lunch", now + 3 * hour, now + 4 * hour), event("Standup", now + hour, now + 2 * hour))
        assertEquals(NextEvent("Standup", now + hour, false, endsAt = now + 2 * hour), ProviderCalendarSource(app).next(now))
        val path = FakeCalendarProvider.lastUri!!.pathSegments
        assertTrue(path.toString(), path.containsAll(listOf("$now", "${now + 24 * hour}")))
    }
    // Today's all-day event would always come first; a meeting in an hour matters more.
    @Test fun aTimedEventBeforeAnAllDayOne() {
        granted(); FakeCalendarProvider.rows = listOf(event("Holiday", now - 10 * hour, now + 14 * hour, allDay = true), event("Standup", now + hour, now + 2 * hour))
        assertEquals("Standup", ProviderCalendarSource(app).next(now)?.title)
    }
    @Test fun allDayWhenThatIsAllThereIs() {
        granted(); FakeCalendarProvider.rows = listOf(event("Holiday", now - 10 * hour, now + 14 * hour, allDay = true))
        assertEquals(NextEvent("Holiday", now - 10 * hour, true, endsAt = now + 14 * hour), ProviderCalendarSource(app).next(now))
    }
    @Test fun anEventUnderWayStillCounts() {
        granted(); FakeCalendarProvider.rows = listOf(event("Ended", now - 2 * hour, now - hour), event("Meeting", now - hour, now + hour))
        assertEquals("Meeting", ProviderCalendarSource(app).next(now)?.title)
    }
    @Test fun nothingSoon() { granted(); assertNull(ProviderCalendarSource(app).next(now)) }
}
