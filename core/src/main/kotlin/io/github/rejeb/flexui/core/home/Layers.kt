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

enum class PanelSide { LEFT, RIGHT }

/** Settings screens; [INFO] (the line under the time) opens from Home screen, not from the main list. */
enum class SettingsScreen { MAIN, HOME, PANEL, NOTIFICATIONS, PRIVACY, THEME, ABOUT, INFO, ICONS }

/**
 * The screen this one opens from: [SettingsScreen.HOME] for the line under the time, [SettingsScreen.THEME] for the
 * icons (their shape and style), the main list for the rest.
 */
val SettingsScreen.openedFrom: SettingsScreen
    get() = when (this) {
        SettingsScreen.INFO -> SettingsScreen.HOME
        SettingsScreen.ICONS -> SettingsScreen.THEME
        else -> SettingsScreen.MAIN
    }

/**
 * Whether the screen's title has a back arrow. On phones every screen but the main list; on large screens, where the
 * list stays beside the open screen, only screens opened from another screen.
 */
fun SettingsScreen.showsBack(largeScreen: Boolean): Boolean =
    if (largeScreen) openedFrom != SettingsScreen.MAIN else this != SettingsScreen.MAIN

/** Something open over the home screen. Back closes the top one; Home closes them all. */
sealed interface Layer {
    data object Search : Layer

    /**
     * [side] is null for one panel from the top, or the side it came from in the Two sides layout. [allTiles]: the
     * second slide, every tile in pages (owner, 2026-12-06).
     */
    data class Panel(val side: PanelSide?, val allTiles: Boolean = false) : Layer
    data class Popup(val key: AppKey) : Layer

    /** The long-press menu on empty home space, at ([x], [y]) in the window's pixels, where the finger was. */
    data class HomeMenu(val x: Float, val y: Float) : Layer
    data class Settings(val screen: SettingsScreen) : Layer
}

data class Layers(val stack: List<Layer> = emptyList()) {
    val top: Layer? get() = stack.lastOrNull()

    /** Opening settings first closes search, the panel and popups; earlier settings screens stay for Back. */
    fun push(layer: Layer): Layers =
        if (layer is Layer.Settings) Layers(stack.filterIsInstance<Layer.Settings>() + layer) else Layers(stack + layer)

    /** The top layer goes; a panel on all tiles goes back to its first slide instead. */
    fun pop(): Layers {
        val top = top
        return if (top is Layer.Panel && top.allTiles) Layers(stack.dropLast(1) + top.copy(allTiles = false)) else Layers(stack.dropLast(1))
    }

    /** The panel on top shows all tiles; anything else on top stays as it is. */
    fun showAllTiles(): Layers {
        val top = top
        return if (top is Layer.Panel) Layers(stack.dropLast(1) + top.copy(allTiles = true)) else this
    }

    fun home(): Layers = Layers()
}
