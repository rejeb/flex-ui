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

package io.github.rejeb.flexui.core.style

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardGridGeometryTest {
    @Test fun linesFromZeroBelowLength() = assertEquals(listOf(0f, 64f, 128f), BoardGridGeometry.lines(150f, 64f))

    @Test fun noLinesForEmptySize() {
        assertTrue(BoardGridGeometry.lines(0f, 64f).isEmpty())
        assertTrue(BoardGridGeometry.lines(100f, 0f).isEmpty())
    }

    @Test fun prototypeColours() {
        assertEquals(0xFF00040CL, BoardGridGeometry.BACKGROUND)
        // 45 %, far brighter than the prototype's 7 % (owner, 2026-11-22): the crossings must show, even on a dim screen.
        assertEquals(0x732F8CFFL, BoardGridGeometry.LINE)
        assertEquals(0xFF2F8CFFL, BoardGridGeometry.BLUE)
    }
}
