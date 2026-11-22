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

package io.github.rejeb.flexui.core.apps

import io.github.rejeb.flexui.core.settings.AppKey

/**
 * The home screen's one layout, the user's: a list of cells, `null` for an empty one. Cell `i` is page `i / size`,
 * position `i % size`, so a grid change reflows the same list, gaps included. Nothing here re-sorts: apps keep their
 * cell; an uninstalled or docked app's key keeps its cell (shown empty), so a reinstall or an undock puts it back.
 */
object HomeLayout {
    /**
     * The installed [apps] the layout doesn't hold and the bottom row ([dock]) doesn't show, oldest first, after the
     * last occupied cell; the first layout is this on an empty one. [layout] itself (same instance) when there are none.
     */
    fun placeNew(layout: List<AppKey?>, apps: List<AppEntry>, dock: Set<AppKey>, byName: Comparator<in String>): List<AppKey?> {
        val held = layout.filterNotNullTo(HashSet())
        val new = apps.filter { it.key !in held && it.key !in dock }
        if (new.isEmpty()) return layout
        return layout.dropLastWhile { it == null } + oldestFirst(new, byName).map { it.key }
    }

    /** What the cells show: a key not [installed], or in the [dock], is an empty cell; no empty cells at the end. */
    fun cells(layout: List<AppKey?>, installed: Set<AppKey>, dock: Set<AppKey>): List<AppKey?> =
        layout.map { k -> k?.takeIf { it in installed && it !in dock } }.dropLastWhile { it == null }

    /**
     * A drag: [key] leaves its cell, which becomes empty, and lands at [to]. An empty cell takes it straight in. On an
     * app, the apps between shift one cell toward the nearest empty cell on [key]'s side: back for a drag later, along
     * for a drag earlier (a new cell at the end if there is none). Apps past that empty cell stay. Past the end, it
     * lands at [to], with empty cells before it.
     */
    fun move(layout: List<AppKey?>, key: AppKey, to: Int): List<AppKey?> {
        val from = layout.indexOf(key)
        val cells = layout.map { if (it == key) null else it }.toMutableList()
        val at = to.coerceAtLeast(0)
        while (cells.size <= at) cells.add(null)
        if (cells[at] == null) {
            cells[at] = key
            return cells
        }
        if (from in 0 until at) {
            // Later: the apps after the nearest empty cell before the drop move back one; the old cell is such a gap.
            val gap = (at - 1 downTo from).first { cells[it] == null }
            for (i in gap until at) cells[i] = cells[i + 1]
            cells[at] = key
            return cells
        }
        // Earlier: carried along to the first empty cell after the drop.
        var carried: AppKey? = key
        var i = at
        while (carried != null) {
            if (i == cells.size) cells.add(null)
            val here = cells[i]
            cells[i] = carried
            carried = here
            i++
        }
        return cells
    }

    /**
     * Dropped on cell [to]: [key] and the app there trade cells, nothing else moves. An empty cell takes it in and
     * its old cell becomes empty; past the end, it lands at [to], with empty cells before it.
     */
    fun swap(layout: List<AppKey?>, key: AppKey, to: Int): List<AppKey?> {
        val from = layout.indexOf(key)
        val at = to.coerceAtLeast(0)
        val cells = layout.toMutableList()
        while (cells.size <= at) cells.add(null)
        val other = cells[at]
        cells[at] = key
        if (from >= 0 && from != at) cells[from] = other
        return cells
    }

    /**
     * Dropped between two cells, [gap] being the one between cell `gap - 1` and cell `gap`: [key] lands there and the
     * apps between shift (see [move]). Dragged later, the cell before the gap is where it lands, as the apps between
     * move back; dragged earlier, the cell after it.
     */
    fun insert(layout: List<AppKey?>, key: AppKey, gap: Int): List<AppKey?> {
        val from = layout.indexOf(key)
        return move(layout, key, if (from in 0 until gap) gap - 1 else gap)
    }

    /** Arrange icons: the apps the cells show, in their order, gaps closed. Hidden keys (uninstalled, docked) go. */
    fun arrange(layout: List<AppKey?>, installed: Set<AppKey>, dock: Set<AppKey>): List<AppKey?> =
        cells(layout, installed, dock).filterNotNull()

    /** Oldest installed first; installed together, by name. */
    fun oldestFirst(apps: List<AppEntry>, byName: Comparator<in String>): List<AppEntry> =
        apps.sortedWith(compareBy<AppEntry> { it.installedAt }.then(compareBy(byName) { it.label }))
}
