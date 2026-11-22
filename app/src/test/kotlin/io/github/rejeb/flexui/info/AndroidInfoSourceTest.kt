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

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Looper
import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.info.InfoValue
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.fakes.FakeAppGraph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import android.provider.CalendarContract
import io.github.rejeb.flexui.panel.system.CalendarSource
import io.github.rejeb.flexui.panel.system.NextEvent
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** The phone's state turned into the line's items, read only while collected. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AndroidInfoSourceTest {
    private val app = RuntimeEnvironment.getApplication()
    private val graph = FakeAppGraph(apps = 1)
    private val source = AndroidInfoSource(app, graph.calendar, graph.media, graph.notifications, io = Dispatchers.Unconfined)

    /** Collects [items] while [block] runs; returns the last list seen. */
    private fun read(vararg items: InfoItem, from: AndroidInfoSource = source, block: () -> Unit = {}): List<InfoValue> {
        var last: List<InfoValue> = emptyList()
        runTest(UnconfinedTestDispatcher()) {
            val job = launch { from.values(items.toList(), FlexSettings()).collect { last = it } }
            shadowOf(Looper.getMainLooper()).idle()
            block()
            shadowOf(Looper.getMainLooper()).idle()
            job.cancel()
        }
        return last
    }

    private fun List<InfoValue>.text(item: InfoItem) = firstOrNull { it.item == item }?.text

    @Test fun battery() {
        shadowOf(app.getSystemService(BatteryManager::class.java)).setIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY, 84)
        assertEquals("84%", read(InfoItem.BATTERY).text(InfoItem.BATTERY))
    }

    @Test fun nextAlarm() {
        val am = app.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(app, 0, Intent("x"), PendingIntent.FLAG_IMMUTABLE)
        am.setAlarmClock(AlarmManager.AlarmClockInfo(System.currentTimeMillis() + 3_600_000, pi), pi)
        assertTrue(read(InfoItem.ALARM).text(InfoItem.ALARM) != null)
    }

    @Test fun noAlarmNoItem() = assertNull(read(InfoItem.ALARM).text(InfoItem.ALARM))

    @Test fun dndOnlyWhenOn() {
        assertNull(read(InfoItem.DND).text(InfoItem.DND))
        val nm = app.getSystemService(NotificationManager::class.java)
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        assertEquals("DND", read(InfoItem.DND) {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
            app.sendBroadcast(Intent(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED))
        }.text(InfoItem.DND))
    }

    @Test fun silent() {
        app.getSystemService(AudioManager::class.java).ringerMode = AudioManager.RINGER_MODE_SILENT
        assertEquals("Silent", read(InfoItem.SOUND).text(InfoItem.SOUND))
    }

    // The calendar is asked when the line shows, then again only when it changes (or its event is over, or a quarter
    // of an hour passed): not on every minute's tick.
    @Test fun calendarIsAskedOnlyWhenItMayHaveChanged() {
        var asked = 0; var title = "Standup"
        val calendar = object : CalendarSource {
            override fun granted() = true
            override fun next(nowMs: Long): NextEvent { asked++; return NextEvent(title, nowMs + 3_600_000, false, endsAt = nowMs + 7_200_000) }
        }
        val from = AndroidInfoSource(app, calendar, graph.media, graph.notifications, io = Dispatchers.Unconfined)
        val shown = read(InfoItem.EVENT, from = from) {
            repeat(5) { app.sendBroadcast(Intent(Intent.ACTION_TIME_TICK)) }
            shadowOf(Looper.getMainLooper()).idle(); assertEquals(1, asked)
            title = "Lunch"; app.contentResolver.notifyChange(CalendarContract.CONTENT_URI, null)
        }
        assertEquals(2, asked); assertTrue(shown.text(InfoItem.EVENT)!!.contains("Lunch"))
    }

    @Test fun eventNeedsCalendarAccess() {
        assertTrue(source.missingAccess(InfoItem.EVENT))
        assertNull(read(InfoItem.EVENT).text(InfoItem.EVENT))
    }

    @Test fun keepsTheAskedOrder() {
        shadowOf(app.getSystemService(BatteryManager::class.java)).setIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY, 84)
        assertEquals(listOf(InfoItem.WEEK, InfoItem.BATTERY), read(InfoItem.WEEK, InfoItem.BATTERY).map { it.item })
    }

    // Stopping the collection lets go of every listener.
    @Test fun cancellingUnregisters() {
        val before = shadowOf(app).registeredReceivers.size
        read(*InfoItem.entries.toTypedArray())
        assertEquals(before, shadowOf(app).registeredReceivers.size)
    }
}
