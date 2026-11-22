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

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AndroidPanelsTest {
    private fun opened() = shadowOf(app).nextStartedActivity

    @Test fun wifiOpensAndroidsPanel() { AndroidPanels(app).open(QuickToggle.WIFI, app); assertEquals(Settings.Panel.ACTION_WIFI, opened().action) }
    @Test fun eachTogglesPanel() {
        mapOf(
            QuickToggle.MOBILE_DATA to Settings.Panel.ACTION_INTERNET_CONNECTIVITY, QuickToggle.NFC to Settings.Panel.ACTION_NFC,
            QuickToggle.VOLUME to Settings.Panel.ACTION_VOLUME, QuickToggle.BLUETOOTH to Settings.ACTION_BLUETOOTH_SETTINGS,
        ).forEach { (t, action) -> AndroidPanels(app).open(t, app); assertEquals(t.name, action, opened().action) }
    }
    // Android keeps these (Flex UI only reads them); the blind ones it lets no app read at all.
    @Test fun kinds() {
        assertEquals(
            setOf(
                QuickToggle.WIFI, QuickToggle.MOBILE_DATA, QuickToggle.BLUETOOTH, QuickToggle.NFC, QuickToggle.AIRPLANE,
                QuickToggle.BATTERY_SAVER, QuickToggle.LOCATION, QuickToggle.DARK_THEME, QuickToggle.DATA_SAVER,
            ),
            QuickToggle.entries.filter { it.kind == TileKind.ANDROID }.toSet(),
        )
        assertEquals(
            setOf(QuickToggle.HOTSPOT, QuickToggle.NIGHT_LIGHT, QuickToggle.CAST, QuickToggle.LIVE_CAPTION),
            QuickToggle.entries.filter { it.kind == TileKind.BLIND }.toSet(),
        )
        assertEquals(QuickToggle.entries.filter { it.kind == TileKind.ANDROID || it.kind == TileKind.BLIND }, QuickToggle.entries.filter { it.opensAndroid })
    }
    // Where Android has no sheet, a tap opens the settings screen; the best one first (public fallbacks follow).
    @Test fun newScreens() {
        mapOf(
            QuickToggle.AIRPLANE to Settings.ACTION_AIRPLANE_MODE_SETTINGS, QuickToggle.BATTERY_SAVER to Settings.ACTION_BATTERY_SAVER_SETTINGS,
            QuickToggle.LOCATION to Settings.ACTION_LOCATION_SOURCE_SETTINGS, QuickToggle.DARK_THEME to "android.settings.DARK_THEME_SETTINGS",
            QuickToggle.HOTSPOT to "android.settings.TETHER_SETTINGS", QuickToggle.NIGHT_LIGHT to Settings.ACTION_NIGHT_DISPLAY_SETTINGS,
            QuickToggle.DATA_SAVER to Settings.ACTION_DATA_USAGE_SETTINGS, QuickToggle.CAST to Settings.ACTION_CAST_SETTINGS,
            QuickToggle.LIVE_CAPTION to Settings.ACTION_CAPTIONING_SETTINGS,
        ).forEach { (t, action) ->
            AndroidPanels(app).open(t, app); assertEquals("tap ${t.name}", action, opened().action)
            AndroidPanels(app).openSettings(t, app); assertEquals("hold ${t.name}", action, opened().action)
        }
    }
    // Makers that drop the screens outside the public SDK: Display, or Network & internet.
    @Test fun hiddenScreensFallBackToPublicOnes() {
        shadowOf(app).checkActivities(true)
        listOf(Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS).forEach {
            shadowOf(app.packageManager).addResolveInfoForIntent(Intent(it), ResolveInfo().apply { activityInfo = ActivityInfo().apply { packageName = "com.android.settings"; name = it } })
        }
        AndroidPanels(app).open(QuickToggle.DARK_THEME, app); assertEquals(Settings.ACTION_DISPLAY_SETTINGS, opened().action)
        AndroidPanels(app).open(QuickToggle.HOTSPOT, app); assertEquals(Settings.ACTION_WIRELESS_SETTINGS, opened().action)
    }
    // Press and hold: the full settings screen, not the small sheet.
    @Test fun eachTogglesSettingsScreen() {
        mapOf(
            QuickToggle.WIFI to Settings.ACTION_WIFI_SETTINGS, QuickToggle.MOBILE_DATA to Settings.ACTION_DATA_ROAMING_SETTINGS,
            QuickToggle.BLUETOOTH to Settings.ACTION_BLUETOOTH_SETTINGS, QuickToggle.NFC to Settings.ACTION_NFC_SETTINGS,
            QuickToggle.VOLUME to Settings.ACTION_SOUND_SETTINGS,
        ).forEach { (t, action) -> AndroidPanels(app).openSettings(t, app); assertEquals(t.name, action, opened().action) }
    }
    @Test fun flashlightDndAndRotateHaveNoSettingsScreen() = assertEquals(
        QuickToggle.entries.filter { it.opensAndroid || it == QuickToggle.VOLUME },
        QuickToggle.entries.filter { it.hasSettings },
    )
    // Some makers drop Android's panels: their full settings screen opens instead.
    @Test fun withoutThePanelTheSettingsScreenOpens() {
        shadowOf(app).checkActivities(true)
        shadowOf(app.packageManager).addResolveInfoForIntent(Intent(Settings.ACTION_WIFI_SETTINGS), ResolveInfo().apply { activityInfo = ActivityInfo().apply { packageName = "com.android.settings"; name = "Wifi" } })
        AndroidPanels(app).open(QuickToggle.WIFI, app); assertEquals(Settings.ACTION_WIFI_SETTINGS, opened().action)
    }
    @Test fun nfcOnlyWithNfc() { setNfc(false); assertFalse(AndroidPanels(app).hasNfc); setNfc(true); assertTrue(AndroidPanels(app).hasNfc) }
}
