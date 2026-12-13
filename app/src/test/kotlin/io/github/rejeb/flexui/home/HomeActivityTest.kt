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

import io.github.rejeb.flexui.fakes.rotate
import io.github.rejeb.flexui.core.style.TonalPalette
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.settings.FlexSettings
import androidx.lifecycle.Lifecycle
import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ActivityScenario
import io.github.rejeb.flexui.core.home.Layer
import io.github.rejeb.flexui.core.home.Layers
import io.github.rejeb.flexui.FlexApplication
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupMemory
import io.github.rejeb.flexui.fakes.FakeAccessReader
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.darkBarIcons
import io.github.rejeb.flexui.settings.SettingsActivity
import io.github.rejeb.flexui.setup.SetupIntents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class HomeActivityTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val homeIntent get() = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)

    @Test fun homeIntentResolvesToHomeActivity() {
        val r = context.packageManager.queryIntentActivities(homeIntent, 0)
        assertTrue(r.any { it.activityInfo.name == HomeActivity::class.java.name })
    }

    @Test fun appListEntryOpensSettings() {
        val r = context.packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName), 0,
        )
        assertEquals(listOf(SettingsActivity::class.java.name), r.map { it.activityInfo.name })
    }

    @Test fun homePressedClosesLayersAndGoesToFirstPage() {
        val sc = ActivityScenario.launch(HomeActivity::class.java)
        sc.onActivity { it.viewModel.push(Layer.Search); it.viewModel.setPage(2) }
        sc.onActivity { it.onNewIntent(homeIntent) }
        sc.onActivity { assertEquals(Layers(), it.viewModel.state.value.layers); assertEquals(0, it.viewModel.state.value.page) }
    }

    @Test fun backClosesTheTopLayer() {
        val sc = ActivityScenario.launch(HomeActivity::class.java)
        sc.onActivity { it.viewModel.push(Layer.Search); it.viewModel.push(Layer.HomeMenu(0f, 0f)) }
        sc.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        sc.onActivity { assertEquals(Layer.Search, it.viewModel.state.value.layers.top) }
    }

    private fun startedAfterLaunch(graph: FakeAppGraph): List<Intent> {
        (context as FlexApplication).graph = graph
        ActivityScenario.launch(HomeActivity::class.java)
        shadowOf(Looper.getMainLooper()).idle()
        return generateSequence { shadowOf(context).nextStartedActivity }.toList()
    }

    // Something Flex UI had is off, and it can't post its notification: Home opens the fix itself.
    @Test fun homeWithoutFlexUiNotificationsOpensTheFix() {
        val graph = FakeAppGraph(
            access = FakeAccessReader(on = Need.entries.toSet() - Need.ANY_APP - Need.POST),
            setup = SetupMemory(setupDone = true, setupOffered = true, allowed = setOf(Need.ANY_APP)),
        )
        assertTrue(startedAfterLaunch(graph).any(SetupIntents::isFix))
    }

    // Flex UI became the home app before it was ever opened: Home opens the walkthrough, once.
    @Test fun homeOpensTheWalkthroughOnceWhenNeverSetUp() {
        val graph = FakeAppGraph(setup = SetupMemory())
        val started = startedAfterLaunch(graph)
        assertTrue(started.any { it.component?.className == SettingsActivity::class.java.name && !SetupIntents.isFix(it) })
        assertTrue(graph.setupStore.state.value.setupOffered)
    }

    // Bug: the walkthrough opened from the icon, Flex UI made the home app on its first step: Android shows Home, which
    // started a second walkthrough; the first stayed open behind it and came back on the next tap on the icon. Opened
    // like the icon, the walkthrough already open comes back instead.
    @Test fun homeOpensTheWalkthroughLikeTheAppIcon() {
        val setup = startedAfterLaunch(FakeAppGraph(setup = SetupMemory())).single { it.component?.className == SettingsActivity::class.java.name }
        assertEquals(Intent.ACTION_MAIN, setup.action)
        assertTrue(setup.hasCategory(Intent.CATEGORY_LAUNCHER))
        val icon = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        assertEquals(icon, setup.flags and icon)
    }

    @Test fun homeWithNothingBrokenOpensNothing() {
        assertFalse(startedAfterLaunch(FakeAppGraph()).any { it.component?.className == SettingsActivity::class.java.name })
    }

    // On Android 10 and 11, Back on a root activity finishes it: the home screen would close and restart.
    @Config(sdk = [29])
    @Test fun backOnTheBareHomeScreenKeepsIt() {
        val sc = ActivityScenario.launch(HomeActivity::class.java)
        sc.onActivity { it.onBackPressedDispatcher.onBackPressed(); assertFalse(it.isFinishing) }
    }

    // Tonal reads the wallpaper's colour on every return: a new wallpaper, a new colour.
    @Test fun resumeReadsTheWallpaperAgain() {
        val graph = FakeAppGraph(settings = FlexSettings(style = Style.TONAL)).also { it.wallpaper.colors = listOf(0xFF00AA00.toInt()) }
        (context as FlexApplication).graph = graph
        val sc = ActivityScenario.launch(HomeActivity::class.java)
        graph.wallpaper.colors = listOf(0xFFAA0000.toInt())
        sc.moveToState(Lifecycle.State.STARTED); sc.moveToState(Lifecycle.State.RESUMED)
        sc.onActivity { assertEquals(TonalPalette.from(0xFFAA0000.toInt(), false).accent, it.viewModel.state.value.tokens.accent) }
    }
    @Test fun noWallpaperColourUsesTheDefault() {
        val graph = FakeAppGraph(settings = FlexSettings(style = Style.TONAL))
        (context as FlexApplication).graph = graph
        val sc = ActivityScenario.launch(HomeActivity::class.java)
        sc.onActivity { assertEquals(TonalPalette.from(Styles.DEFAULT_SEED, false).accent, it.viewModel.state.value.tokens.accent) }
    }
}

@RunWith(RobolectricTestRunner::class)
class HomeActivityContentTest {
    @get:Rule val compose = createAndroidComposeRule<HomeActivity>()

    // The search bar is hidden by default (owner, 2026-11-29); the home screen still shows.
    @Test fun homeScreenShows() {
        compose.onNodeWithTag("glance").assertIsDisplayed()
        compose.onNodeWithTag("searchBar").assertDoesNotExist()
    }

    // The phone's dark theme reaches the home screen's style (read again on every resume, like the wallpaper colour).
    @Config(qualifiers = "night")
    @Test fun phoneDarkThemeReachesTheStyle() {
        // The style also waits for the saved settings, which DataStore reads on an IO thread that waitForIdle ignores.
        compose.waitUntil(5_000) { compose.activity.viewModel.state.value.tokens.dark }
    }
}

/** The home's status-bar icons: dark on Ink's light paper, even when the phone is dark; light for the other themes. */
@RunWith(RobolectricTestRunner::class)
class HomeBarsTest {
    @get:Rule val compose = createEmptyComposeRule()
    private fun barsOn(style: Style): Pair<ActivityScenario<HomeActivity>, Boolean> {
        (RuntimeEnvironment.getApplication() as FlexApplication).graph = FakeAppGraph(settings = FlexSettings(style = style))
        val sc = ActivityScenario.launch(HomeActivity::class.java)
        return sc to darkBarIcons(compose, sc, expected = style == Style.INK)
    }
    @Test fun inkUsesDarkBarIcons() = assertTrue(barsOn(Style.INK).second)
    @Config(qualifiers = "night")
    @Test fun inkKeepsDarkBarIconsInDarkMode() = assertTrue(barsOn(Style.INK).second)
    // Rotating, folding or resizing is handled by the home itself: Android's edge-to-edge re-applies its first style
    // then; Ink's dark icons must come back (final review).
    @Test fun inkKeepsDarkIconsAfterAConfigurationChange() {
        val (sc, dark) = barsOn(Style.INK); assertTrue("before", dark)
        rotate(sc)
        assertTrue(darkBarIcons(compose, sc, expected = true))
    }
    // Phone after Ink: the effect has run (Ink's dark icons came), and Phone's light ones come back (deferred minor:
    // checked before the effect, the test passed without it).
    @Test fun phoneKeepsLightBarIcons() {
        val g = FakeAppGraph(settings = FlexSettings(style = Style.INK))
        (RuntimeEnvironment.getApplication() as FlexApplication).graph = g
        val sc = ActivityScenario.launch(HomeActivity::class.java)
        assertTrue("Ink first", darkBarIcons(compose, sc, expected = true))
        kotlinx.coroutines.runBlocking { g.settings.update { it.copy(style = Style.PHONE) } }
        assertFalse(darkBarIcons(compose, sc, expected = false))
        sc.onActivity { assertEquals(Style.PHONE, it.viewModel.state.value.settings.style) }
    }
}
