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

package io.github.rejeb.flexui.theme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Non-null in the still preview drawn for the phone's wallpaper settings: the time it is frozen at. Nothing then
 * ticks, blinks or listens, so the frame is drawn once (battery first).
 */
val LocalStillPreview = staticCompositionLocalOf<Long?> { null }

/** The time now, moved on by Android's minute tick (and clock or time zone changes) while the screen is started; fixed in the still preview. */
@Composable
fun rememberNow(): Long {
    LocalStillPreview.current?.let { return it }
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // Only while the screen shows (started): in the background no minute tick wakes Flex UI; back on screen it catches up.
    LifecycleStartEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { now = System.currentTimeMillis() }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK); addAction(Intent.ACTION_TIME_CHANGED); addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        // Only Android itself can send these (protected broadcasts), so the receiver can be open to them: no app can
        // reach it, and Android 10–12 need no extra permission for it.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        // The tick only comes on the minute: catch up at once (after a while away, or a time change missed).
        now = System.currentTimeMillis()
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }
    return now
}

/**
 * The time as the home screen's top shows it: the phone's 12- or 24-hour choice, in its language's order, without
 * the AM/PM mark (the prototype's clock has none), wherever the language puts it.
 */
fun glanceTime(now: Long, is24: Boolean, locale: Locale): String {
    val pattern = withoutDayPeriod(DateFormat.getBestDateTimePattern(locale, if (is24) "Hm" else "hm"))
    return SimpleDateFormat(pattern, locale).format(Date(now))
}

/** "Sat 21 Nov": the short weekday, the day and the short month, in the phone's language and order. */
fun glanceDate(now: Long, locale: Locale): String =
    SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), locale).format(Date(now))

/** [pattern] without its day-period letters (a, b, B) outside quoted text, and the spaces they leave. */
private fun withoutDayPeriod(pattern: String): String {
    var quoted = false
    val kept = buildString {
        pattern.forEach { c ->
            if (c == '\'') quoted = !quoted
            if (quoted || c !in "abB") append(c)
        }
    }
    return kept.trim()
}
