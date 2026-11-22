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

package io.github.rejeb.flexui

import android.content.Context
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.dataStoreFile
import io.github.rejeb.flexui.apps.AppCatalog
import io.github.rejeb.flexui.apps.AndroidDefaultApps
import io.github.rejeb.flexui.apps.AppLauncher
import io.github.rejeb.flexui.apps.DefaultApps
import io.github.rejeb.flexui.apps.IconRepository
import io.github.rejeb.flexui.apps.LauncherAppsCatalog
import io.github.rejeb.flexui.apps.LauncherAppsLauncher
import io.github.rejeb.flexui.notify.NotificationRepository
import io.github.rejeb.flexui.panel.system.AndroidPanels
import io.github.rejeb.flexui.panel.system.CameraTorch
import io.github.rejeb.flexui.panel.system.DndControl
import io.github.rejeb.flexui.panel.system.SystemDndControl
import io.github.rejeb.flexui.panel.system.SystemSettings
import io.github.rejeb.flexui.panel.system.SystemSettingsControl
import io.github.rejeb.flexui.panel.system.Torch
import io.github.rejeb.flexui.panel.system.AutoSyncControl
import io.github.rejeb.flexui.panel.system.GlobalActions
import io.github.rejeb.flexui.panel.system.ServiceGlobalActions
import io.github.rejeb.flexui.panel.system.PhoneModes
import io.github.rejeb.flexui.panel.system.StayAwake
import io.github.rejeb.flexui.panel.system.SystemAutoSync
import io.github.rejeb.flexui.panel.system.SystemWorkProfile
import io.github.rejeb.flexui.panel.system.WorkProfile
import io.github.rejeb.flexui.panel.system.Radios
import io.github.rejeb.flexui.panel.system.RingerControl
import io.github.rejeb.flexui.panel.system.SystemRinger
import io.github.rejeb.flexui.panel.system.SystemVolume
import io.github.rejeb.flexui.panel.system.VolumeControl
import io.github.rejeb.flexui.panel.system.CalendarSource
import io.github.rejeb.flexui.panel.system.MediaSource
import io.github.rejeb.flexui.panel.system.ProviderCalendarSource
import io.github.rejeb.flexui.panel.system.SessionMediaSource
import io.github.rejeb.flexui.privacy.AssistantProbe
import io.github.rejeb.flexui.panel.everywhere.AndroidPanelAccess
import io.github.rejeb.flexui.panel.everywhere.PanelAccess
import io.github.rejeb.flexui.info.AndroidInfoSource
import io.github.rejeb.flexui.info.InfoSource
import io.github.rejeb.flexui.wallpaper.AndroidFlexWallpaper
import io.github.rejeb.flexui.wallpaper.FlexWallpaper
import io.github.rejeb.flexui.settings.FlexSettingsSerializer
import io.github.rejeb.flexui.settings.SettingsRepository
import io.github.rejeb.flexui.setup.AccessReader
import io.github.rejeb.flexui.setup.AndroidAccessReader
import io.github.rejeb.flexui.setup.AndroidSetupNotifier
import io.github.rejeb.flexui.setup.SetupMemorySerializer
import io.github.rejeb.flexui.setup.SetupNotifier
import io.github.rejeb.flexui.setup.SetupStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Everything screens need from the phone. Tests swap in a fake through [FlexApplication.graph]. */
interface AppGraph {
    val settings: SettingsRepository
    val apps: AppCatalog
    val icons: IconRepository
    val launcher: AppLauncher
    val defaultApps: DefaultApps
    val notifications: NotificationRepository
    val torch: Torch
    val systemSettings: SystemSettingsControl
    val dnd: DndControl
    val androidPanels: AndroidPanels
    val radios: Radios
    val modes: PhoneModes
    val autoSync: AutoSyncControl
    val stayAwake: StayAwake
    val workProfile: WorkProfile
    val globalActions: GlobalActions
    val ringer: RingerControl
    val volume: VolumeControl
    val media: MediaSource
    val calendar: CalendarSource
    val assistant: AssistantProbe
    val wallpaper: FlexWallpaper
    val info: InfoSource
    val panelAccess: PanelAccess
    /** The permissions the walkthrough asks for, read live. */
    val access: AccessReader
    /** What the setup check remembers (`setup.json`, never backed up). */
    val setup: SetupStore
    val setupNotifier: SetupNotifier
}

class DefaultAppGraph(context: Context) : AppGraph {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val settings: SettingsRepository by lazy {
        SettingsRepository(
            DataStoreFactory.create(FlexSettingsSerializer, scope = scope, produceFile = { app.dataStoreFile("flex_settings.json") }),
        )
    }

    override val icons: IconRepository by lazy { IconRepository(app) }

    override val apps: AppCatalog by lazy { LauncherAppsCatalog(app, scope, icons) }

    override val launcher: AppLauncher by lazy { LauncherAppsLauncher(app) }

    override val defaultApps: DefaultApps by lazy { AndroidDefaultApps(app) }

    override val notifications: NotificationRepository by lazy { NotificationRepository(app, scope) }

    override val torch: Torch by lazy { CameraTorch(app, scope) }
    override val systemSettings: SystemSettingsControl by lazy { SystemSettings(app) }
    override val dnd: DndControl by lazy { SystemDndControl(app) }
    override val androidPanels: AndroidPanels by lazy { AndroidPanels(app) }
    override val radios: Radios by lazy { Radios(app) }
    override val modes: PhoneModes by lazy { PhoneModes(app) }
    override val autoSync: AutoSyncControl by lazy { SystemAutoSync() }
    override val stayAwake: StayAwake by lazy { StayAwake(app) }
    override val workProfile: WorkProfile by lazy { SystemWorkProfile(app) }
    override val globalActions: GlobalActions by lazy { ServiceGlobalActions() }
    override val ringer: RingerControl by lazy { SystemRinger(app) }
    override val volume: VolumeControl by lazy { SystemVolume(app) }
    override val media: MediaSource by lazy { SessionMediaSource(app, scope) }
    override val calendar: CalendarSource by lazy { ProviderCalendarSource(app) }
    override val assistant: AssistantProbe by lazy { AssistantProbe(app) }
    override val wallpaper: FlexWallpaper by lazy { AndroidFlexWallpaper(app) }
    override val info: InfoSource by lazy { AndroidInfoSource(app, calendar, media, notifications) }
    override val panelAccess: PanelAccess by lazy { AndroidPanelAccess(app) }
    override val access: AccessReader by lazy { AndroidAccessReader(app, calendar, systemSettings, dnd, panelAccess, wallpaper) }
    override val setup: SetupStore by lazy {
        SetupStore(DataStoreFactory.create(SetupMemorySerializer, scope = scope, produceFile = { app.dataStoreFile("setup.json") }))
    }
    override val setupNotifier: SetupNotifier by lazy { AndroidSetupNotifier(app) }
}

val Context.appGraph: AppGraph
    get() = (applicationContext as FlexApplication).graph
