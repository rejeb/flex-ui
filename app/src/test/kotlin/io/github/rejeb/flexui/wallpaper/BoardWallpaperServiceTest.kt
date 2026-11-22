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

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.service.wallpaper.WallpaperService
import io.github.rejeb.flexui.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Big Board's grid as a live wallpaper: listed with the phone's wallpapers, Tiling Blue colours for Android 12+. */
@RunWith(RobolectricTestRunner::class)
class BoardWallpaperServiceTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test fun colorsAreTilingBlueOnNearBlack() {
        val c = BoardWallpaperService.colors()
        assertEquals(0xFF2F8CFF.toInt(), c.primaryColor.toArgb())
        assertEquals(0xFF00040C.toInt(), c.secondaryColor?.toArgb())
    }

    // Pixel's Wallpaper & style reads the thumbnail's size only from a bitmap: a vector drawing leaves its card grey.
    @Test fun thumbnailIsABitmap() =
        assertTrue(context.getDrawable(R.drawable.board_wallpaper_thumb) is android.graphics.drawable.BitmapDrawable)

    @Test fun manifestDeclaresWallpaper() {
        val found = context.packageManager.queryIntentServices(
            Intent(WallpaperService.SERVICE_INTERFACE).setPackage(context.packageName), PackageManager.GET_META_DATA,
        )
        // Big Board's grid and Ink's paper.
        assertEquals(2, found.size)
        val info = found.map { it.serviceInfo }.first { it.name == BoardWallpaperService::class.java.name }
        assertEquals(BoardWallpaperService::class.java.name, info.name)
        assertEquals("android.permission.BIND_WALLPAPER", info.permission)
        assertTrue(info.exported)
        assertEquals(R.xml.board_wallpaper, info.metaData.getInt(WallpaperService.SERVICE_META_DATA))
        ComponentName(context, BoardWallpaperService::class.java)
    }
}
