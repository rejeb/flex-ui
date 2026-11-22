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

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.apps.IconRepository
import io.github.rejeb.flexui.apps.adaptiveIcon
import io.github.rejeb.flexui.apps.context
import io.github.rejeb.flexui.core.apps.AppCategory
import io.github.rejeb.flexui.core.apps.AppEntry
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.theme.FlexTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** App icons are drawn in the shape the user picked, not only the theme's own. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppIconShapeTest {
    @get:Rule val compose = createComposeRule()
    private val k = AppKey.of("a", "a.Main", 0)
    private var loads = 0
    private val repo = IconRepository(context, source = { loads++; adaptiveIcon() }, worker = Dispatchers.Unconfined)

    // Big Board with Circle picked: the icon asked for is Big Board's tile in a circle (cached, so asking again
    // loads nothing); another shape was never drawn.
    @Test fun iconFollowsTheChosenShape() {
        val tokens = Styles.tokens(Style.BOARD, false)
        compose.setContent {
            CompositionLocalProvider(LocalIconRepository provides repo) {
                FlexTheme(tokens) { AppIcon(AppEntry(k, "A", AppCategory.OTHER, 0, null), 48.dp, FlexSettings(style = Style.BOARD, iconShapes = mapOf(Style.BOARD to IconShape.CIRCLE)), tokens) }
            }
        }
        compose.waitForIdle()
        val px = with(compose.density) { 48.dp.roundToPx() }
        assertEquals(1, loads)
        runBlocking { repo.icon(k, IconShape.CIRCLE, px, tile = true) }; assertEquals(1, loads)
        runBlocking { repo.icon(k, IconShape.SQUIRCLE, px, tile = true) }; assertEquals(2, loads)
    }

    // Big Board starts on None: glyphs with no tile under them; a picked shape brings the tile back.
    @Test fun boardNoneHasNoTile() {
        val tokens = Styles.tokens(Style.BOARD, false)
        var settings by mutableStateOf(FlexSettings(style = Style.BOARD))
        compose.setContent {
            CompositionLocalProvider(LocalIconRepository provides repo) {
                FlexTheme(tokens) { AppIcon(AppEntry(k, "A", AppCategory.OTHER, 0, null), 48.dp, settings, tokens) }
            }
        }
        compose.onAllNodesWithTag("iconTile").assertCountEquals(0)
        settings = settings.copy(iconShapes = mapOf(Style.BOARD to IconShape.CIRCLE))
        compose.onAllNodesWithTag("iconTile").assertCountEquals(1)
    }
}
