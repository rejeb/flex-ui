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

/** What the line under the time can show after the date, in the order the user puts them. */
enum class InfoItem { BATTERY, ALARM, EVENT, UNREAD, PLAYING, DND, SOUND, CONNECTION, STORAGE, WEEK, ZONE, COUNTDOWN, MOON }

/** The small picture before an item (the moon has only its picture). */
enum class InfoGlyph {
    BATTERY, CHARGING, ALARM, EVENT, MUSIC, DND, SOUND, WIFI, MOBILE, OFFLINE, STORAGE,
    MOON_NEW, MOON_WAXING_CRESCENT, MOON_FIRST_QUARTER, MOON_WAXING_GIBBOUS, MOON_FULL, MOON_WANING_GIBBOUS, MOON_LAST_QUARTER, MOON_WANING_CRESCENT,
}

/** One item ready to show. [long]: may be cut short with "…" when it is the last one shown (an event, a song). */
data class InfoValue(val item: InfoItem, val text: String, val glyph: InfoGlyph? = null, val long: Boolean = false)

enum class Connection { WIFI, MOBILE, OFFLINE }

enum class RingerMode { NORMAL, VIBRATE, SILENT }
