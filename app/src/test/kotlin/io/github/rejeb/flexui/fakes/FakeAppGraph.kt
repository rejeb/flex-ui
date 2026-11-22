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

import io.github.rejeb.flexui.core.apps.BottomRowApp
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import androidx.datastore.core.DataStore
import io.github.rejeb.flexui.AppGraph
import io.github.rejeb.flexui.apps.AppCatalog
import io.github.rejeb.flexui.apps.AppLauncher
import io.github.rejeb.flexui.apps.DefaultApps
import io.github.rejeb.flexui.apps.IconRepository
import io.github.rejeb.flexui.core.apps.AppCategory
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.setup.SetupMemory
import io.github.rejeb.flexui.setup.SetupStore
import io.github.rejeb.flexui.privacy.AssistantProbe
import io.github.rejeb.flexui.settings.SettingsRepository
import io.github.rejeb.flexui.notify.NotificationRepository
import io.github.rejeb.flexui.panel.system.AndroidPanels
import io.github.rejeb.flexui.panel.system.CameraTorch
import io.github.rejeb.flexui.panel.system.DndControl
import io.github.rejeb.flexui.panel.system.SystemDndControl
import io.github.rejeb.flexui.panel.system.SystemSettings
import io.github.rejeb.flexui.panel.system.SystemSettingsControl
import io.github.rejeb.flexui.panel.system.Torch
import io.github.rejeb.flexui.panel.system.RingerControl
import io.github.rejeb.flexui.panel.system.SystemVolume
import io.github.rejeb.flexui.panel.system.VolumeControl
import io.github.rejeb.flexui.panel.system.SystemRinger
import io.github.rejeb.flexui.panel.system.AutoSyncControl
import io.github.rejeb.flexui.panel.system.GlobalActions
import io.github.rejeb.flexui.panel.system.ServiceGlobalActions
import io.github.rejeb.flexui.panel.system.PhoneModes
import io.github.rejeb.flexui.panel.system.StayAwake
import io.github.rejeb.flexui.panel.system.SystemAutoSync
import io.github.rejeb.flexui.panel.system.SystemWorkProfile
import io.github.rejeb.flexui.panel.system.WorkProfile
import io.github.rejeb.flexui.panel.system.Radios
import io.github.rejeb.flexui.panel.system.CalendarSource
import io.github.rejeb.flexui.panel.system.MediaSource
import io.github.rejeb.flexui.panel.system.ProviderCalendarSource
import io.github.rejeb.flexui.panel.system.SessionMediaSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.robolectric.RuntimeEnvironment

fun fakeKey(i: Int): AppKey = AppKey.of("app$i", "app$i.Main", 0)

/** "App 0", "App 1", ... in the personal profile. */
fun fakeEntries(n: Int): List<AppEntry> = fakeEntries((0 until n).map { "App $it" })

/** Apps with these names, keyed like [fakeKey] in order. */
fun fakeEntries(labels: List<String>): List<AppEntry> = labels.mapIndexed { i, l -> AppEntry(fakeKey(i), l, AppCategory.OTHER, 0, null) }

/** Settings in memory. */
class FakeSettingsStore(initial: FlexSettings) : DataStore<FlexSettings> {
    val state = MutableStateFlow(initial)
    override val data = state
    override suspend fun updateData(transform: suspend (t: FlexSettings) -> FlexSettings): FlexSettings =
        transform(state.value).also { state.value = it }
}

/**
 * The app graph with fakes: [apps] made-up apps (or apps named [labels]), settings in memory, launches recorded.
 * [defaults] are the phone's default apps the bottom row holds; tests change them to play a new default app.
 * [setup] starts as a finished setup and [access] with every permission on, so screens stay clear of the walkthrough.
 */
class FakeAppGraph(
    apps: Int = 0,
    settings: FlexSettings = FlexSettings(),
    labels: List<String> = emptyList(),
    var defaults: Map<BottomRowApp, AppKey> = emptyMap(),
    launcher: AppLauncher? = null,
    media: MediaSource? = null,
    calendar: CalendarSource? = null,
    info: FakeInfoSource = FakeInfoSource(),
    setup: SetupMemory = SetupMemory(setupDone = true, setupOffered = true),
    access: FakeAccessReader = FakeAccessReader(),
    ringer: RingerControl? = null,
    volume: VolumeControl? = null,
    workProfile: WorkProfile? = null,
    globalActions: GlobalActions? = null,
) : AppGraph {
    val store = FakeSettingsStore(settings)
    val setupStore = FakeSetupStore(setup)
    override val access: FakeAccessReader = access
    override val setup = SetupStore(setupStore)
    override val setupNotifier = FakeSetupNotifier()
    val catalog = MutableStateFlow(if (labels.isEmpty()) fakeEntries(apps) else fakeEntries(labels))
    val launched = mutableListOf<AppKey>()

    override val settings = SettingsRepository(store)
    override val apps = object : AppCatalog { override val apps: StateFlow<List<AppEntry>> = catalog }
    override val icons = IconRepository(RuntimeEnvironment.getApplication(), source = { null }, worker = Dispatchers.Unconfined)
    override val defaultApps = DefaultApps { defaults }
    /** Runs the notification repository's waits; advance it to let the 10 s reconnect wait pass. */
    val notifyScheduler = TestCoroutineScheduler()
    override val notifications = NotificationRepository(RuntimeEnvironment.getApplication(), CoroutineScope(StandardTestDispatcher(notifyScheduler)))
    // Android's own controls, on Robolectric's shadows: tests set cameras, accesses and settings there.
    override val torch: Torch = CameraTorch(RuntimeEnvironment.getApplication())
    override val systemSettings: SystemSettingsControl = SystemSettings(RuntimeEnvironment.getApplication())
    override val dnd: DndControl = SystemDndControl(RuntimeEnvironment.getApplication())
    override val androidPanels = AndroidPanels(RuntimeEnvironment.getApplication())
    override val radios = Radios(RuntimeEnvironment.getApplication())
    override val modes = PhoneModes(RuntimeEnvironment.getApplication())
    override val autoSync: AutoSyncControl = SystemAutoSync()
    override val stayAwake = StayAwake(RuntimeEnvironment.getApplication())
    override val workProfile: WorkProfile = workProfile ?: SystemWorkProfile(RuntimeEnvironment.getApplication())
    override val globalActions: GlobalActions = globalActions ?: ServiceGlobalActions()
    override val ringer: RingerControl = ringer ?: SystemRinger(RuntimeEnvironment.getApplication())
    override val volume: VolumeControl = volume ?: SystemVolume(RuntimeEnvironment.getApplication())
    override val media: MediaSource = media ?: SessionMediaSource(RuntimeEnvironment.getApplication())
    override val calendar: CalendarSource = calendar ?: ProviderCalendarSource(RuntimeEnvironment.getApplication())
    // Gemini and the assistant setting on Robolectric's shadows (see privacy/PrivacyTestSupport).
    override val assistant = AssistantProbe(RuntimeEnvironment.getApplication())
    override val wallpaper = FakeFlexWallpaper()
    override val panelAccess = FakePanelAccess()
    override val info: FakeInfoSource = info
    override val launcher = launcher ?: object : AppLauncher {
        override fun launch(key: AppKey, bounds: Rect?) { launched += key }
        override fun appInfo(key: AppKey) = Unit
        override fun uninstall(key: AppKey) = Unit
        override fun shortcuts(key: AppKey) = emptyList<ShortcutInfo>()
        override fun startShortcut(s: ShortcutInfo) = Unit
    }
}

/** ViewModels run on Dispatchers.Main: in tests, run it straight away. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(private val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
