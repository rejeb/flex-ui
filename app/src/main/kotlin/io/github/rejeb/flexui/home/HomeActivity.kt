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

import io.github.rejeb.flexui.theme.rememberCanBlur
import io.github.rejeb.flexui.theme.blurBehindWanted
import io.github.rejeb.flexui.theme.LocalCanBlur
import io.github.rejeb.flexui.theme.WindowBlur
import io.github.rejeb.flexui.theme.homeBars
import io.github.rejeb.flexui.theme.homeBarsLight
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.core.home.ScreenLayout
import io.github.rejeb.flexui.core.home.WindowDp
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.settings.SettingsActivity
import io.github.rejeb.flexui.setup.HomeOutcome
import io.github.rejeb.flexui.setup.SetupIntents
import io.github.rejeb.flexui.setup.setupChecker
import kotlinx.coroutines.launch

/** Flex UI's home screen: Android shows it on Home once Flex UI is the default home app. */
class HomeActivity : ComponentActivity() {
    val viewModel: HomeViewModel by viewModels { HomeViewModel.factory(appGraph, resources.configuration.toWindowDp()) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light bar icons before the first frame; then the theme's own (homeBarsLight: dark on Ink's paper).
        homeBars(lightIcons = true)
        // Before the first frame, with the default settings; again once the user's settings have loaded.
        orientation(FlexSettings(), resources.configuration.toWindowDp())
        // Back closes the top layer, and nothing else: the home screen never closes itself
        // (on Android 10 and 11 the default Back would finish this activity).
        onBackPressedDispatcher.addCallback(this) { viewModel.pop() }
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            // Rotating, folding and resizing change the configuration without restarting this activity (manifest).
            val window = LocalConfiguration.current.toWindowDp()
            LaunchedEffect(window) { viewModel.onWindowChanged(window) }
            LaunchedEffect(state.settings.rotateOnPhone, window) { orientation(state.settings, window) }
            // Again after each configuration change: Android re-applies the first style then (see homeBars).
            val lightIcons = homeBarsLight(state.tokens)
            val config = LocalConfiguration.current
            LaunchedEffect(lightIcons, config) { homeBars(lightIcons) }
            // Glass: Android blurs the wallpaper behind the drawer and search, where the phone can. One reading, read again
            // as each layer opens, for both the window and the layers' tint.
            val canBlur = rememberCanBlur(state.layers.top)
            val blur = blurBehindWanted(state.tokens, state.layers, canBlur)
            LaunchedEffect(blur) { WindowBlur.apply(this@HomeActivity.window, blur) }
            CompositionLocalProvider(LocalIconRepository provides appGraph.icons, LocalCanBlur provides canBlur) {
                HomeRoute(viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.setVisible(true)
        HomeVisibility.shown.value = true
    }

    override fun onStop() {
        viewModel.setVisible(false)
        HomeVisibility.shown.value = false
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        // The dark theme and the wallpaper are changed elsewhere (Android's Settings, quick settings): read them on return.
        viewModel.onPhoneLook(resources.configuration.isNight)
        viewModel.onResume()
        // The setup check: a permission switched off since (reinstall, update, the user) is reported once.
        lifecycleScope.launch {
            when (appGraph.setupChecker.onHome()) {
                HomeOutcome.OPEN_FIX -> startActivity(SetupIntents.fix(this@HomeActivity))
                HomeOutcome.OPEN_SETUP -> startActivity(Intent(this@HomeActivity, SettingsActivity::class.java))
                HomeOutcome.NONE -> Unit
            }
        }
    }

    // Public so tests can deliver the Home intent.
    public override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) viewModel.onHomePressed()
    }

    /** Phones stay portrait until "Rotate home screen" is on; large screens are never locked (Android 16 ignores it). */
    @SuppressLint("SourceLockedOrientationActivity")
    private fun orientation(settings: FlexSettings, window: WindowDp) {
        val wanted = if (ScreenLayout.lockPortrait(settings, window)) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        if (requestedOrientation != wanted) requestedOrientation = wanted
    }
}
