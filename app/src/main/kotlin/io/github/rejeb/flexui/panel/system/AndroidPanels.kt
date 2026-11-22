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

package io.github.rejeb.flexui.panel.system

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * The panel's tiles, in the order they show (the prototype's; owner, 2026-12-06: the whole list). The first six make
 * the first slide's short row.
 */
enum class QuickToggle(val kind: TileKind) {
    WIFI(TileKind.ANDROID), MOBILE_DATA(TileKind.ANDROID), BLUETOOTH(TileKind.ANDROID),
    FLASHLIGHT(TileKind.OWN), DND(TileKind.OWN), AUTO_ROTATE(TileKind.OWN),
    AIRPLANE(TileKind.ANDROID), BATTERY_SAVER(TileKind.ANDROID), LOCATION(TileKind.ANDROID), DARK_THEME(TileKind.ANDROID),
    VOLUME(TileKind.OWN), NFC(TileKind.ANDROID),
    HOTSPOT(TileKind.BLIND), NIGHT_LIGHT(TileKind.BLIND), DATA_SAVER(TileKind.ANDROID),
    AUTO_SYNC(TileKind.OWN), STAY_AWAKE(TileKind.OWN),
    CAST(TileKind.BLIND), LIVE_CAPTION(TileKind.BLIND),
    /** Only with a work profile. */
    WORK_APPS(TileKind.OWN),
    /** Only with "Open from any app" (Flex UI's accessibility service runs them). */
    SCREENSHOT(TileKind.ACTION), LOCK_SCREEN(TileKind.ACTION), POWER_MENU(TileKind.ACTION);

    /** Apps can't switch these: a tap opens Android's own small sheet, or its settings screen where it has none. */
    val opensAndroid: Boolean get() = kind == TileKind.ANDROID || kind == TileKind.BLIND

    /** Press and hold opens the tile's full settings screen. */
    val hasSettings: Boolean get() = opensAndroid || this == VOLUME
}

/** Who switches a tile, and whether Flex UI may read it. */
enum class TileKind {
    /** Flex UI switches it itself (some once an access is granted). */
    OWN,
    /** Android switches it; Flex UI reads whether it's on, so the tile lights up. */
    ANDROID,
    /** Android switches it and lets no app read it: the tile never lights up. */
    BLIND,
    /** Not a switch: Android does something once (the panel closes first). */
    ACTION,
}

/**
 * Opens Android's small sheets for the toggles apps can't switch, with each maker's full settings screen as a
 * fallback, and the full settings screens themselves for press and hold. They start [from] the caller's context:
 * the panel over other apps closes only for screens started through its own (PanelOverlay.uiContext).
 */
class AndroidPanels(context: Context) {
    private val app = context.applicationContext

    val hasNfc: Boolean get() = app.packageManager.hasSystemFeature(PackageManager.FEATURE_NFC)

    /** The small sheet (a tap), or the settings screen where the phone has no sheet. */
    fun open(t: QuickToggle, from: Context) {
        val screens = screensOf(t).ifEmpty { return }
        val sheet = when (t) {
            QuickToggle.WIFI -> Settings.Panel.ACTION_WIFI
            QuickToggle.MOBILE_DATA -> Settings.Panel.ACTION_INTERNET_CONNECTIVITY
            QuickToggle.NFC -> Settings.Panel.ACTION_NFC
            QuickToggle.VOLUME -> Settings.Panel.ACTION_VOLUME
            // Bluetooth has no panel; its state needs a runtime permission, so Flex UI shows none.
            else -> null
        }
        from.startFirst((listOfNotNull(sheet) + screens).map(::Intent))
    }

    /** The full settings screen (press and hold). */
    fun openSettings(t: QuickToggle, from: Context) {
        val screens = screensOf(t).ifEmpty { return }
        from.startFirst(screens.map(::Intent))
    }

    /**
     * The settings screens, best first: the next is tried where a maker dropped one. Two aren't in the public SDK
     * (Dark theme, Tethering); each has a public screen after it.
     */
    private fun screensOf(t: QuickToggle): List<String> = when (t) {
        QuickToggle.WIFI -> listOf(Settings.ACTION_WIFI_SETTINGS)
        // The mobile network screen (its Mobile data switch), else Network & internet.
        QuickToggle.MOBILE_DATA -> listOf(Settings.ACTION_DATA_ROAMING_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
        QuickToggle.BLUETOOTH -> listOf(Settings.ACTION_BLUETOOTH_SETTINGS)
        QuickToggle.NFC -> listOf(Settings.ACTION_NFC_SETTINGS)
        QuickToggle.VOLUME -> listOf(Settings.ACTION_SOUND_SETTINGS)
        QuickToggle.AIRPLANE -> listOf(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
        QuickToggle.BATTERY_SAVER -> listOf(Settings.ACTION_BATTERY_SAVER_SETTINGS)
        QuickToggle.LOCATION -> listOf(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
        QuickToggle.DARK_THEME -> listOf(DARK_THEME_SETTINGS, Settings.ACTION_DISPLAY_SETTINGS)
        QuickToggle.HOTSPOT -> listOf(TETHER_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
        QuickToggle.NIGHT_LIGHT -> listOf(Settings.ACTION_NIGHT_DISPLAY_SETTINGS, Settings.ACTION_DISPLAY_SETTINGS)
        QuickToggle.DATA_SAVER -> listOf(Settings.ACTION_DATA_USAGE_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
        QuickToggle.CAST -> listOf(Settings.ACTION_CAST_SETTINGS)
        QuickToggle.LIVE_CAPTION -> listOf(Settings.ACTION_CAPTIONING_SETTINGS, Settings.ACTION_ACCESSIBILITY_SETTINGS)
        // Only when Android refuses the pause (over another app): Accounts, where the work profile has its switch.
        QuickToggle.WORK_APPS -> listOf(Settings.ACTION_SYNC_SETTINGS)
        QuickToggle.FLASHLIGHT, QuickToggle.DND, QuickToggle.AUTO_ROTATE, QuickToggle.AUTO_SYNC, QuickToggle.STAY_AWAKE,
        QuickToggle.SCREENSHOT, QuickToggle.LOCK_SCREEN, QuickToggle.POWER_MENU -> emptyList()
    }

    private companion object {
        // Android 10+'s Dark theme screen and the Hotspot & tethering screen: Settings answers both, outside the public SDK.
        const val DARK_THEME_SETTINGS = "android.settings.DARK_THEME_SETTINGS"
        const val TETHER_SETTINGS = "android.settings.TETHER_SETTINGS"
    }
}

/** Starts the first of [intents] the phone can open, then Android's settings; false when none opens. */
internal fun Context.startFirst(intents: List<Intent>): Boolean {
    for (i in intents + Intent(Settings.ACTION_SETTINGS)) {
        if (this !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(i)
            return true
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }
    }
    return false
}
