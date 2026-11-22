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

package io.github.rejeb.flexui.settings

import io.github.rejeb.flexui.core.style.GlassTints
import io.github.rejeb.flexui.theme.settingsBars
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupRules
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.home.HomeRole
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.home.HomeViewModel
import io.github.rejeb.flexui.home.LocalIconRepository
import io.github.rejeb.flexui.home.isNight
import io.github.rejeb.flexui.home.toWindowDp
import io.github.rejeb.flexui.setup.actions
import io.github.rejeb.flexui.setup.SetupIntents
import io.github.rejeb.flexui.setup.SetupScreen
import io.github.rejeb.flexui.setup.SetupViewModel
import io.github.rejeb.flexui.setup.openAppInfo
import io.github.rejeb.flexui.setup.rememberAccessLauncher
import io.github.rejeb.flexui.theme.FlexTheme
import io.github.rejeb.flexui.theme.LocalFlexTokens
import io.github.rejeb.flexui.theme.boardGrid

/**
 * What the "Flex UI" icon in the app list opens: the settings, on the same data as the home screen. While Flex UI
 * isn't set up (and when the "needs a fix" notification is tapped) the walkthrough shows over them.
 */
class SettingsActivity : ComponentActivity() {
    private val role by lazy { HomeRole(this) }
    private var isDefault by mutableStateOf(false)
    // Internal so tests can wait for the settings to load.
    internal val viewModel: HomeViewModel by viewModels { HomeViewModel.factory(appGraph, resources.configuration.toWindowDp()) }
    internal val setupVm: SetupViewModel by viewModels { SetupViewModel.factory(appGraph) }

    /** The theme's light or dark for the bars (true = light icons): the phone's until the settings have loaded. */
    private var barsDark = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        barsDark = resources.configuration.isNight
        settingsBars { barsDark }
        isDefault = role.isDefault()
        setupVm.open(SetupIntents.isFix(intent))
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val walk by setupVm.walk.collectAsStateWithLifecycle()
            val decided by setupVm.decided.collectAsStateWithLifecycle()
            val close by setupVm.closeSettings.collectAsStateWithLifecycle()
            val window = LocalConfiguration.current.toWindowDp()
            LaunchedEffect(window) { viewModel.onWindowChanged(window) }
            LaunchedEffect(close) { if (close) finish() }
            // The bar icons follow the theme's own light or dark: Big Board's are light, Ink's dark, whatever the phone.
            val dark = state.tokens.dark
            LaunchedEffect(dark) { barsDark = dark; settingsBars { barsDark } }
            // Android's screens and dialogs, for the walkthrough and the "Set as home app" card.
            val launcher = rememberAccessLauncher(appGraph) { dialog ->
                isDefault = role.isDefault()
                setupVm.returned(dialog)
            }
            CompositionLocalProvider(LocalIconRepository provides appGraph.icons) {
                FlexTheme(state.tokens) {
                    Surface(Modifier.fillMaxSize(), color = settingsBackdrop(LocalFlexTokens.current), contentColor = MaterialTheme.colorScheme.onSurface) {
                        val current = walk
                        when {
                            // Nothing until the walkthrough or the list is chosen, so the list never flashes first.
                            !decided -> Unit
                            current != null -> {
                                BackHandler(current.sheet == null) { setupVm.leave() }
                                val on by setupVm.on.collectAsStateWithLifecycle()
                                SetupScreen(
                                    current, state, on, setupVm.asksPost, setupVm.postDialog, setupVm.actions(launcher.open, launcher.viaAppInfo) { openAppInfo(this) },
                                    viewModel::updateSettings, Modifier.boardGrid(state.tokens),
                                )
                            }
                            else -> Settings(state, launcher.open)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Settings(state: HomeUiState, launch: (Need) -> Boolean) {
        // Screens opened from the start screen; Back returns through them, then leaves.
        val screen = (state.layers.top as? Layer.Settings)?.screen ?: SettingsScreen.MAIN
        BackHandler(enabled = state.layers.top != null) { viewModel.pop() }
        SettingsHost(
            screen, state, viewModel::updateSettings, { viewModel.push(Layer.Settings(it)) },
            Modifier.boardGrid(state.tokens), onBack = viewModel::pop, isDefault = isDefault, onSetAsHome = { launch(Need.HOME) },
            setupSub = setupSub(state), onSetup = setupVm::review, onClose = ::finish,
        )
    }

    /** "N need a fix", "All set · N off" or "All set". */
    @Composable
    private fun setupSub(state: HomeUiState): String {
        val on by setupVm.on.collectAsStateWithLifecycle()
        val memory by setupVm.memory.collectAsStateWithLifecycle()
        val broken = SetupRules.fixNeeds(on, memory?.allowed.orEmpty()).size
        val off = SetupRules.leftOff(state.settings, on, setupVm.asksPost).size
        return when {
            broken > 0 -> pluralStringResource(R.plurals.settings_setup_fix, broken, broken)
            off > 0 -> pluralStringResource(R.plurals.settings_setup_off, off, off)
            else -> stringResource(R.string.settings_setup_all)
        }
    }

    // The notification tapped while settings are open.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (SetupIntents.isFix(intent)) setupVm.openFix()
    }

    override fun onResume() {
        super.onResume()
        isDefault = role.isDefault()
        viewModel.onPhoneLook(resources.configuration.isNight)
        viewModel.onResume()
        // Back from Android's screen: the popup moves on, or says the permission is still off.
        setupVm.returned()
    }
}

/**
 * What the settings screen is drawn on: unlike the home screen, it never shows the wallpaper. The theme's background,
 * else its surface; Glass's deep ink, its see-through surfaces sitting on it.
 */
internal fun settingsBackdrop(t: StyleTokens): Color = if (t.frosted) Color(GlassTints.SETTINGS) else Color(t.background ?: t.surface)
