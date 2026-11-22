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

package io.github.rejeb.flexui.preview

import org.junit.Assert.assertFalse
import io.github.rejeb.flexui.fakes.fakeKey
import io.github.rejeb.flexui.core.apps.BottomRowApp
import io.github.rejeb.flexui.core.home.WindowDp
import io.github.rejeb.flexui.core.info.InfoItem
import io.github.rejeb.flexui.core.info.InfoValue
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.FakeInfoSource
import io.github.rejeb.flexui.core.settings.FlexSettings as S
import io.github.rejeb.flexui.info.InfoSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What Wallpaper & style's preview shows, read once: the home screen's first page in the current theme. */
@RunWith(RobolectricTestRunner::class)
class PreviewStateTest {
    private val phone = WindowDp(411, 891, 411)

    @Test fun usesSettingsThemeAndPageOne() = runTest {
        val s = buildPreviewState(FakeAppGraph(apps = 30, settings = FlexSettings(style = Style.BOARD)), phone, dark = false)
        assertEquals(Style.BOARD, s.tokens.style); assertEquals(0, s.page); assertTrue(s.pages.isNotEmpty()); assertTrue(s.layers.stack.isEmpty())
    }

    @Test fun darkFlagPicksPhoneDarkTokens() = runTest {
        assertEquals(Styles.tokens(Style.PHONE, true), buildPreviewState(FakeAppGraph(apps = 3), phone, dark = true).tokens)
    }

    @Test fun infoSnapshotOnce() = runTest {
        val source = FakeInfoSource(listOf(InfoValue(InfoItem.BATTERY, "84%")))
        val s = buildPreviewState(FakeAppGraph(apps = 3, info = source), phone, dark = false)
        assertEquals(listOf("84%"), s.info.map { it.text }); assertEquals(0, source.collecting)
    }

    // A source that never answers (a slow phone): the preview still comes, with the date only, after the wait.
    @Test fun infoTimeoutGivesDateOnly() = runTest {
        val silent = object : InfoSource {
            override fun values(items: List<InfoItem>, settings: S): Flow<List<InfoValue>> = flow { awaitCancellation() }
            override fun missingAccess(item: InfoItem) = false
        }
        val s = buildPreviewState(FakeAppGraph(apps = 3), phone, dark = false, info = silent)
        assertTrue(s.info.isEmpty()); assertEquals(1_000L, currentTime)
    }

    @Test fun showsTheBottomRow() = runTest {
        val s = buildPreviewState(FakeAppGraph(apps = 3, defaults = mapOf(BottomRowApp.PHONE to fakeKey(1))), phone, dark = false)
        assertEquals(listOf(fakeKey(1)), s.dock.map { it.key }); assertFalse(fakeKey(1) in s.pages.flatten().map { it?.key })
    }

    @Test fun noAppsStillBuilds() = runTest {
        val s = buildPreviewState(FakeAppGraph(apps = 0), phone, dark = false)
        assertTrue(s.pages.flatten().isEmpty())
    }

    @Test fun tonalPreviewTakesTheWallpaperColour() = runTest {
        val g = FakeAppGraph(apps = 3, settings = FlexSettings(style = Style.TONAL)).also { it.wallpaper.colors = listOf(0xFF00AA00.toInt()) }
        assertEquals(Styles.tokens(Style.TONAL, false, 0xFF00AA00.toInt()), buildPreviewState(g, phone, dark = false).tokens)
    }
}
