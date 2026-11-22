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

import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.FlexSettings

/** The window's size in dp, as Android's configuration gives it. */
data class WindowDp(val widthDp: Int, val heightDp: Int, val smallestWidthDp: Int)

enum class SizeClass { PHONE, LARGE }

data class Grid(val cols: Int, val rows: Int) {
    val size: Int get() = cols * rows
}

/** Phones, tablets and foldables: which grid, which orientation, and which page to stay on when the window changes. */
object ScreenLayout {
    /** Android's tablet rule: 600 dp or more on the smallest side. A phone in landscape is still a phone. */
    fun sizeClass(w: WindowDp): SizeClass = if (w.smallestWidthDp >= 600) SizeClass.LARGE else SizeClass.PHONE

    /** The phone grid (columns and rows swapped in landscape), or the large-screen grid in either orientation. */
    fun grid(s: FlexSettings, w: WindowDp): Grid = when {
        sizeClass(w) == SizeClass.LARGE -> Grid(s.largeCols, s.largeRows)
        w.widthDp > w.heightDp -> Grid(s.rows, s.cols)
        else -> Grid(s.cols, s.rows)
    }

    /**
     * After the grid changed: the new page holding the first app of the page the user was on, the last page if that
     * app is gone, and 0 when the old page was empty.
     */
    fun keepPlace(oldPages: List<List<AppKey>>, oldPage: Int, newPages: List<List<AppKey>>): Int {
        val first = oldPages.getOrNull(oldPage)?.firstOrNull() ?: return 0
        val found = newPages.indexOfFirst { first in it }
        return if (found >= 0) found else newPages.lastIndex.coerceAtLeast(0)
    }

    /** Phones stay portrait unless the user allows rotation; large screens follow the device (Android 16 requires it). */
    fun lockPortrait(s: FlexSettings, w: WindowDp): Boolean = sizeClass(w) == SizeClass.PHONE && !s.rotateOnPhone
}
