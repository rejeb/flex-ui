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
import org.junit.Assert.assertEquals
import org.junit.Test

class AstronomyTest {
    private fun ms(s: String) = Instant.parse(s).toEpochMilli()

    @Test fun fullMoon() = assertEquals(4, Astronomy.moonPhase(ms("2024-01-25T17:54:00Z")))
    @Test fun newMoon() = assertEquals(0, Astronomy.moonPhase(ms("2024-01-11T11:57:00Z")))
}
