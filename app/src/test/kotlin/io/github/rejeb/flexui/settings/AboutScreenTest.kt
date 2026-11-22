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

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import io.github.rejeb.flexui.core.home.SettingsScreen
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
open class AboutScreenTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val main = MainDispatcherRule()
    private fun about() { compose.settings(SettingsScreen.ABOUT) }
    // The app's own version: a release from a tag builds (and tests) with that tag's version, not 1.0.
    private val version get() = RuntimeEnvironment.getApplication().let { it.packageManager.getPackageInfo(it.packageName, 0).versionName }

    @Test fun showsLicences() {
        about(); compose.onNodeWithText("Apache License", substring = true).assertExists()
        compose.onNodeWithText("SIL Open Font License", substring = true).assertExists()
    }
    @Test fun showsTheVersion() { about(); compose.onNodeWithText("Version $version").assertIsDisplayed() }
    // The bundled fonts: Big Board's, Tonal's, Ink's and Glass's; VT323 stays gone.
    @Test fun bundledFontsAreListed() {
        about(); listOf("IBM Plex Mono", "Roboto Flex", "Space Grotesk", "Manrope").forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        compose.onNodeWithText("VT323").assertDoesNotExist()
    }
    @Test fun manropeLicenceOpens() {
        about(); compose.onNodeWithText("Manrope").performScrollTo().performClick()
        compose.onNodeWithText("SIL OPEN FONT LICENSE", substring = true).assertExists()
    }
    @Test fun spaceGroteskLicenceOpens() {
        about(); compose.onNodeWithText("Space Grotesk").performScrollTo().performClick()
        compose.onNodeWithText("SIL OPEN FONT LICENSE", substring = true).assertExists()
    }
    @Test fun robotoFlexLicenceOpens() {
        about(); compose.onNodeWithText("Roboto Flex").performScrollTo().performClick()
        compose.onNodeWithText("SIL OPEN FONT LICENSE", substring = true).assertExists()
    }
    // Each font's licence opens in full (its preamble is only in the full text).
    @Test fun aFontsLicenceOpens() {
        about(); compose.onNodeWithText("PREAMBLE", substring = true).assertDoesNotExist()
        compose.onNodeWithText("IBM Plex Mono").performScrollTo().performClick(); compose.onNodeWithText("PREAMBLE", substring = true).assertExists()
    }
    @Test fun mainListOpensAbout() {
        compose.settings(SettingsScreen.MAIN); compose.onNodeWithTag("settingsList").performScrollToNode(hasText("About"))
        compose.onNodeWithText("About").performClick(); compose.onNodeWithText("Version $version").assertExists()
    }
}

@Config(qualifiers = "sw840dp-w840dp-h1200dp")
class AboutScreenTabletTest : AboutScreenTest()
