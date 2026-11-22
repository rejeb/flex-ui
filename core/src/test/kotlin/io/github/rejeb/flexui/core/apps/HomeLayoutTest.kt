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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.text.Collator
import java.util.Locale

class HomeLayoutTest {
    private val byName = Collator.getInstance(Locale.ENGLISH)
    private fun key(l: String) = AppKey.of("p.$l", "p.$l.Main", 0)
    /** Keys by letter; "_" is an empty cell. */
    private fun cells(vararg l: String): List<AppKey?> = l.map { if (it == "_") null else key(it) }
    private fun app(l: String, at: Long = 0) = AppEntry(key(l), l, AppCategory.OTHER, at, null)

    @Test fun firstLayoutIsOldestFirstByNameOnTies() = assertEquals(
        cells("A", "B", "C"),
        HomeLayout.placeNew(emptyList(), listOf(app("C", 2), app("A", 1), app("B", 1), app("D", 0)), setOf(key("D")), byName),
    )

    @Test fun placeNewGoesAfterTheLastOccupiedCell() = assertEquals(
        cells("A", "_", "B", "Y", "X"),
        HomeLayout.placeNew(cells("A", "_", "B", "_", "_"), listOf(app("A"), app("B"), app("X", 5), app("Y", 3)), emptySet(), byName),
    )

    // Uninstalled then installed again: it goes back to its own cell, nothing new is placed.
    @Test fun placeNewSkipsKeysAlreadyInTheLayout() {
        val layout = cells("A", "GONE", "B")
        assertSame(layout, HomeLayout.placeNew(layout, listOf(app("A"), app("GONE"), app("B")), emptySet(), byName))
    }

    @Test fun cellsHideUninstalledAndDocked() = assertEquals(
        cells("A", "_", "B"),
        HomeLayout.cells(cells("A", "GONE", "B", "D"), setOf(key("A"), key("B"), key("D")), setOf(key("D"))),
    )

    @Test fun moveToAnEmptyCell() = assertEquals(cells("_", "B", "A", "C"), HomeLayout.move(cells("A", "B", "_", "C"), key("A"), 2))

    @Test fun moveOntoAnAppShiftsUpToTheFirstGap() =
        assertEquals(cells("D", "A", "B", "C", "_"), HomeLayout.move(cells("A", "B", "C", "_", "D"), key("D"), 0))

    @Test fun moveOntoAnAppShiftsAndAbsorbsItsOwnOldCell() = assertEquals(cells("C", "A", "B"), HomeLayout.move(cells("A", "B", "C"), key("C"), 0))

    // Dragged later: the apps between shift back into its old cell.
    @Test fun moveForwardShiftsTheAppsBetweenBack() = assertEquals(cells("B", "C", "A"), HomeLayout.move(cells("A", "B", "C"), key("A"), 2))
    // ...only back to the nearest empty cell before the drop: A, past that gap, stays.
    @Test fun moveForwardStopsAtTheNearestGap() =
        assertEquals(cells("_", "A", "C", "D", "B"), HomeLayout.move(cells("B", "A", "_", "C", "D"), key("B"), 4))

    @Test fun movePastTheEnd() = assertEquals(cells("_", "B", "_", "_", "A"), HomeLayout.move(cells("A", "B"), key("A"), 4))

    // Apps past the first empty cell after the drop don't move.
    @Test fun appsPastTheGapStay() =
        assertEquals(cells("X", "A", "_", "B"), HomeLayout.move(cells("A", "_", "_", "B", "X"), key("X"), 0).let { it.take(4) })

    // Dropped on an app: the two trade cells, nothing else moves.
    @Test fun swapOntoAnAppTradesCells() = assertEquals(cells("C", "B", "A", "D"), HomeLayout.swap(cells("A", "B", "C", "D"), key("A"), 2))
    @Test fun swapOntoAnEmptyCellMovesIn() = assertEquals(cells("_", "B", "A"), HomeLayout.swap(cells("A", "B", "_"), key("A"), 2))
    @Test fun swapPastTheEnd() = assertEquals(cells("_", "B", "_", "A"), HomeLayout.swap(cells("A", "B"), key("A"), 3))
    @Test fun swapOntoItselfChangesNothing() = assertEquals(cells("A", "B"), HomeLayout.swap(cells("A", "B"), key("A"), 0))

    // Dropped between two apps (gap g is between cell g-1 and cell g): it lands there, the others shift.
    @Test fun insertLaterLandsBetween() = assertEquals(cells("B", "C", "A", "D"), HomeLayout.insert(cells("A", "B", "C", "D"), key("A"), 3))
    @Test fun insertEarlierLandsBetween() = assertEquals(cells("A", "D", "B", "C"), HomeLayout.insert(cells("A", "B", "C", "D"), key("D"), 1))
    @Test fun insertAtTheStart() = assertEquals(cells("C", "A", "B"), HomeLayout.insert(cells("A", "B", "C"), key("C"), 0))
    @Test fun insertNextToItselfChangesNothing() {
        assertEquals(cells("A", "B", "C"), HomeLayout.insert(cells("A", "B", "C"), key("B"), 1))
        assertEquals(cells("A", "B", "C"), HomeLayout.insert(cells("A", "B", "C"), key("B"), 2))
    }

    @Test fun arrangeClosesGapsKeepsOrder() = assertEquals(
        cells("C", "A", "B"),
        HomeLayout.arrange(cells("C", "_", "A", "GONE", "B"), setOf(key("A"), key("B"), key("C")), emptySet()),
    )
}
