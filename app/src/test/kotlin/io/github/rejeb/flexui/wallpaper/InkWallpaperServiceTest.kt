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

package io.github.rejeb.flexui.wallpaper

import android.app.WallpaperColors
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.service.wallpaper.WallpaperService
import io.github.rejeb.flexui.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Ink's paper as a second live wallpaper, set through Android's preview like Big Board's grid. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class InkWallpaperServiceTest {
    private val context = RuntimeEnvironment.getApplication()

    // The paper tells Android it suits dark text: the lock screen and status bar use dark icons on it.
    @Config(sdk = [31]) @Test fun colorsArePaperAndSuitDarkText() {
        val c = InkWallpaperService.colors()
        assertEquals(0xFFF4F1EA.toInt(), c.primaryColor.toArgb())
        assertTrue(c.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0)
    }

    // Before Android 12 the hint can't be given by hand: Android works it out from the paper itself (final review).
    @Config(sdk = [30]) @Test fun paperSuitsDarkTextBeforeAndroid12() {
        val hints = WallpaperColors::class.java.getMethod("getColorHints").invoke(InkWallpaperService.colors()) as Int
        assertTrue(hints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0)
    }

    // 100 × 300: the glow is 1.5 times taller than wide here (at 100 × 200 the matrix's y-scale is 1, deferred minor):
    // it reaches 0.6 × 300 × 0.7 = 126 px down, past the 84 px it reaches across.
    @Test fun drawsPaperWithAGlowAtTheTop() {
        val b = Bitmap.createBitmap(100, 300, Bitmap.Config.ARGB_8888)
        InkWallpaperService.drawPaper(Canvas(b))
        assertEquals(0xFFF4F1EA.toInt(), b.getPixel(50, 299)); assertEquals(0xFFFBF9F4.toInt(), b.getPixel(50, 0))
        assertTrue("still glowing at 100 px", b.getPixel(50, 100) != 0xFFF4F1EA.toInt())
        assertEquals("the paper past 126 px", 0xFFF4F1EA.toInt(), b.getPixel(50, 130))
    }

    // The glow spreads 7–10 levels per channel over a whole screen: dithered, so it doesn't band.
    @Test fun paperPaintDithers() = assertTrue(InkWallpaperService.glowPaint(100f, 300f).isDither)

    // Android's wallpaper list names both Flex UI wallpapers the same way.
    @Test fun wallpaperLabelsMatch() {
        assertEquals("Flex UI – Big Board", context.getString(R.string.wallpaper_board_label))
        assertEquals("Flex UI – Ink paper", context.getString(R.string.wallpaper_ink_label))
    }

    @Test fun thumbnailIsABitmap() =
        assertTrue(context.getDrawable(R.drawable.ink_wallpaper_thumb) is android.graphics.drawable.BitmapDrawable)

    @Test fun manifestDeclaresWallpaper() {
        val found = context.packageManager.queryIntentServices(
            Intent(WallpaperService.SERVICE_INTERFACE).setPackage(context.packageName), PackageManager.GET_META_DATA,
        ).map { it.serviceInfo }.first { it.name == InkWallpaperService::class.java.name }
        assertEquals("android.permission.BIND_WALLPAPER", found.permission)
        assertTrue(found.exported)
        assertEquals(R.xml.ink_wallpaper, found.metaData.getInt(WallpaperService.SERVICE_META_DATA))
    }
}
