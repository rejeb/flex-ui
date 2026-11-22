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

/** The words of the line, English by default; the app fills them from its string resources. */
data class InfoStrings(
    val battery: String = "%d%%",
    val unread: String = "%d new",
    val dnd: String = "DND",
    val vibrate: String = "Vibrate",
    val silent: String = "Silent",
    val wifi: String = "Wi-Fi",
    val mobile: String = "Mobile",
    val offline: String = "Offline",
    /** The free space, already formatted ("38", "0.6"). */
    val storage: String = "%s GB free",
    val week: String = "W%d",
    val countdownOne: String = "%1\$d day to %2\$s",
    val countdownMany: String = "%1\$d days to %2\$s",
    val countdownToday: String = "Today: %s",
    /** New, waxing crescent, first quarter, waxing gibbous, full, waning gibbous, last quarter, waning crescent. */
    val moonPhases: List<String> = listOf(
        "New moon", "Waxing crescent", "First quarter", "Waxing gibbous", "Full moon", "Waning gibbous", "Last quarter", "Waning crescent",
    ),
)
