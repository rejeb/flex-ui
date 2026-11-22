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

package io.github.rejeb.flexui.fakes

import io.github.rejeb.flexui.wallpaper.FlexWall
import io.github.rejeb.flexui.wallpaper.FlexWallpaper

/**
 * Flex UI's wallpapers as a test sets them: [current] is the one set, if any ([active]: Big Board's grid); [offered]
 * lists each wallpaper whose preview was opened. [colors] are the phone's wallpaper colours ([lockColors] the lock
 * screen's); [asked] lists each read (true = lock screen).
 */
class FakeFlexWallpaper(active: Boolean = false) : FlexWallpaper {
    var current: FlexWall? = if (active) FlexWall.BOARD else null
    /** Big Board's grid is the wallpaper. */
    var active: Boolean
        get() = current == FlexWall.BOARD
        set(on) { current = if (on) FlexWall.BOARD else null }
    val offered = mutableListOf<FlexWall>()
    val offers: Int get() = offered.size
    /** False: this phone has no live wallpaper preview to open. */
    var canOffer = true
    var colors: List<Int>? = null
    var lockColors: List<Int>? = null
    val asked = mutableListOf<Boolean>()
    /** The thread of each read ([asked]), by name. */
    val threads: MutableList<String> = java.util.Collections.synchronizedList(mutableListOf())
    override fun colors(lock: Boolean): List<Int>? { asked += lock; threads += Thread.currentThread().name; return if (lock) lockColors else colors }
    override fun isActive(wall: FlexWall): Boolean = current == wall
    override fun offer(wall: FlexWall): Boolean { offered += wall; return canOffer }
    /** Times Android's wallpaper picker was opened. */
    var picks = 0
    override fun pick() { picks++ }
}
