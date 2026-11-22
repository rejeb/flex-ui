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

import kotlinx.coroutines.flow.merge
import android.provider.CalendarContract
import android.os.Looper
import android.os.Handler
import android.database.ContentObserver
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.text.format.DateFormat
import androidx.core.content.ContextCompat
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.info.Connection
import io.github.rejeb.flexui.core.info.InfoFormat
import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.info.InfoStrings
import io.github.rejeb.flexui.core.info.InfoValue
import io.github.rejeb.flexui.core.info.RingerMode
import io.github.rejeb.flexui.core.notify.NotificationRules
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.notify.NotificationAccess
import io.github.rejeb.flexui.notify.NotificationRepository
import io.github.rejeb.flexui.panel.system.CalendarSource
import io.github.rejeb.flexui.panel.system.MediaSource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** Android's battery, alarm, calendar, notifications, sound, network and storage, read while collected. */
class AndroidInfoSource(
    context: Context,
    private val calendar: CalendarSource,
    private val media: MediaSource,
    private val notifications: NotificationRepository,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : InfoSource {
    private val app = context.applicationContext
    private val strings by lazy { infoStrings(app) }

    override fun values(items: List<InfoItem>, settings: FlexSettings): Flow<List<InfoValue>> {
        if (items.isEmpty()) return flowOf(emptyList())
        return combine(items.map { flowFor(it, settings) }) { values -> values.filterNotNull() }.flowOn(io)
    }

    override fun missingAccess(item: InfoItem): Boolean = when (item) {
        InfoItem.EVENT -> !calendar.granted()
        InfoItem.UNREAD, InfoItem.PLAYING -> !NotificationAccess.granted(app)
        else -> false
    }

    /** The format for now: the phone's language, time zone and 12/24-hour choice may change while Flex UI runs. */
    private fun format() = InfoFormat(strings, app.resources.configuration.locales[0], ZoneId.systemDefault(), DateFormat.is24HourFormat(app))

    private fun now() = System.currentTimeMillis()

    private fun flowFor(item: InfoItem, s: FlexSettings): Flow<InfoValue?> {
        if (missingAccess(item)) return flowOf(null)
        return when (item) {
            InfoItem.BATTERY -> broadcasts(Intent.ACTION_BATTERY_CHANGED, Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED).map {
                val bm = app.getSystemService(BatteryManager::class.java)
                bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).takeIf { it in 0..100 }?.let { format().battery(it, bm.isCharging) }
            }
            InfoItem.ALARM -> ticks(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED).map {
                app.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime?.let { format().alarm(it, now()) }
            }
            InfoItem.EVENT -> {
                val next = NextEventCache(calendar)
                // One stream, so the cache is only ever touched by the line's collector.
                merge(ticks().map { false }, calendarChanges().map { true }).map { changed ->
                    if (changed) next.forget()
                    next.at(now())?.let { e -> format().event(e.title, e.startsAt, e.allDay, now()) }
                }
            }
            InfoItem.UNREAD -> notifications.items.map { format().unread(NotificationRules.listable(it).size) }
            InfoItem.PLAYING -> media.now.onStart { media.refresh() }.map { m -> format().playing(m?.takeIf { it.playing }?.title) }
            InfoItem.DND -> broadcasts(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED).map {
                val f = app.getSystemService(NotificationManager::class.java).currentInterruptionFilter
                format().dnd(f != NotificationManager.INTERRUPTION_FILTER_ALL && f != NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
            }
            InfoItem.SOUND -> broadcasts(AudioManager.RINGER_MODE_CHANGED_ACTION).map {
                val mode = when (app.getSystemService(AudioManager::class.java).ringerMode) {
                    AudioManager.RINGER_MODE_SILENT -> RingerMode.SILENT
                    AudioManager.RINGER_MODE_VIBRATE -> RingerMode.VIBRATE
                    else -> RingerMode.NORMAL
                }
                format().sound(mode)
            }
            InfoItem.CONNECTION -> connection().map { format().connection(it) }
            InfoItem.STORAGE -> ticks().map { format().storage(StatFs(Environment.getDataDirectory().path).availableBytes) }
            InfoItem.WEEK -> ticks().map { format().week(now()) }
            InfoItem.ZONE -> {
                val zone = s.infoZone?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: return flowOf(null)
                ticks().map { format().zone(now(), zone, s.infoZoneLabel) }
            }
            InfoItem.COUNTDOWN -> {
                val date = s.infoCountdownDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return flowOf(null)
                ticks().map { format().countdown(s.infoCountdownLabel, date, Instant.ofEpochMilli(now()).atZone(ZoneId.systemDefault()).toLocalDate()) }
            }
            InfoItem.MOON -> ticks().map { format().moon(now()) }
        }
    }

    private fun ticks(vararg more: String): Flow<Unit> =
        broadcasts(Intent.ACTION_TIME_TICK, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, *more)

    /** Once at once, then on each of [actions]; the state itself is read from Android, never from the broadcast. */
    private fun broadcasts(vararg actions: String): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { trySend(Unit) }
        }
        // System broadcasts only Android sends (protected); the receiver only re-reads Android's state.
        ContextCompat.registerReceiver(app, receiver, IntentFilter().apply { actions.forEach(::addAction) }, ContextCompat.RECEIVER_EXPORTED)
        trySend(Unit)
        awaitClose { app.unregisterReceiver(receiver) }
    }

    /** The calendar's events changed (an event added, moved, synced): only while the line shows. */
    private fun calendarChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { trySend(Unit) }
        }
        val watching = try {
            app.contentResolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer); true
        } catch (_: SecurityException) {
            false // the permission went meanwhile: the line drops the item on its next look
        }
        awaitClose { if (watching) app.contentResolver.unregisterContentObserver(observer) }
    }

    private fun connection(): Flow<Connection> = callbackFlow {
        val cm = app.getSystemService(ConnectivityManager::class.java)
        fun current(): Connection {
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return Connection.OFFLINE
            return when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Connection.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Connection.MOBILE
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> Connection.WIFI
                else -> Connection.OFFLINE
            }
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(current()) }
            override fun onLost(network: Network) { trySend(current()) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { trySend(current()) }
        }
        trySend(current())
        cm.registerDefaultNetworkCallback(callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }
}

/** The line's words from Flex UI's string resources (so they can be translated). */
fun infoStrings(context: Context): InfoStrings = with(context.resources) {
    InfoStrings(
        battery = getString(R.string.info_battery_value), unread = getString(R.string.info_unread_value), dnd = getString(R.string.info_dnd_value),
        vibrate = getString(R.string.info_vibrate_value), silent = getString(R.string.info_silent_value), wifi = getString(R.string.info_wifi_value),
        mobile = getString(R.string.info_mobile_value), offline = getString(R.string.info_offline_value), storage = getString(R.string.info_storage_value),
        week = getString(R.string.info_week_value),
        countdownOne = getString(R.string.info_countdown_one_value), countdownMany = getString(R.string.info_countdown_many_value),
        countdownToday = getString(R.string.info_countdown_today_value), moonPhases = getStringArray(R.array.info_moon_phases).toList(),
    )
}
