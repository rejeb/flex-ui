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

package io.github.rejeb.flexui.home

import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.asCoroutineDispatcher
import io.github.rejeb.flexui.core.style.TonalPalette
import io.github.rejeb.flexui.core.home.WindowDp
import io.github.rejeb.flexui.core.apps.AppCategory
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.core.apps.BottomRowApp
import io.github.rejeb.flexui.core.settings.PanelLayout
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.Layers
import io.github.rejeb.flexui.core.home.PanelSide
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.home.Swipe
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.privacy.installGemini
import io.github.rejeb.flexui.privacy.disableGemini
import io.github.rejeb.flexui.fakes.fakeEntries
import io.github.rejeb.flexui.core.settings.AssistantStep
import io.github.rejeb.flexui.core.privacy.AssistantStatus
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.fakes.fakeKey
import io.github.rejeb.flexui.notify.ListenerState
import io.github.rejeb.flexui.notify.setNotificationAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.robolectric.RuntimeEnvironment
import io.github.rejeb.flexui.privacy.AssistantProbe
import io.github.rejeb.flexui.apps.DefaultApps
import io.github.rejeb.flexui.AppGraph
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.MutableStateFlow
import io.github.rejeb.flexui.core.notify.NotificationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun pagesFollowSettingsAndCatalogue() = runTest {
        val g = FakeAppGraph(apps = 30, settings = FlexSettings(cols = 4, rows = 5))
        assertEquals(2, HomeViewModel(g, io = Dispatchers.Unconfined).state.first { it.pages.isNotEmpty() }.pages.size)
    }

    private fun entry(i: Int, label: String, installedAt: Long) = AppEntry(fakeKey(i), label, AppCategory.OTHER, installedAt, null)

    // No layout yet: every app, oldest installed first, and that layout is saved; a later install goes at the end.
    @Test fun firstLayoutIsOldestFirst() = runTest {
        val g = FakeAppGraph()
        g.catalog.value = listOf(entry(0, "Maps", 3), entry(1, "Clock", 1), entry(2, "Phone", 2))
        val vm = HomeViewModel(g, io = Dispatchers.Unconfined)
        assertEquals(listOf(1, 2, 0).map(::fakeKey), vm.state.first { it.pages.flatten().size == 3 }.pages.flatten().map { it?.key })
        assertEquals(listOf(1, 2, 0).map(::fakeKey), g.store.state.value.layout)
        g.catalog.value = g.catalog.value + entry(3, "Alarm", 9)
        assertEquals(listOf(1, 2, 0, 3).map(::fakeKey), vm.state.first { it.pages.flatten().size == 4 }.pages.flatten().map { it?.key })
    }

    // Uninstalled: its cell stays, empty; nothing slides into it, and the saved layout keeps its key.
    @Test fun uninstalledAppLeavesItsCellEmpty() = runTest {
        val layout = listOf(0, 1, 2).map(::fakeKey)
        val g = FakeAppGraph(labels = listOf("A", "B", "C"), settings = FlexSettings(layout = layout))
        val vm = HomeViewModel(g, io = Dispatchers.Unconfined)
        g.catalog.value = g.catalog.value.filter { it.key != fakeKey(1) }
        assertEquals(listOf(fakeKey(0), null, fakeKey(2)), vm.state.value.pages.flatten().map { it?.key })
        assertEquals(layout, g.store.state.value.layout)
    }

    // Every cold start begins with no apps listed yet: no layout is placed from that.
    @Test fun noLayoutWrittenFromAnEmptyCatalogue() = runTest {
        val layout = listOf(fakeKey(1), null, fakeKey(0))
        val g = FakeAppGraph(settings = FlexSettings(layout = layout))
        g.catalog.value = emptyList()
        HomeViewModel(g, io = Dispatchers.Unconfined)
        assertEquals(layout, g.store.state.value.layout)
    }

    @Test fun arrangeIconsClosesTheGapsKeepingTheOrder() = runTest {
        val g = FakeAppGraph(labels = listOf("A", "B", "C"), settings = FlexSettings(layout = listOf(fakeKey(2), null, fakeKey(0), fakeKey(9), fakeKey(1))))
        val vm = HomeViewModel(g, io = Dispatchers.Unconfined)
        vm.push(Layer.HomeMenu(0f, 0f)); vm.arrangeIcons()
        assertEquals(listOf(2, 0, 1).map(::fakeKey), g.store.state.value.layout); assertEquals(Layers(), vm.state.value.layers)
    }

    // Closing settings over the home screen closes every settings screen at once (large screens stack two), on the same page.
    @Test fun closeSettingsClosesEverySettingsScreen() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 30, settings = FlexSettings(cols = 4, rows = 5)), io = Dispatchers.Unconfined)
        vm.state.first { it.pages.size == 2 }
        vm.setPage(1); vm.push(Layer.Settings(SettingsScreen.MAIN)); vm.push(Layer.Settings(SettingsScreen.THEME))
        vm.closeSettings()
        assertEquals(Layers(), vm.state.value.layers); assertEquals(1, vm.state.value.page)
    }

    @Test fun onHomePressedResets() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 30, settings = FlexSettings(cols = 4, rows = 5)), io = Dispatchers.Unconfined)
        vm.state.first { it.pages.size == 2 }
        vm.push(Layer.Search); vm.setPage(1); assertEquals(1, vm.state.value.page)
        vm.onHomePressed(); assertEquals(Layers(), vm.state.value.layers); assertEquals(0, vm.state.value.page)
    }

    // The bottom row: the phone's default apps in a fixed order, the ones it lacks left out, all of them off the pages.
    @Test fun bottomRowHoldsThePhonesDefaultApps() = runTest {
        val g = FakeAppGraph(apps = 6, defaults = mapOf(BottomRowApp.CAMERA to fakeKey(0), BottomRowApp.PHONE to fakeKey(2), BottomRowApp.CONTACTS to fakeKey(3)))
        val s = HomeViewModel(g, io = Dispatchers.Unconfined).state.first { it.dock.isNotEmpty() }
        assertEquals(listOf(fakeKey(2), fakeKey(0)), s.dock.map { it.key }) // contacts: large screens only
        assertEquals(listOf(1, 3, 4, 5).map(::fakeKey), s.pages.flatten().map { it?.key })
    }
    @Test fun largeScreensHoldSixAndFoldingKeepsFour() = runTest {
        val g = FakeAppGraph(apps = 8, defaults = BottomRowApp.entries.mapIndexed { i, a -> a to fakeKey(i) }.toMap())
        val vm = HomeViewModel(g, WindowDp(1280, 800, 800), io = Dispatchers.Unconfined)
        assertEquals((0..5).map(::fakeKey), vm.state.first { it.dock.isNotEmpty() }.dock.map { it.key })
        vm.onWindowChanged(HomeViewModel.PORTRAIT_PHONE)
        val folded = vm.state.first { it.dock.size == 4 }
        assertEquals(listOf(0, 1, 2, 5).map(::fakeKey), folded.dock.map { it.key }) // phone, messages, browser, camera
        // Contacts and mail leave the row: they had no cell, so they go after the last app, like new apps.
        assertEquals(listOf(6, 7, 3, 4).map(::fakeKey), folded.pages.flatten().map { it?.key })
    }
    // A default app changed in Android's settings shows on return; one installed later joins the row.
    @Test fun bottomRowFollowsTheDefaultApps() = runTest {
        val g = FakeAppGraph(apps = 4, defaults = mapOf(BottomRowApp.BROWSER to fakeKey(1)))
        val vm = HomeViewModel(g, io = Dispatchers.Unconfined)
        vm.state.first { it.dock.isNotEmpty() }
        g.defaults = mapOf(BottomRowApp.BROWSER to fakeKey(3)); vm.onResume()
        assertEquals(listOf(fakeKey(3)), vm.state.first { s -> s.dock.firstOrNull()?.key == fakeKey(3) }.dock.map { it.key })
        g.defaults = mapOf(BottomRowApp.BROWSER to fakeKey(3), BottomRowApp.CAMERA to fakeKey(5)); g.catalog.value = fakeEntries(6)
        assertEquals(listOf(fakeKey(3), fakeKey(5)), vm.state.first { it.dock.size == 2 }.dock.map { it.key })
    }
    @Test fun aDefaultAppNotInstalledIsLeftOut() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 3, defaults = mapOf(BottomRowApp.PHONE to fakeKey(9))), io = Dispatchers.Unconfined)
        assertTrue(vm.state.first { it.pages.isNotEmpty() }.dock.isEmpty())
    }

    // A theme picked in settings restyles the open home screen at once.
    @Test fun aNewThemeRestylesTheHome() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 3), io = Dispatchers.Unconfined)
        assertEquals(Style.PHONE, vm.state.first { it.pages.isNotEmpty() }.tokens.style)
        vm.updateSettings { it.copy(style = Style.BOARD) }
        assertEquals(Styles.tokens(Style.BOARD, false), vm.state.first { it.tokens.style == Style.BOARD }.tokens)
    }

    @Test fun newAppsAndSettingsShowUp() = runTest {
        val g = FakeAppGraph(apps = 3); val vm = HomeViewModel(g, io = Dispatchers.Unconfined)
        vm.state.first { it.pages.flatten().size == 3 }
        g.catalog.value = g.catalog.value + io.github.rejeb.flexui.fakes.fakeEntries(4).last()
        vm.state.first { it.pages.flatten().size == 4 }
        g.settings.update { it.copy(panelLayout = PanelLayout.SIDES) }
        assertEquals(PanelLayout.SIDES, vm.state.first { it.settings.panelLayout == PanelLayout.SIDES }.settings.panelLayout)
    }

    @Test fun pageStaysInRangeWhenAppsGo() = runTest {
        val g = FakeAppGraph(apps = 30, settings = FlexSettings(cols = 4, rows = 5)); val vm = HomeViewModel(g, io = Dispatchers.Unconfined)
        vm.state.first { it.pages.size == 2 }; vm.setPage(1)
        // The second page's apps uninstalled: their cells were the last ones, so that page goes.
        val firstPage = vm.state.value.pages[0].mapNotNull { it?.key }.toSet()
        g.catalog.value = g.catalog.value.filter { it.key in firstPage }
        assertEquals(0, vm.state.first { it.pages.size == 1 }.page)
        vm.setPage(7); assertEquals(0, vm.state.value.page)
    }

    @Test fun phoneLookPicksDarkTokens() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 1), io = Dispatchers.Unconfined); vm.state.first { it.pages.isNotEmpty() }
        assertFalse(vm.state.value.tokens.dark); vm.onPhoneLook(dark = true)
        // The look reaches the state through combine, which may hand over later (it yields): wait for it.
        assertTrue(vm.state.first { it.tokens.dark }.tokens.dark)
    }

    // An action tile (Screenshot, Lock screen, Power menu): the whole panel goes first.
    // A timer, a download or navigation updates its ongoing notification every second, screen off too: badges,
    // previews and cards don't change, so they aren't worked out again.
    @Test fun ongoingUpdatesDontRecountBadges() = runTest {
        fun item(key: String, text: String, ongoing: Boolean = false) = NotificationItem(key, "app.$key", 0, key, text, 0, ongoing, false, false)
        val items = MutableStateFlow(listOf(item("chat", "hi"), item("timer", "0:01", ongoing = true)))
        val seen = mutableListOf<List<NotificationItem>>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { listedNotifications(items).toList(seen) }
        items.value = listOf(item("chat", "hi"), item("timer", "0:02", ongoing = true))
        // An update moves its notification to the end of the list.
        items.value = listOf(item("chat", "hi"), item("timer", "0:03", ongoing = true)).reversed()
        assertEquals(listOf(listOf(item("chat", "hi"))), seen)
        items.value = listOf(item("chat", "hello"))
        assertEquals(2, seen.size)
        job.cancel()
    }
    // Over other apps only the panel shows: each pull-down skips the home's own work (its pages, the bottom row's
    // default apps, new apps' places, the "No assistant" check) and doesn't wait for it to show the user's look.
    @Test fun panelOverAppsSkipsTheHomesOwnWork() = runTest {
        var defaultsRead = 0; var assistantRead = 0
        val stored = FlexSettings(noAssistant = true, style = Style.INK)
        val fake = FakeAppGraph(apps = 30, settings = stored)
        val g = object : AppGraph by fake {
            override val defaultApps = DefaultApps { defaultsRead++; emptyMap() }
            override val assistant = AssistantProbe(RuntimeEnvironment.getApplication()) { assistantRead++; null }
        }
        val vm = HomeViewModel(g, io = Dispatchers.Unconfined, forPanel = true); vm.onResume()
        assertEquals(0, defaultsRead); assertEquals(0, assistantRead)
        val s = vm.state.value
        assertEquals(Style.INK, s.settings.style); assertEquals(Style.INK, s.tokens.style); assertEquals(30, s.apps.size)
        assertTrue(s.pages.isEmpty()); assertEquals(stored.layout, fake.settings.settings.first().layout)
    }
    @Test fun homeStillDoesItsOwnWork() = runTest {
        var defaultsRead = 0
        val fake = FakeAppGraph(apps = 30)
        val g = object : AppGraph by fake { override val defaultApps = DefaultApps { defaultsRead++; emptyMap() } }
        val vm = HomeViewModel(g, io = Dispatchers.Unconfined); vm.onResume()
        assertTrue(defaultsRead > 0); assertTrue(vm.state.value.pages.isNotEmpty())
        assertTrue(fake.settings.settings.first().layout != FlexSettings().layout)
    }

    @Test fun backFromAllTilesKeepsThePanel() = runTest {
        val vm = HomeViewModel(FakeAppGraph(), io = Dispatchers.Unconfined)
        vm.onSwipe(Swipe.Down(PanelSide.RIGHT)); vm.showAllTiles(); assertEquals(Layer.Panel(PanelSide.RIGHT, allTiles = true), vm.state.value.layers.top)
        vm.pop(); assertEquals(Layer.Panel(PanelSide.RIGHT), vm.state.value.layers.top)
    }
    @Test fun closePanelClosesAllOfIt() = runTest {
        val vm = HomeViewModel(FakeAppGraph(), io = Dispatchers.Unconfined)
        vm.onSwipe(Swipe.Down(null)); vm.showAllTiles(); vm.closePanel(); assertEquals(null, vm.state.value.layers.top)
    }
    @Test fun swipesOpenLayersAndTurnPages() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 30, settings = FlexSettings(cols = 4, rows = 5)), io = Dispatchers.Unconfined); vm.state.first { it.pages.size == 2 }
        vm.onSwipe(Swipe.Up); assertEquals(Layer.Search, vm.state.value.layers.top); vm.pop()
        vm.onSwipe(Swipe.Down(PanelSide.RIGHT)); assertEquals(Layer.Panel(PanelSide.RIGHT), vm.state.value.layers.top); vm.pop()
        vm.onSwipe(Swipe.Left); assertEquals(1, vm.state.value.page); vm.onSwipe(Swipe.Left); assertEquals(1, vm.state.value.page)
        vm.onSwipe(Swipe.Right); assertEquals(0, vm.state.value.page)
    }

    // No app drawer: a swipe up opens app search.
    @Test fun swipeUpOpensSearch() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 3), io = Dispatchers.Unconfined); vm.state.first { it.pages.isNotEmpty() }
        vm.onSwipe(Swipe.Up); assertEquals(Layer.Search, vm.state.value.layers.top)
    }

    // Gestures are for the bare home screen: with search open, a swipe doesn't stack a panel on it.
    @Test fun swipesIgnoredWhileALayerIsOpen() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 30, settings = FlexSettings(cols = 4, rows = 5)), io = Dispatchers.Unconfined); vm.state.first { it.pages.size == 2 }
        vm.push(Layer.Search); vm.onSwipe(Swipe.Down(null)); vm.onSwipe(Swipe.Left)
        assertEquals(Layers(listOf(Layer.Search)), vm.state.value.layers); assertEquals(0, vm.state.value.page)
    }

    // A long press beside an app opens settings, not its popup; moving the finger then drags nothing.
    @Test fun dragStartsOnlyFromTheAppsPopup() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 3), io = Dispatchers.Unconfined); vm.state.first { it.pages.isNotEmpty() }
        vm.push(Layer.Settings(SettingsScreen.MAIN)); assertFalse(vm.startDrag(fakeKey(1)))
        vm.pop(); vm.openPopup(fakeKey(1)); assertTrue(vm.startDrag(fakeKey(1))); assertEquals(Layers(), vm.state.value.layers)
    }

    // Access granted in Android's settings shows when the user comes back to the home screen.
    @Test fun resumeLooksAtNotificationAccess() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 1), io = Dispatchers.Unconfined); vm.state.first { it.pages.isNotEmpty() }
        assertEquals(ListenerState.NO_ACCESS, vm.state.value.listener)
        setNotificationAccess(true); vm.onResume(); assertEquals(ListenerState.CONNECTED, vm.state.first { it.listener != ListenerState.NO_ACCESS }.listener)
    }

    // Search lists every app A to Z.
    @Test fun appsAreListedAToZ() = runTest {
        val g = FakeAppGraph(labels = listOf("b", "C", "a"))
        assertEquals(listOf("a", "b", "C"), HomeViewModel(g, io = Dispatchers.Unconfined).state.first { it.pages.isNotEmpty() }.apps.map { it.label })
    }

    @Test fun launchClosesTheLayers() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 2), io = Dispatchers.Unconfined); vm.push(Layer.Search); vm.launch(fakeKey(1)); assertEquals(Layers(), vm.state.value.layers)
    }

    @Test fun launchGoesThroughTheLauncher() = runTest {
        val g = FakeAppGraph(apps = 2); HomeViewModel(g, io = Dispatchers.Unconfined).launch(fakeKey(1)); assertEquals(listOf(fakeKey(1)), g.launched)
    }

    // No assistant: Flex UI looks at the phone at start, on every return and when apps change. These run its reads
    // inline (io = Unconfined): on an IO thread they would race the test changing Robolectric's package manager.
    private fun HomeViewModel.geminiDone() = state.value.assistant?.steps?.first { it.step == AssistantStep.GEMINI_OFF }?.done
    @Test fun assistantStatusReachesTheState() = runTest {
        val vm = HomeViewModel(FakeAppGraph(settings = FlexSettings(noAssistant = true)), io = Dispatchers.Unconfined)
        val a = vm.state.first { it.assistant != null }.assistant!!
        assertEquals(AssistantStatus.State.PENDING, a.state); assertEquals(true, vm.geminiDone())
    }
    @Test fun doneChecksAreRemembered() = runTest {
        // Looked at inline (io = Unconfined): the check, and its saving, are over when the ViewModel is made.
        val g = FakeAppGraph(settings = FlexSettings(noAssistant = true)); HomeViewModel(g, io = Dispatchers.Unconfined)
        assertEquals(setOf(AssistantStep.GEMINI_OFF), g.store.state.value.assistantSeenDone)
    }
    // Switched off with a check already read: nothing more is remembered.
    @Test fun nothingRememberedWhileOff() = runTest {
        val g = FakeAppGraph(settings = FlexSettings(noAssistant = true)); val vm = HomeViewModel(g, io = Dispatchers.Unconfined)
        vm.updateSettings { it.copy(noAssistant = false, assistantSeenDone = emptySet()) }
        assertEquals(AssistantStatus.State.OFF, vm.state.value.assistant?.state); assertEquals(emptySet<AssistantStep>(), g.store.state.value.assistantSeenDone)
    }
    // Off, Flex UI doesn't look at the phone at all (no reads for people who don't use it).
    @Test fun offDoesNotLook() = runTest {
        val vm = HomeViewModel(FakeAppGraph(apps = 2, settings = FlexSettings(noAssistant = false)), io = Dispatchers.Unconfined)
        vm.onResume(); assertNull(vm.state.value.assistant)
    }
    @Test fun switchingOnLooks() = runTest {
        val vm = HomeViewModel(FakeAppGraph(settings = FlexSettings(noAssistant = false)), io = Dispatchers.Unconfined)
        vm.updateSettings { it.copy(noAssistant = true) }; assertEquals(AssistantStatus.State.PENDING, vm.state.value.assistant?.state)
    }
    @Test fun returningRechecksGemini() = runTest {
        installGemini(); val vm = HomeViewModel(FakeAppGraph(settings = FlexSettings(noAssistant = true)), io = Dispatchers.Unconfined)
        vm.state.first { it.assistant != null }; assertEquals(false, vm.geminiDone())
        disableGemini(); vm.onResume(); vm.state.first { it.assistant?.steps?.first { s -> s.step == AssistantStep.GEMINI_OFF }?.done == true }
    }
    @Test fun appChangesRecheckGemini() = runTest {
        installGemini(); val g = FakeAppGraph(apps = 2, settings = FlexSettings(noAssistant = true)); val vm = HomeViewModel(g, io = Dispatchers.Unconfined)
        vm.state.first { it.assistant != null }; disableGemini(); g.catalog.value = fakeEntries(3)
        vm.state.first { it.assistant?.steps?.first { s -> s.step == AssistantStep.GEMINI_OFF }?.done == true }
    }
    @Test fun geminiBackIsBroken() = runTest {
        installGemini(); val vm = HomeViewModel(FakeAppGraph(settings = FlexSettings(noAssistant = true, assistantSeenDone = setOf(AssistantStep.GEMINI_OFF))), io = Dispatchers.Unconfined)
        assertEquals(AssistantStatus.State.BROKEN, vm.state.first { it.assistant != null }.assistant!!.state)
    }

    // ---- the line under the time ----

    @Test fun infoFollowsSettingsOrder() = runTest {
        val source = io.github.rejeb.flexui.fakes.FakeInfoSource(listOf(
            io.github.rejeb.flexui.core.info.InfoValue(io.github.rejeb.flexui.core.info.InfoItem.BATTERY, "84%"),
            io.github.rejeb.flexui.core.info.InfoValue(io.github.rejeb.flexui.core.info.InfoItem.ALARM, "07:00"),
        ))
        val g = FakeAppGraph(apps = 3, settings = FlexSettings(info = listOf(io.github.rejeb.flexui.core.info.InfoItem.ALARM, io.github.rejeb.flexui.core.info.InfoItem.BATTERY)), info = source)
        val vm = HomeViewModel(g, io = Dispatchers.Unconfined)
        vm.setVisible(true)
        assertEquals(listOf("07:00", "84%"), vm.state.first { it.info.size == 2 }.info.map { it.text })
    }

    // Phone state is read only while the home screen shows.
    @Test fun infoIsReadOnlyWhileVisible() = runTest {
        val source = io.github.rejeb.flexui.fakes.FakeInfoSource()
        val vm = HomeViewModel(FakeAppGraph(apps = 3, info = source), io = Dispatchers.Unconfined)
        vm.state.first { it.pages.isNotEmpty() }
        assertEquals(0, source.collecting)
        vm.setVisible(true); assertEquals(1, source.collecting)
        vm.setVisible(false); assertEquals(0, source.collecting)
    }

    // An access granted in Android's dialog (the home screen only pauses): the line looks again on return.
    @Test fun infoLooksAgainOnResume() = runTest {
        val source = io.github.rejeb.flexui.fakes.FakeInfoSource()
        val vm = HomeViewModel(FakeAppGraph(apps = 3, info = source), io = Dispatchers.Unconfined)
        vm.state.first { it.pages.isNotEmpty() }
        vm.setVisible(true); assertEquals(1, source.starts)
        vm.onResume(); assertEquals(2, source.starts); assertEquals(1, source.collecting)
    }

    // ---- Tonal: the wallpaper's main colour, read on each return ----
    @Test fun tonalTakesTheWallpapersColour() = runTest {
        val seed = 0xFF00AA00.toInt()
        val g = FakeAppGraph(apps = 1, settings = FlexSettings(style = Style.TONAL)).also { it.wallpaper.colors = listOf(seed) }
        val vm = HomeViewModel(g, io = Dispatchers.Unconfined)
        vm.onPhoneLook(dark = false)
        assertEquals(Styles.tokens(Style.TONAL, false, seed), vm.state.first { it.tokens.accent == TonalPalette.from(seed, false).accent }.tokens)
    }
    @Test fun darkModeReachesTonal() = runTest {
        val seed = 0xFF00AA00.toInt()
        val g = FakeAppGraph(apps = 1, settings = FlexSettings(style = Style.TONAL)).also { it.wallpaper.colors = listOf(seed) }
        val vm = HomeViewModel(g, io = Dispatchers.Unconfined)
        vm.onPhoneLook(dark = true)
        assertEquals(Styles.tokens(Style.TONAL, true, seed), vm.state.first { it.tokens.dark }.tokens)
    }

    // The wallpaper's colours are a binder call: read off the main thread on each return, and still applied (deferred
    // minor, plan 2).
    @Test fun wallpaperColoursReadOffTheMainThread() = runTest {
        val seed = 0xFF00AA00.toInt()
        val g = FakeAppGraph(apps = 1, settings = FlexSettings(style = Style.TONAL)).also { it.wallpaper.colors = listOf(seed) }
        val pool = java.util.concurrent.Executors.newSingleThreadExecutor { Thread(it, "flex-io") }
        try {
            val vm = HomeViewModel(g, io = pool.asCoroutineDispatcher())
            vm.onPhoneLook(dark = false)
            withContext(Dispatchers.Default) { withTimeout(5_000) { vm.state.first { it.tokens.accent == TonalPalette.from(seed, false).accent } } }
            // Debug builds name a coroutine's thread "flex-io @coroutine#N".
            assertEquals(listOf("flex-io"), g.wallpaper.threads.map { it.substringBefore(" @") }.distinct())
        } finally { pool.shutdown() }
    }
}
