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

package io.github.rejeb.flexui.panel

import androidx.compose.ui.semantics.getOrNull
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.FlexApplication
import io.github.rejeb.flexui.core.settings.BadgeStyle
import io.github.rejeb.flexui.core.settings.CardStyle
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.fakes.FakeAppGraph
import io.github.rejeb.flexui.fakes.MainDispatcherRule
import io.github.rejeb.flexui.fakes.fakeEntries
import io.github.rejeb.flexui.home.AppPopup
import io.github.rejeb.flexui.home.HomeActions
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.settings.BadgePreview
import io.github.rejeb.flexui.settings.CardsPreview
import io.github.rejeb.flexui.settings.ThemePreview
import io.github.rejeb.flexui.theme.FlexTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Ink's look as pixels: its corners, outlines and hard shadow, in the panel, the popup and the settings previews
 * (deferred minors, plan 3). At mdpi, 1 dp = 1 px.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class InkLookTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val main = MainDispatcherRule()

    private val t = Styles.tokens(Style.INK, false)
    private val paper = t.background!!
    private val apps = fakeEntries(listOf("Notes"))

    @Before fun graph() { (RuntimeEnvironment.getApplication() as FlexApplication).graph = FakeAppGraph() }

    private fun shot(content: @Composable () -> Unit): Bitmap {
        compose.setContent { FlexTheme(t) { content() } }
        return capture()
    }
    /** The window as it is now (after a scroll, say). */
    private fun capture(): Bitmap {
        compose.waitForIdle()
        val v = compose.activity.window.decorView
        return Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { compose.runOnUiThread { v.draw(Canvas(it)) } }
    }
    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow
    private fun hex(c: Int) = "%08X".format(c)
    private fun sum(c: Int) = listOf(16, 8, 0).sumOf { c shr it and 0xFF }
    private fun dark(c: Int) = listOf(16, 8, 0).all { (c shr it and 0xFF) < 0x50 }

    // ---- Corners: Ink's 6 dp (the prototype's), not 12 or 20 ----

    // A pixel 2 px in from the corner: inside a 6 dp corner, outside a 12 dp one.
    @Test fun dateSquareTakesInksCorners() {
        val b = shot { Box(Modifier.background(Color.White).padding(10.dp)) { DateBadge(t, 0L) } }
        val tag = bounds("dateBadge")
        assertEquals(hex(t.accent), hex(b.getPixel(tag.left.toInt() + 2, tag.top.toInt() + 2)))
    }
    @Test fun mediaArtTakesInksCorners() {
        val b = shot { Box(Modifier.background(Color.White).padding(10.dp)) { Art(t, 46.dp) } }
        val tag = bounds("mediaArt")
        val corner = b.getPixel(tag.left.toInt() + 2, tag.top.toInt() + 2)
        assertTrue("${hex(corner)}: the cover, not the white behind it", corner != 0xFFFFFFFF.toInt())
    }

    // ---- The panel: an outlined card on paper, outlined sections and toggles ----

    @Test fun panelCardIsOutlinedPaper() {
        val state = HomeUiState(settings = FlexSettings(style = Style.INK), tokens = t)
        val b = shot { PanelHost(state, null, HomeActions()) }
        val p = bounds("panel"); val y = ((p.top + p.bottom) / 2).toInt()
        assertTrue("edge ${hex(b.getPixel(p.left.toInt(), y))}", dark(b.getPixel(p.left.toInt(), y)))
        assertEquals("inside, the paper", hex(paper), hex(b.getPixel(p.left.toInt() + 4, p.top.toInt() + 14)))
        // Notifications: a titled section card (toggles and brightness draw their own look). Under the brightness and
        // volume sliders it starts below this small window's fold: scrolled to first.
        compose.onNodeWithTag("section-NOTIFICATIONS").performScrollTo()
        val n = capture()
        val s = bounds("section-NOTIFICATIONS"); val sy = ((s.top + s.bottom) / 2).toInt()
        assertTrue("the section's edge", (s.left.toInt()..s.left.toInt() + 2).any { dark(n.getPixel(it, sy)) })
        assertEquals("inside the section, the paper (no fill)", hex(paper), hex(n.getPixel(s.left.toInt() + 5, s.top.toInt() + 8)))
    }

    // An off toggle tile: an ink outline round the paper.
    @Test fun offTogglesAreOutlined() {
        val state = HomeUiState(settings = FlexSettings(style = Style.INK), tokens = t)
        val b = shot { PanelHost(state, null, HomeActions()) }
        // Do not disturb: off on Robolectric (Wi-Fi, the first tile, reads on).
        val tile = bounds("toggle-DND")
        val y = ((tile.top + tile.bottom) / 2).toInt()
        // The tile's outline is a little inside its touch area.
        assertTrue("edge", (tile.left.toInt()..tile.left.toInt() + 4).any { dark(b.getPixel(it, y)) })
        assertEquals(hex(paper), hex(b.getPixel(tile.left.toInt() + 7, tile.top.toInt() + 8)))
    }

    // ---- The popup: a black edge and the hard shadow, down and right ----

    @Test fun popupHasAnInkEdgeAndAHardShadow() {
        val state = HomeUiState(settings = FlexSettings(style = Style.INK), tokens = t, apps = apps)
        val b = shot { AppPopup(apps[0].key, state, HomeActions()) }
        val p = bounds("appPopup"); val y = ((p.top + p.bottom) / 2).toInt()
        assertTrue("edge", dark(b.getPixel(p.left.toInt(), y)))
        val right = b.getPixel(p.right.toInt() + 3, y); val left = b.getPixel(p.left.toInt() - 3, y)
        assertTrue("shadow on the right ${hex(right)}", dark(right))
        assertTrue("none on the left ${hex(left)}", sum(left) > sum(right) + 60)
        val below = b.getPixel(((p.left + p.right) / 2).toInt(), p.bottom.toInt() + 3); val above = b.getPixel(((p.left + p.right) / 2).toInt(), p.top.toInt() - 3)
        assertTrue("shadow below ${hex(below)}", dark(below)); assertTrue("none above ${hex(above)}", sum(above) > sum(below) + 60)
    }

    // ---- Settings' previews of Ink: outlined, as Ink draws them ----

    // The theme card: the accent mark in the token's colour, the bottom row a line round the paper.
    @Test fun themeCardUsesTheTokensAndALineForTheBottomRow() {
        val b = shot { Box(Modifier.background(Color.White).padding(10.dp)) { ThemePreview(Style.INK, null) } }
        val card = bounds("themePreview"); val x = card.left.toInt(); val y = card.top.toInt()
        assertEquals("the first mark", hex(t.accent), hex(b.getPixel(x + 11, y + 19)))
        assertEquals("the bottom row's middle", hex(paper), hex(b.getPixel(x + 28, y + 84)))
        assertTrue("its top edge ${hex(b.getPixel(x + 28, y + 78))}", dark(b.getPixel(x + 28, y + 78)))
    }

    // The badge preview's empty tile: an outline, the card through it.
    @Test fun badgePreviewTileIsOutlined() {
        val b = shot { Box(Modifier.background(Color(t.surface)).padding(10.dp)) { BadgePreview(BadgeStyle.DOT, t, IconShape.NONE) } }
        val p = bounds("preview-badge-DOT"); val cx = ((p.left + p.right) / 2).toInt(); val cy = p.top.toInt() + 5 + 13
        assertEquals("the middle", hex(t.surface), hex(b.getPixel(cx, cy)))
        val edge = (cx - 14..cx - 10).map { b.getPixel(it, cy) }.minBy(::sum)
        assertTrue("the edge ${hex(edge)}", sum(edge) < sum(t.surface) - 150)
    }

    // The cards preview: Ink's cards are outlined, not filled.
    @Test fun cardsPreviewIsOutlined() {
        val b = shot { Box(Modifier.background(Color.White).padding(10.dp)) { CardsPreview(CardStyle.STACKED) } }
        val p = bounds("preview-cards-STACKED"); val x = p.left.toInt(); val y = p.top.toInt()
        assertEquals("inside the card, the frame's paper", hex(t.surface), hex(b.getPixel(x + 5, y + 10)))
        assertTrue("its edge ${hex(b.getPixel(x + 4, y + 10))}", sum(b.getPixel(x + 4, y + 10)) < sum(t.surface) - 150)
    }
}
