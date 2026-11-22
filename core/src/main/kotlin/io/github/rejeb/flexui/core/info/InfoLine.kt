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

/** The one-line rule: the date, then whole items in order while they fit. */
object InfoLine {
    /** Room a cut-short item needs, in separator widths (a few letters and the "…"). */
    private const val LONG_MIN_SEPARATORS = 4

    /**
     * How many entries of [widths] to show (index 0 is the date, always shown). Items follow in order while
     * `separator + width` still fits in [available]; the first that doesn't ends the line, unless [isLong] says it
     * may be cut short and some room is left: then it shows, cut, and ends the line.
     */
    fun fit(widths: List<Float>, separator: Float, available: Float, isLong: (Int) -> Boolean): Int {
        if (widths.isEmpty()) return 0
        var used = widths[0]
        for (i in 1 until widths.size) {
            val next = used + separator + widths[i]
            if (next <= available) { used = next; continue }
            val left = available - used - separator
            return if (isLong(i) && left >= LONG_MIN_SEPARATORS * separator) i + 1 else i
        }
        return widths.size
    }
}
