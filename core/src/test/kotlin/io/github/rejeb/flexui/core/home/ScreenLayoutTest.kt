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

package io.github.rejeb.flexui.core.home

import io.github.rejeb.flexui.core.apps.AppOrder
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.FlexSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenLayoutTest {
    private val phone = WindowDp(411, 891, 411); private val phoneLand = WindowDp(891, 411, 411)
    private val tablet = WindowDp(1280, 800, 800); private val tabletPortrait = WindowDp(800, 1280, 800)
    private fun key(l: String) = AppKey.of("p.$l", "p.$l.Main", 0)

    @Test fun phoneInLandscapeIsStillAPhone() {
        assertEquals(SizeClass.PHONE, ScreenLayout.sizeClass(phoneLand)); assertEquals(SizeClass.LARGE, ScreenLayout.sizeClass(WindowDp(600, 900, 600)))
        assertEquals(SizeClass.PHONE, ScreenLayout.sizeClass(WindowDp(599, 900, 599)))
    }

    @Test fun grids() {
        val s = FlexSettings(cols = 5, rows = 6, largeCols = 8, largeRows = 5)
        assertEquals(Grid(5, 6), ScreenLayout.grid(s, phone)); assertEquals(Grid(6, 5), ScreenLayout.grid(s, phoneLand))
        assertEquals(Grid(8, 5), ScreenLayout.grid(s, tablet)); assertEquals(Grid(8, 5), ScreenLayout.grid(s, tabletPortrait))
    }

    @Test fun pageKeepingAcrossGrids() {
        val keys = (0 until 50).map { key("A$it") }
        val small = AppOrder.paginate(keys, 20); val big = AppOrder.paginate(keys, 40)
        assertEquals(0, ScreenLayout.keepPlace(small, 1, big)); assertEquals(2, ScreenLayout.keepPlace(big, 1, small))
        assertEquals(0, ScreenLayout.keepPlace(listOf(emptyList()), 0, listOf(emptyList())))
    }

    @Test fun keepPlaceGoesToTheLastPageWhenTheAppIsGone() {
        val old = listOf(listOf(key("A")), listOf(key("GONE")))
        assertEquals(1, ScreenLayout.keepPlace(old, 1, listOf(listOf(key("A")), listOf(key("B")))))
        assertEquals(0, ScreenLayout.keepPlace(old, 7, listOf(listOf(key("A"))))) // an old page out of range
    }

    @Test fun portraitLockOnlyOnPhonesWithoutTheSetting() {
        assertTrue(ScreenLayout.lockPortrait(FlexSettings(), phone)); assertFalse(ScreenLayout.lockPortrait(FlexSettings(rotateOnPhone = true), phone))
        assertFalse(ScreenLayout.lockPortrait(FlexSettings(), tablet))
    }
}
