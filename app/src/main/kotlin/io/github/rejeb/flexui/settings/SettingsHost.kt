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

import androidx.compose.ui.platform.LocalContext

import io.github.rejeb.flexui.core.home.openedFrom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.core.home.showsBack
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.home.isLargeScreen
import io.github.rejeb.flexui.privacy.PrivacyScreen

/**
 * Flex UI's settings, from the app list's icon or a long press on the home screen. On phones one screen at a
 * time; on large screens the list of screens and the open screen side by side. [onChange] saves a change;
 * [onOpen] opens a screen; [onBack] closes it, as Back does (the ← beside a screen's title); [onClose] closes the
 * settings (the × beside the list's title). [setupSub] shows About's Setup row, which runs [onSetup].
 */
@Composable
fun SettingsHost(
    screen: SettingsScreen,
    state: HomeUiState,
    onChange: ((FlexSettings) -> FlexSettings) -> Unit,
    onOpen: (SettingsScreen) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    isDefault: Boolean = true,
    onSetAsHome: () -> Unit = {},
    setupSub: String? = null,
    onSetup: () -> Unit = {},
    onClose: (() -> Unit)? = null,
) {
    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        if (isLargeScreen()) {
            val open = if (screen == SettingsScreen.MAIN) SettingsScreen.HOME else screen
            Row(Modifier.fillMaxSize()) {
                SettingsMain(state, isDefault, onSetAsHome, onOpen, Modifier.weight(0.4f), selected = open.listRow, onClose = onClose)
                VerticalDivider()
                ScreenBody(open, state, onChange, onOpen, onBack.takeIf { open.showsBack(largeScreen = true) }, Modifier.weight(0.6f), setupSub, onSetup)
            }
        } else if (screen == SettingsScreen.MAIN) {
            SettingsMain(state, isDefault, onSetAsHome, onOpen, onClose = onClose)
        } else {
            ScreenBody(screen, state, onChange, onOpen, onBack.takeIf { screen.showsBack(largeScreen = false) }, setupSub = setupSub, onSetup = onSetup)
        }
    }
}

@Composable
private fun ScreenBody(
    screen: SettingsScreen,
    state: HomeUiState,
    onChange: ((FlexSettings) -> FlexSettings) -> Unit,
    onOpen: (SettingsScreen) -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    setupSub: String? = null,
    onSetup: () -> Unit = {},
) {
    Column(modifier.fillMaxSize()) {
        ScreenTitle(stringResource(screen.label), onBack)
        when (screen) {
            SettingsScreen.HOME -> HomeScreenSettings(state, onChange, onOpen = onOpen)
            SettingsScreen.INFO -> InfoSettings(state, onChange)
            SettingsScreen.PANEL -> PanelSettings(state, onChange)
            SettingsScreen.NOTIFICATIONS -> NotificationSettings(state, onChange)
            SettingsScreen.PRIVACY -> PrivacyScreen(state, onChange)
            SettingsScreen.THEME -> ThemeSettings(state.settings, onChange, onOpen = onOpen, sample = styleSample(state, LocalContext.current.packageName))
            SettingsScreen.ICONS -> IconsSettings(state, onChange)
            SettingsScreen.ABOUT -> AboutScreen(setupSub = setupSub, onSetup = onSetup)
            // The start screen is the list itself.
            SettingsScreen.MAIN -> Unit
        }
    }
}

/** The list's row for this screen: its own, or the one it was opened from (Icons → Theme, Info line → Home screen). */
internal val SettingsScreen.listRow: SettingsScreen
    get() = generateSequence(this) { s -> s.openedFrom.takeIf { it != SettingsScreen.MAIN } }.last()
