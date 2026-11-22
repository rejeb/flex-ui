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

package io.github.rejeb.flexui.panel

import android.app.NotificationManager
import android.content.ContextWrapper
import android.content.Intent
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import io.github.rejeb.flexui.FlexApplication
import io.github.rejeb.flexui.core.home.PanelSide
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.PanelLayout
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.notify.ListenerState
import io.github.rejeb.flexui.panel.system.QuickToggle
import io.github.rejeb.flexui.panel.system.RingerControl
import io.github.rejeb.flexui.panel.system.addBackCamera
import io.github.rejeb.flexui.panel.system.announceNetwork
import io.github.rejeb.flexui.panel.system.app
import io.github.rejeb.flexui.panel.system.cameraManager
import io.github.rejeb.flexui.panel.system.cr
import io.github.rejeb.flexui.panel.system.notificationManager
import io.github.rejeb.flexui.panel.system.setCanWrite
import io.github.rejeb.flexui.panel.system.setDndAccess
import io.github.rejeb.flexui.panel.system.setBluetooth
import io.github.rejeb.flexui.panel.system.setHasMobileData
import io.github.rejeb.flexui.panel.system.setInternet
import io.github.rejeb.flexui.panel.system.setMobileData
import io.github.rejeb.flexui.panel.system.setNfc
import io.github.rejeb.flexui.panel.system.setNfcOn
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import android.content.ContentResolver
import io.github.rejeb.flexui.panel.system.WorkProfile
import io.github.rejeb.flexui.panel.system.GlobalActions
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.math.abs

// A usual phone (360 × 800 dp): all tiles' four rows fit under the header and sliders. Robolectric's default 470 dp
// leaves the third row below the panel, where a tap can't reach (the sideways pager is the nearest scroll).
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
open class TogglesSectionTest {
    @get:Rule val compose = createComposeRule()
    private var shown by mutableStateOf<Pair<HomeUiState, PanelSide?>?>(null)
    private val own = listOf(QuickToggle.FLASHLIGHT, QuickToggle.DND, QuickToggle.AUTO_ROTATE, QuickToggle.AUTO_SYNC, QuickToggle.STAY_AWAKE)
    /** What the sections started through the context they see, as the overlay's PanelOverlay.uiContext would. */
    private val viaPanel = mutableListOf<String?>()
    private var onAllTiles by mutableStateOf(true)
    /** The panel closing and the actions run, in order. */
    private val events = mutableListOf<String>()

    /** The panel on a phone with these accesses and this hardware. */
    @Suppress("DEPRECATION")
    private fun toggles(
        canWrite: Boolean = true, dnd: Boolean = true, flash: Boolean = true, nfc: Boolean = true, wifi: Boolean = true,
        autoBrightness: Boolean = false, brightness: Int = 64, layout: PanelLayout = PanelLayout.TILES, side: PanelSide? = null,
        ringerMode: Int = AudioManager.RINGER_MODE_NORMAL, ringer: RingerControl? = null,
        bluetooth: Boolean = true, nfcOn: Boolean = true, mobileData: Boolean = true, hasMobileData: Boolean = true,
        workProfile: WorkProfile? = null, globalActions: GlobalActions? = null,
        // All tiles (the second slide) by default: every tile is there, in pages; false for the first slide's short row.
        allTiles: Boolean = true,
    ) {
        val state = HomeUiState(settings = FlexSettings(panelLayout = layout), tokens = Styles.tokens(Style.PHONE, false), listener = ListenerState.CONNECTED)
        onAllTiles = allTiles
        if (shown != null) { shown = state to side; compose.waitForIdle(); return }
        if (flash) addBackCamera("0")
        setNfc(nfc); setCanWrite(canWrite); setDndAccess(dnd)
        setBluetooth(bluetooth); if (nfc) setNfcOn(nfcOn); setHasMobileData(hasMobileData); setMobileData(mobileData); setInternet(mobileData)
        app.getSystemService(WifiManager::class.java).isWifiEnabled = wifi
        audio.ringerMode = ringerMode
        Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, if (autoBrightness) 1 else 0)
        Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, brightness)
        (app as FlexApplication).graph = FakeAppGraph(ringer = ringer, workProfile = workProfile, globalActions = globalActions)
        shown = state to side
        compose.setContent {
            val base = LocalContext.current
            val panelContext = remember(base) {
                object : ContextWrapper(base) {
                    override fun startActivity(intent: Intent) { viaPanel += intent.action; super.startActivity(intent) }
                }
            }
            CompositionLocalProvider(LocalContext provides panelContext) {
                shown?.let { (st, sd) -> FlexTheme(st.tokens) { PanelHost(st, sd, HomeActions(onClosePanel = { events += "close" }), allTiles = onAllTiles) } }
            }
        }
        compose.waitForIdle()
    }
    private fun opened() = shadowOf(app).nextStartedActivity?.action
    private fun toggle(t: QuickToggle) = compose.onNodeWithTag("toggle-$t")
    private fun hold(t: QuickToggle) = toggle(t).performScrollTo().performTouchInput { longClick() }
    private val audio get() = app.getSystemService(AudioManager::class.java)

    // No "opens Android" sign on any toggle, in any layout: press and hold is how settings open.
    @Test fun noToggleCarriesASign() = listOf(PanelLayout.TILES to null, PanelLayout.LIST to null, PanelLayout.SPLIT to null).forEach { (layout, side) ->
        toggles(layout = layout, side = side)
        QuickToggle.entries.forEach { compose.onNodeWithTag("opensAndroid-$it", useUnmergedTree = true).assertDoesNotExist() }
    }
    // The panel over other apps steps away only for screens started through its own context: Android's sheet and
    // settings screens must go that way, or they open behind the panel.
    @Test fun androidScreensStartThroughThePanel() {
        toggles(); compose.onNodeWithText("Wi-Fi").performClick(); hold(QuickToggle.WIFI)
        assertEquals(listOf(Settings.Panel.ACTION_WIFI, Settings.ACTION_WIFI_SETTINGS), viaPanel)
    }
    @Test fun opensAndroidTogglesTellTalkBack() {
        toggles(); assertEquals("Open in Android", toggle(QuickToggle.WIFI).fetchSemanticsNode().config[SemanticsActions.OnClick].label)
    }
    @Test fun holdingTellsTalkBackItOpensSettings() {
        toggles(); assertEquals("Open settings", toggle(QuickToggle.WIFI).fetchSemanticsNode().config[SemanticsActions.OnLongClick].label)
    }
    @Test fun holdingWifiOpensItsSettings() { toggles(); hold(QuickToggle.WIFI); assertEquals(Settings.ACTION_WIFI_SETTINGS, opened()) }
    @Test fun holdingInListOpensSettingsToo() {
        toggles(layout = PanelLayout.LIST, allTiles = false); hold(QuickToggle.MOBILE_DATA); assertEquals(Settings.ACTION_DATA_ROAMING_SETTINGS, opened())
    }
    // Flex UI's own toggles keep a plain tap: holding them opens nothing.
    @Test fun ownTogglesHaveNoHold() { toggles(); own.forEach { assertNull(it.name, toggle(it).fetchSemanticsNode().config.getOrNull(SemanticsActions.OnLongClick)) } }

    @Test fun volumeTapSwitchesSoundAndVibrate() {
        toggles(); toggle(QuickToggle.VOLUME).assertIsOn()
        compose.onNodeWithText("Volume").performScrollTo().performClick(); assertEquals(AudioManager.RINGER_MODE_VIBRATE, audio.ringerMode); toggle(QuickToggle.VOLUME).assertIsOff()
        compose.onNodeWithText("Volume").performScrollTo().performClick(); assertEquals(AudioManager.RINGER_MODE_NORMAL, audio.ringerMode); toggle(QuickToggle.VOLUME).assertIsOn()
    }
    @Test fun volumeInVibrateShowsOff() { toggles(ringerMode = AudioManager.RINGER_MODE_VIBRATE); toggle(QuickToggle.VOLUME).assertIsOff() }
    @Test fun holdingVolumeOpensSoundSettings() { toggles(); hold(QuickToggle.VOLUME); assertEquals(Settings.ACTION_SOUND_SETTINGS, opened()) }
    // Android refuses (leaving silent needs Do Not Disturb access): its volume sheet opens instead.
    @Test fun refusedVolumeOpensTheSheet() {
        toggles(ringer = object : RingerControl { override fun on() = false; override fun toggle() = false })
        compose.onNodeWithText("Volume").performScrollTo().performClick(); assertEquals(Settings.Panel.ACTION_VOLUME, opened()); assertEquals(listOf(Settings.Panel.ACTION_VOLUME), viaPanel)
    }

    @Test fun autoRotateWithoutAccessOpensGrant() {
        toggles(canWrite = false); compose.onNodeWithText("Auto-rotate").performClick(); assertEquals(Settings.ACTION_MANAGE_WRITE_SETTINGS, opened())
    }
    @Test fun autoRotateWithAccessSwitchesIt() {
        Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0); toggles(); toggle(QuickToggle.AUTO_ROTATE).assertIsOff()
        compose.onNodeWithText("Auto-rotate").performClick(); assertEquals(1, Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION)); toggle(QuickToggle.AUTO_ROTATE).assertIsOn()
    }
    @Test fun dndWithoutAccessOpensGrant() {
        toggles(dnd = false); compose.onNodeWithText("Do not disturb").performClick(); assertEquals(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, opened())
    }
    @Test fun dndWithAccessSwitchesIt() {
        toggles(); compose.onNodeWithText("Do not disturb").performClick()
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, notificationManager.currentInterruptionFilter); toggle(QuickToggle.DND).assertIsOn()
    }
    @Test fun flashlightSwitchesTheTorch() {
        toggles(); compose.onNodeWithText("Flashlight").performClick(); assertTrue(shadowOf(cameraManager).getTorchMode("0")); toggle(QuickToggle.FLASHLIGHT).assertIsOn()
    }
    @Test fun noFlashNoFlashlight() { toggles(flash = false); toggle(QuickToggle.FLASHLIGHT).assertDoesNotExist() }
    @Test fun noNfcNoNfcToggle() { toggles(nfc = false); toggle(QuickToggle.NFC).assertDoesNotExist() }
    // A tablet without a SIM: no mobile data tile.
    @Test fun noMobileDataNoTile() { toggles(hasMobileData = false); toggle(QuickToggle.MOBILE_DATA).assertDoesNotExist() }
    // On Wi-Fi with mobile data switched off, the tile is off (owner, 2026-12-06).
    @Test fun mobileDataOffOnWifiSaysOff() {
        toggles(mobileData = false); setInternet(true); announceNetwork(); shadowOf(android.os.Looper.getMainLooper()).idle(); compose.waitForIdle()
        assertEquals("Off", stateOf(QuickToggle.MOBILE_DATA))
    }
    @Test fun wifiShowsItsStateAndOpensThePanel() {
        toggles(wifi = true); assertEquals("On", toggle(QuickToggle.WIFI).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
        compose.onNodeWithText("Wi-Fi").performClick(); assertEquals(Settings.Panel.ACTION_WIFI, opened())
    }
    @Test fun wifiOffSaysOff() { toggles(wifi = false); assertEquals("Off", toggle(QuickToggle.WIFI).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)) }
    private fun stateOf(t: QuickToggle) = toggle(t).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
    // Each tile Android keeps shows whether it is on, as Wi-Fi does (the tile lights up; TalkBack says On / Off).
    @Test fun bluetoothInternetAndNfcShowTheirState() {
        toggles(bluetooth = true, mobileData = true, nfcOn = true)
        listOf(QuickToggle.BLUETOOTH, QuickToggle.MOBILE_DATA, QuickToggle.NFC).forEach { assertEquals(it.name, "On", stateOf(it)) }
        // List's short row: the first six (NFC is on all tiles only).
        toggles(layout = PanelLayout.LIST, allTiles = false)
        listOf(QuickToggle.BLUETOOTH, QuickToggle.MOBILE_DATA).forEach { assertEquals("${it.name} in List", "On", stateOf(it)) }
    }
    @Test fun bluetoothInternetAndNfcOffSayOff() {
        toggles(bluetooth = false, mobileData = false, nfcOn = false)
        listOf(QuickToggle.BLUETOOTH, QuickToggle.MOBILE_DATA, QuickToggle.NFC).forEach { assertEquals(it.name, "Off", stateOf(it)) }
    }
    @Test fun bluetoothOpensItsSettings() { toggles(); compose.onNodeWithText("Bluetooth").performClick(); assertEquals(Settings.ACTION_BLUETOOTH_SETTINGS, opened()) }
    // Switched in Android's sheet while the panel shows: the tiles follow at once.
    private fun shownTags() = compose.onAllNodes(SemanticsMatcher("a tile") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("toggle-") == true })
        .fetchSemanticsNodes().map { it.config[SemanticsProperties.TestTag].removePrefix("toggle-") }
    // The prototype's order (owner, 2026-12-06: the whole list); the first six make the short row.
    @Test fun tilesFollowTheGlobalOrder() {
        toggles()
        assertEquals(
            listOf(
                "WIFI", "MOBILE_DATA", "BLUETOOTH", "FLASHLIGHT", "DND", "AUTO_ROTATE", "AIRPLANE", "BATTERY_SAVER", "LOCATION",
                "DARK_THEME", "VOLUME", "NFC", "HOTSPOT", "NIGHT_LIGHT", "DATA_SAVER", "AUTO_SYNC", "STAY_AWAKE", "CAST", "LIVE_CAPTION",
            ),
            shownTags(),
        )
    }
    @Test fun airplaneLightsUpWhenOn() {
        Settings.Global.putInt(cr, Settings.Global.AIRPLANE_MODE_ON, 1); toggles(); assertEquals("On", stateOf(QuickToggle.AIRPLANE))
    }
    @Test fun tappingAirplaneOpensItsSettings() {
        toggles(); toggle(QuickToggle.AIRPLANE).performClick(); assertEquals(listOf(Settings.ACTION_AIRPLANE_MODE_SETTINGS), viaPanel)
    }
    // Android lets no app read these: never On, never Off (List's short row never reaches them).
    @Test fun blindTilesSayNothing() {
        toggles(); listOf(QuickToggle.HOTSPOT, QuickToggle.NIGHT_LIGHT, QuickToggle.CAST, QuickToggle.LIVE_CAPTION).forEach { assertNull(it.name, stateOf(it)) }
        compose.onNode(hasTestTag("toggle-HOTSPOT") and hasAnyDescendant(hasText("Off")), useUnmergedTree = true).assertDoesNotExist()
    }
    @Test fun tilesFollowAirplaneChanges() {
        Settings.Global.putInt(cr, Settings.Global.AIRPLANE_MODE_ON, 0); toggles(); assertEquals("Off", stateOf(QuickToggle.AIRPLANE))
        Settings.Global.putInt(cr, Settings.Global.AIRPLANE_MODE_ON, 1); app.sendBroadcast(Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED))
        shadowOf(android.os.Looper.getMainLooper()).idle(); compose.waitForIdle()
        assertEquals("On", stateOf(QuickToggle.AIRPLANE))
    }
    // ---- Flex UI's own: Auto-sync, Stay awake, Work apps ----
    private fun tap(t: QuickToggle) { toggle(t).performScrollTo().performClick(); compose.waitForIdle() }
    @Test fun autoSyncSwitches() {
        ContentResolver.setMasterSyncAutomatically(false); toggles(); tap(QuickToggle.AUTO_SYNC)
        assertTrue(ContentResolver.getMasterSyncAutomatically())
    }
    @Test fun stayAwakeWithoutAccessOpensTheAccessScreen() {
        toggles(canWrite = false); tap(QuickToggle.STAY_AWAKE); assertEquals(Settings.ACTION_MANAGE_WRITE_SETTINGS, opened())
    }
    @Test fun stayAwakeSwitches() {
        Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 60_000); toggles(); tap(QuickToggle.STAY_AWAKE)
        assertEquals(1_800_000, Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT))
        tap(QuickToggle.STAY_AWAKE); assertEquals(60_000, Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT))
    }
    private class FakeWork(var refuses: Boolean = false, var on: Boolean = true) : WorkProfile {
        var presentReads = 0
        override val present: Boolean get() { presentReads++; return true }
        override fun on() = on
        override fun set(on: Boolean): Boolean { if (refuses) return false; this.on = on; return true }
    }
    // Which tiles show is read when the panel opens, on resume and when Android reports a change, not on each redraw.
    @Test fun tilesShownAreNotReadAgainOnEachRedraw() {
        val work = FakeWork(); toggles(workProfile = work); val opened = work.presentReads
        repeat(3) { tap(QuickToggle.AUTO_SYNC); tap(QuickToggle.WORK_APPS) }
        assertEquals(opened, work.presentReads)
    }
    @Test fun noWorkAppsWithoutAProfile() { toggles(); toggle(QuickToggle.WORK_APPS).assertDoesNotExist() }
    @Test fun workAppsWithAProfileHasNoHold() {
        toggles(workProfile = FakeWork()); assertNull(toggle(QuickToggle.WORK_APPS).fetchSemanticsNode().config.getOrNull(SemanticsActions.OnLongClick))
    }
    @Test fun workAppsPauses() { val w = FakeWork(); toggles(workProfile = w); tap(QuickToggle.WORK_APPS); assertFalse(w.on) }
    // Over another app Android may refuse the pause: its Accounts screen (the work profile's switch) instead.
    @Test fun refusedWorkAppsOpensAccounts() {
        toggles(workProfile = FakeWork(refuses = true)); tap(QuickToggle.WORK_APPS)
        assertEquals(listOf(Settings.ACTION_SYNC_SETTINGS), viaPanel)
    }
    // ---- Screenshot, Lock screen, Power menu: with "Open from any app" only ----
    private inner class FakeActions(val on: Boolean = true) : GlobalActions {
        override fun available() = on
        override fun perform(t: QuickToggle) { events += t.name }
    }
    private val actionTiles = listOf(QuickToggle.SCREENSHOT, QuickToggle.LOCK_SCREEN, QuickToggle.POWER_MENU)
    @Test fun noActionTilesWithoutAnyApp() { toggles(globalActions = FakeActions(on = false)); actionTiles.forEach { toggle(it).assertDoesNotExist() } }
    @Test fun actionTilesWithAnyApp() { toggles(globalActions = FakeActions()); actionTiles.forEach { toggle(it).assertExists() } }
    @Test fun screenshotClosesThePanelThenActs() {
        toggles(globalActions = FakeActions()); tap(QuickToggle.SCREENSHOT); assertEquals(listOf("close", "SCREENSHOT"), events)
    }
    @Test fun actionTilesHaveNoHoldAndNoState() {
        toggles(globalActions = FakeActions())
        actionTiles.forEach {
            val c = toggle(it).fetchSemanticsNode().config
            assertNull(it.name, c.getOrNull(SemanticsActions.OnLongClick)); assertNull(it.name, c.getOrNull(SemanticsProperties.StateDescription))
            assertNull(it.name, c.getOrNull(SemanticsProperties.ToggleableState))
        }
    }
    @Test fun tilesFollowChangesWhileShown() {
        toggles(bluetooth = false, mobileData = false); assertEquals("Off", stateOf(QuickToggle.BLUETOOTH)); assertEquals("Off", stateOf(QuickToggle.MOBILE_DATA))
        setBluetooth(true); app.sendBroadcast(Intent(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED))
        setMobileData(true); setInternet(true); announceNetwork()
        shadowOf(android.os.Looper.getMainLooper()).idle(); compose.waitForIdle()
        assertEquals("On", stateOf(QuickToggle.BLUETOOTH)); assertEquals("On", stateOf(QuickToggle.MOBILE_DATA))
    }
    @Test fun everyLayoutShowsTheToggles() = listOf(
        PanelLayout.TILES to null, PanelLayout.LIST to null, PanelLayout.SPLIT to null, PanelLayout.SIDES to PanelSide.RIGHT,
    ).forEach { (layout, side) ->
        // The first slide: the first six and All tiles, whatever the layout.
        toggles(layout = layout, side = side, allTiles = false)
        QuickToggle.entries.take(6).forEach { toggle(it).assertExists() }; toggle(QuickToggle.AIRPLANE).assertDoesNotExist()
        compose.onNodeWithTag("allTilesButton").assertExists()
    }
    @Test fun allTilesHasEveryTile() {
        // Work apps only with a work profile, the actions only with "Open from any app" (this phone has neither).
        val hidden = setOf(QuickToggle.WORK_APPS, QuickToggle.SCREENSHOT, QuickToggle.LOCK_SCREEN, QuickToggle.POWER_MENU)
        toggles(); QuickToggle.entries.filter { it !in hidden }.forEach { toggle(it).assertExists() }
    }
    private fun widthOf(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.width
    @Test fun listShowsOneRowPerToggleAndTilesShowTiles() {
        toggles(layout = PanelLayout.LIST, allTiles = false); assertTrue(widthOf("toggle-WIFI") > widthOf("section-TOGGLES") * 0.8f)
        toggles(layout = PanelLayout.TILES, allTiles = false); assertTrue(widthOf("toggle-WIFI") < widthOf("section-TOGGLES") * 0.3f)
    }
    @Test fun sidesRightShowsIconsOnly() {
        toggles(layout = PanelLayout.SIDES, side = PanelSide.RIGHT, allTiles = false); compose.onNodeWithContentDescription("Wi-Fi").assertExists(); compose.onNodeWithText("Wi-Fi").assertDoesNotExist()
    }
    // Split and Two sides show icons only: TalkBack still hears each name.
    @Test fun iconOnlyTogglesKeepTheirNames() {
        toggles(layout = PanelLayout.SPLIT, allTiles = false); compose.onNodeWithContentDescription("Flashlight").assertExists(); compose.onNodeWithText("Flashlight").assertDoesNotExist()
    }

    @Test fun brightnessWithoutAccessOffersAllow() {
        toggles(canWrite = false); compose.onNodeWithText("Allow").performScrollTo().performClick(); assertEquals(Settings.ACTION_MANAGE_WRITE_SETTINGS, opened())
    }
    @Test fun brightnessSliderShowsAndWrites() {
        toggles(brightness = 64)
        val shown = compose.onNodeWithTag("brightness").fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current
        assertTrue("slider at $shown", abs(shown - 0.5f) < 0.02f)
        compose.onNodeWithTag("brightness").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(0.25f) }
        assertEquals(16, Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS))
    }
    @Test fun movingTheSliderTurnsAutoOff() {
        toggles(autoBrightness = true); compose.onNodeWithTag("brightness").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(0.5f) }
        assertEquals(Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL, Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE))
    }
    @Test fun autoSwitchesAutoBrightness() {
        toggles(); compose.onNodeWithText("Auto").performScrollTo().performClick()
        assertEquals(Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC, Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE))
    }
}

@Config(qualifiers = "sw840dp-w840dp-h1200dp")
class TogglesSectionTabletTest : TogglesSectionTest()

@Config(qualifiers = "sw840dp-w1200dp-h840dp-land")
class TogglesSectionTabletLandscapeTest : TogglesSectionTest()
