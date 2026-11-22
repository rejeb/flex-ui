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
import kotlin.math.roundToInt

/** The moon's phase, worked out on the phone (no data needed). */
object Astronomy {
    private const val SYNODIC_DAYS = 29.530588853
    /** A known new moon: 2000-01-06 18:14 UTC. */
    private val NEW_MOON_2000 = Instant.parse("2000-01-06T18:14:00Z").toEpochMilli()
    private const val DAY_MS = 86_400_000.0
    /** A full moon, for tests and examples. */
    val FULL_MOON_2024_01_25: Long = Instant.parse("2024-01-25T17:54:00Z").toEpochMilli()

    /** Days since the last new moon. */
    fun moonAge(epochMs: Long): Double {
        val age = ((epochMs - NEW_MOON_2000) / DAY_MS) % SYNODIC_DAYS
        return if (age < 0) age + SYNODIC_DAYS else age
    }

    /** The phase in eighths: 0 new, 2 first quarter, 4 full, 6 last quarter. */
    fun moonPhase(epochMs: Long): Int = (moonAge(epochMs) / SYNODIC_DAYS * 8).roundToInt() % 8
}
