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
import org.junit.Assert.assertEquals
import org.junit.Test

class LayersTest {
    private val k = AppKey.of("com.x", "com.x.Main", 0)

    @Test fun pushPopAndTop() {
        val l = Layers().push(Layer.Search).push(Layer.Popup(k))
        assertEquals(Layer.Popup(k), l.top); assertEquals(Layer.Search, l.pop().top)
    }

    @Test fun popOnEmptyStaysEmpty() = assertEquals(Layers(), Layers().pop())

    // The second slide (owner, 2026-12-06): Back goes to the first slide first, then closes the panel.
    @Test fun popTurnsAllTilesBackFirst() {
        val all = Layers().push(Layer.Panel(null)).showAllTiles()
        assertEquals(Layer.Panel(null, allTiles = true), all.top)
        assertEquals(Layers().push(Layer.Panel(null)), all.pop())
        assertEquals(Layers(), all.pop().pop())
    }
    @Test fun showAllTilesOnlyOnThePanel() {
        assertEquals(Layers().push(Layer.Search), Layers().push(Layer.Search).showAllTiles())
        assertEquals(Layers(), Layers().showAllTiles())
    }

    @Test fun settingsClearsTransientLayers() = assertEquals(
        listOf(Layer.Settings(SettingsScreen.MAIN)),
        Layers().push(Layer.Panel(null)).push(Layer.Popup(k)).push(Layer.Settings(SettingsScreen.MAIN)).stack,
    )

    // The home menu's Theme and Home settings: the menu goes, so Back from settings lands on the home screen.
    @Test fun settingsClosesTheHomeMenu() = assertEquals(
        listOf(Layer.Settings(SettingsScreen.THEME)),
        Layers().push(Layer.HomeMenu(10f, 20f)).push(Layer.Settings(SettingsScreen.THEME)).stack,
    )

    @Test fun settingsScreensStackOnEachOther() = assertEquals(
        listOf(Layer.Settings(SettingsScreen.MAIN), Layer.Settings(SettingsScreen.PANEL)),
        Layers().push(Layer.Settings(SettingsScreen.MAIN)).push(Layer.Search).push(Layer.Settings(SettingsScreen.PANEL)).stack,
    )

    @Test fun homeClearsEverything() = assertEquals(Layers(), Layers().push(Layer.Search).push(Layer.Settings(SettingsScreen.PANEL)).home())

    @Test fun subScreensOpenFromTheirScreen() {
        assertEquals(SettingsScreen.HOME, SettingsScreen.INFO.openedFrom)
        assertEquals(SettingsScreen.THEME, SettingsScreen.ICONS.openedFrom)
        assertEquals(SettingsScreen.entries - SettingsScreen.INFO - SettingsScreen.ICONS, SettingsScreen.entries.filter { it.openedFrom == SettingsScreen.MAIN })
    }

    @Test fun phoneShowsBackOnEverySubScreen() =
        assertEquals(SettingsScreen.entries - SettingsScreen.MAIN, SettingsScreen.entries.filter { it.showsBack(largeScreen = false) })

    // Large screens keep the list beside the open screen: only screens opened from another screen have a back arrow.
    @Test fun largeScreenShowsBackOnlyOnSubScreens() =
        assertEquals(listOf(SettingsScreen.INFO, SettingsScreen.ICONS), SettingsScreen.entries.filter { it.showsBack(largeScreen = true) })
}
